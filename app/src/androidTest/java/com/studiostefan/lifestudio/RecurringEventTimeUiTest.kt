package com.studiostefan.lifestudio

import androidx.lifecycle.ViewModelProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.graphics.asAndroidBitmap
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class RecurringEventTimeUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun dailyListShowsSimpleAndRecurringTimesWhenSeriesAnchorIsEarlier() {
        val app = compose.activity.application as LifeStudioApplication
        val dao = app.liveDb.calendarDao()
        val repository = CalendarRepository(app.liveDb)
        val oldPreferences = runBlocking { app.settings.preferences.first() }
        val vm = ViewModelProvider(compose.activity)[CalendarViewModel::class.java]
        val suffix = UUID.randomUUID().toString()
        val familyId = "ui-time-family-$suffix"
        val categoryId = "ui-time-category-$suffix"
        val valueId = "ui-time-value-$suffix"
        val simpleId = "ui-time-simple-$suffix"
        val seriesId = "ui-time-series-$suffix"
        val shownDate = LocalDate.of(2026, 12, 9)
        val anchorDate = shownDate.minusDays(8)

        try {
            runBlocking {
                app.settings.setDemo(false)
                dao.insertFamily(CategoryFamilyEntity(familyId, "Test UI horaires", 0))
                dao.insertCategory(CategoryEntity(categoryId, familyId, "Test UI horaires", 0))
                dao.insertValue(CategoryValueEntity(valueId, categoryId, "🕒", "Horaire", 0))
                repository.saveEvent(
                    EventEntity(simpleId, valueId, "Événement simple", shownDate.toString(), shownDate.toString(), "08:15", "08:45"),
                    creating = true,
                )
                repository.saveSeries(
                    EventEntity(seriesId, valueId, "Événement récurrent", anchorDate.toString(), anchorDate.plusDays(2).toString(), "10:30", "11:00"),
                    RecurrenceRuleEntity(seriesId, "WEEKLY", 1, null, anchorDate.toString()),
                    creating = true,
                )
            }
            vm.selectDate(shownDate)
            vm.chooseTab(CalendarTab.DAY)

            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("Événement récurrent").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Événement simple").assertIsDisplayed()
            compose.onNodeWithText("08:15 – 08:45").assertIsDisplayed()
            compose.onNodeWithText("Événement récurrent").assertIsDisplayed()
            compose.onNodeWithText("10:30 – 11:00").assertIsDisplayed()
            compose.onNodeWithContentDescription("Récurrent").assertIsDisplayed()

            val screenshotUri = requireNotNull(compose.activity.contentResolver.insert(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "LIFE02C1-day-recurring-times.png")
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LifeStudio")
                },
            ))
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            requireNotNull(compose.activity.contentResolver.openOutputStream(screenshotUri)).use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            bitmap.recycle()
        } finally {
            runBlocking {
                runCatching { dao.event(seriesId)?.let { dao.deleteEvent(it) } }
                runCatching { dao.event(simpleId)?.let { dao.deleteEvent(it) } }
                runCatching { dao.value(valueId)?.let { dao.deleteValue(it.id) } }
                runCatching { dao.category(categoryId)?.let { dao.deleteCategory(it.id) } }
                runCatching { dao.deleteFamily(familyId) }
                app.settings.setTheme(oldPreferences.theme)
                app.settings.setTab(oldPreferences.lastTab)
                app.settings.setDemo(oldPreferences.demoMode)
            }
            vm.selectDate(LocalDate.now())
        }
    }
}
