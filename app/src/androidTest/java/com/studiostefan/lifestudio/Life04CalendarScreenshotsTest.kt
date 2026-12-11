package com.studiostefan.lifestudio

import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import android.graphics.Bitmap
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import com.studiostefan.lifestudio.core.data.CalendarTab
import com.studiostefan.lifestudio.core.data.EventEntity
import com.studiostefan.lifestudio.core.data.SettingsStore
import com.studiostefan.lifestudio.core.data.ThemeChoice
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Life04CalendarScreenshotsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun capturesRealDayWeekAndMonthCalendarScreensFromDemoDatabase() = runBlocking {
        val app = compose.activity.application as LifeStudioApplication
        val settings = SettingsStore(app)
        val original = settings.preferences.first()
        val vm = ViewModelProvider(compose.activity)[CalendarViewModel::class.java]
        val insertedIds = mutableListOf<String>()
        try {
            settings.setTheme(ThemeChoice.LIGHT)
            vm.setDemo(true)
            compose.waitUntil(30_000) { runBlocking { settings.preferences.first().demoMode } }
            val dao = app.demoDb.calendarDao()
            val families = dao.allFamilies()
            val categories = dao.allCategories()
            val values = dao.allValues()
            val examples = listOf(
                "astronomie" to ("astronomie.phase-lunaire" to "Pleine Lune"),
                "meteo-et-nature" to ("meteo-et-nature.pluie" to "Temps pluvieux"),
                "meteo-et-nature" to ("meteo-et-nature.temperature" to "Température 6-10"),
                "sommeil" to ("sommeil.qualite-du-sommeil" to "Qualité de sommeil"),
                "sommeil" to ("sommeil.duree-du-sommeil" to "Temps de sommeil"),
                "sommeil" to ("sommeil.cauchemar" to "Cauchemars"),
                "sante-et-soins" to ("sante-et-soins.medecin" to "Rendez-vous chez le médecin"),
                "culture-et-divertissement" to ("culture-et-divertissement.lecture" to "Lecture")
            )
            examples.forEach { (familyKey, example) ->
                val (categoryKey, title) = example
                val family = families.first { it.seedKey == familyKey || it.systemCode == "family:$familyKey" }
                val category = categories.first { it.familyId == family.id && it.seedKey == categoryKey && it.isEnabled }
                val value = values.first { it.categoryId == category.id && it.isEnabled }
                val event = EventEntity("life04a-order-$categoryKey", value.id, title, "2026-12-17", "2026-12-17", source = "DEMO")
                dao.insertEvent(event)
                insertedIds += event.id
            }
            val lowValue = values.first { value -> categories.firstOrNull { it.id == value.categoryId }?.isEnabled == true }
            (1..3).forEach { index ->
                val event = EventEntity("life04a-low-$index", lowValue.id, "Priorité basse $index", "2026-12-16", "2026-12-16", source = "DEMO", monthlyPriority = "LOW")
                dao.insertEvent(event)
                insertedIds += event.id
            }

            vm.selectDate(LocalDate.of(2026, 12, 17))
            vm.chooseTab(CalendarTab.DAY)
            compose.onNodeWithText("Jeudi 17 décembre 2026").assertIsDisplayed()
            listOf("Pleine Lune", "Temps pluvieux", "Qualité de sommeil", "Temps de sommeil", "Cauchemars", "Température 6-10", "Lecture").forEach {
                compose.onNodeWithText(it).assertIsDisplayed()
            }
            capture("life04a-day-family-order.png")

            vm.chooseTab(CalendarTab.WEEK)
            compose.waitForIdle()
            capture("life04a-week-family-order.png")

            vm.selectDate(LocalDate.of(2026, 12, 16))
            vm.chooseTab(CalendarTab.MONTH)
            compose.onNodeWithText("Décembre 2026").assertIsDisplayed()
            compose.waitForIdle()
            capture("life04a-month-priority-and-grid.png")
        } finally {
            val dao = app.demoDb.calendarDao()
            insertedIds.forEach { id -> dao.event(id)?.let { dao.deleteEvent(it) } }
            settings.setTheme(original.theme)
            settings.setTab(original.lastTab)
            settings.setDemo(original.demoMode)
        }
    }

    private fun capture(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val screenshot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val metadata = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LifeStudio-LIFE04A")
        }
        val uri = requireNotNull(context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, metadata))
        context.contentResolver.openOutputStream(uri).use { output -> requireNotNull(output).use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        screenshot.recycle()
    }
}
