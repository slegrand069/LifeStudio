package com.studiostefan.lifestudio

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.core.designsystem.LifeStudioTheme
import com.studiostefan.lifestudio.feature.calendar.CalendarScreen
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Life08BDailyValuesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun dailyValuesRenderAndRefreshInBothThemes() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val dao = db.calendarDao()
        val store = ViewModelStore()
        val settings = SettingsStore(context)
        val originalAutomatic = settings.automaticData.first()
        val originalTab = settings.preferences.first().lastTab
        try {
            settings.setAutomaticData(originalAutomatic.copy(screenTimeEnabled = true))
            settings.setTab(CalendarTab.DAY)
            dao.insertFamily(CategoryFamilyEntity("f", "Sommeil", 0))
            dao.insertCategory(CategoryEntity("c", "f", "PPC", 0, measureType = "DURATION", measureUnit = "min"))
            dao.insertValue(CategoryValueEntity("a", "c", "✅", "Utilisation complète", 0))
            dao.insertValue(CategoryValueEntity("b", "c", "❌", "Non utilisée", 1))
            val date = LocalDate.now().toString()
            val event = EventEntity("e", "a", "PPC personnalisée", date, date, "08:00", "09:00",
                source = "REVIEW", measurementType = "DURATION", durationMinutes = 330)
            dao.insertEvent(event)
            dao.insertCategory(CategoryEntity("mood", "f", "Humeur", 1))
            dao.insertValue(CategoryValueEntity("happy", "mood", "😄", "Joyeuse", 0))
            dao.insertValue(CategoryValueEntity("sad", "mood", "😔", "Triste", 1))
            dao.insertEvent(EventEntity("mood-event", "happy", "Humeur", date, date, source = "REVIEW"))
            listOf(
                Triple("weight", "Poids", "kg"), Triple("walk", "Marche", "km"),
                Triple("payment", "Paiement", "€"), Triple("screen", "Temps d’écran", "min")
            ).forEachIndexed { index, (id, label, unit) ->
                dao.insertCategory(CategoryEntity(id, "f", label, index + 2,
                    measureType = if (id == "screen") "DURATION" else "DECIMAL", measureUnit = unit))
                val emoji = when (id) { "weight" -> "⚖️"; "walk" -> "🚶"; "payment" -> "💳"; else -> "📱" }
                dao.insertValue(CategoryValueEntity("$id-value", id, emoji, label, 0))
            }
            dao.insertEvent(EventEntity("weight-event", "weight-value", "Poids", date, date, "09:30", source = "REVIEW", numericValue = "85.2", numericUnit = "kg", measurementType = "DECIMAL"))
            dao.insertEvent(EventEntity("walk-event", "walk-value", "Balade à Tassin", date, date, "11:00", numericValue = "4.5", numericUnit = "km", measurementType = "DECIMAL"))
            dao.insertEvent(EventEntity("payment-event", "payment-value", "Paiement", date, date, "14:00", numericValue = "35.5", numericUnit = "€", measurementType = "DECIMAL"))
            dao.insertEvent(EventEntity("screen-event", "screen-value", "Temps d’écran", date, date, source = "AUTOMATIC_SCREEN_TIME", measurementType = "DURATION", durationMinutes = 90))
            val repository = CalendarRepository(db)
            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    CalendarViewModel(repository, repository, settings, DemoRepository(db)) as T
            }
            val vm = ViewModelProvider(store, factory)[CalendarViewModel::class.java]
            val theme = mutableStateOf(ThemeChoice.LIGHT)
            val narrow = mutableStateOf(false)
            compose.setContent { LifeStudioTheme(theme.value) {
                Box(if (narrow.value) Modifier.width(360.dp) else Modifier.fillMaxSize()) {
                    CalendarScreen(vm, UserPreferences(theme = theme.value)) {}
                }
            } }
            compose.waitUntil(15_000) { vm.tab.value == CalendarTab.DAY }
            compose.waitUntil(15_000) { vm.events.value.size == 6 }
            compose.waitForIdle()
            compose.onNodeWithText("Humeur – Joyeuse").assertIsDisplayed()
            compose.onNodeWithText("Poids – 85,2 kg").assertIsDisplayed()
            compose.onNodeWithText("Balade à Tassin – 4,5 km").assertIsDisplayed()
            compose.onNodeWithText("Paiement – 35,50 €").assertIsDisplayed()
            compose.onNodeWithText("Temps d’écran – 1h30").assertIsDisplayed()
            compose.onNodeWithText("PPC personnalisée – 5h30").assertIsDisplayed()
            compose.waitForIdle()
            capture("day-light.png")
            compose.runOnIdle { theme.value = ThemeChoice.DARK }
            compose.waitForIdle()
            compose.onNodeWithText("PPC personnalisée – 5h30").assertIsDisplayed()
            capture("day-dark.png")
            dao.updateEvent(event.copy(durationMinutes = null))
            compose.waitUntil(10_000) { vm.events.value.firstOrNull { it.id == "e" }?.durationMinutes == null }
            compose.onNodeWithText("PPC personnalisée – Utilisation complète").assertIsDisplayed()
            dao.updateEvent(event.copy(durationMinutes = 0))
            compose.waitUntil(10_000) { vm.events.value.firstOrNull { it.id == "e" }?.durationMinutes == 0 }
            compose.onNodeWithText("PPC personnalisée – 0h00").assertIsDisplayed()
            val longTitle = "Pratique personnalisée avec un titre suffisamment long pour revenir à la ligne"
            dao.updateEvent(event.copy(title = longTitle, durationMinutes = 45))
            compose.runOnIdle { narrow.value = true }
            compose.waitUntil(10_000) { vm.events.value.firstOrNull { it.id == "e" }?.title == longTitle }
            compose.onNodeWithText("$longTitle – 0h45").assertIsDisplayed()
            compose.onNodeWithText("08:00 – 09:00").assertIsDisplayed()
            listOf(CalendarTab.WEEK, CalendarTab.MONTH).forEach { tab ->
                compose.runOnIdle { vm.chooseTab(tab) }
                compose.waitUntil(10_000) { vm.tab.value == tab }
                compose.waitForIdle()
                compose.onNodeWithText("$longTitle – 0h45").assertDoesNotExist()
            }
        } finally {
            store.clear()
            db.close()
            settings.setAutomaticData(originalAutomatic)
            settings.setTab(originalTab)
        }
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = requireNotNull(instrumentation.targetContext.getExternalFilesDir("life08b"))
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(directory, name).outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }
}
