package com.studiostefan.lifestudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RecurringOccurrenceEditUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun editThisOccurrenceOnlyPreservesSeriesAndExceptionsAfterReload() {
        val app = compose.activity.application as LifeStudioApplication
        val dao = app.liveDb.calendarDao()
        val repository = CalendarRepository(app.liveDb)
        val oldPreferences = runBlocking { app.settings.preferences.first() }
        val vm = ViewModelProvider(compose.activity)[CalendarViewModel::class.java]
        val suffix = UUID.randomUUID().toString()
        val familyId = "scope-ui-family-$suffix"
        val categoryId = "scope-ui-category-$suffix"
        val valueId = "scope-ui-value-$suffix"
        val seriesId = "scope-ui-series-$suffix"
        val anchor = LocalDate.of(2026, 12, 10)
        val selectedDate = anchor.plusDays(2)
        val until = anchor.plusDays(5)
        val rule = RecurrenceRuleEntity(seriesId, "DAILY", 1, until.toString(), anchor.toString())
        val root = EventEntity(seriesId, valueId, "Série horaire", anchor.toString(), anchor.toString(), "09:00", "10:00")

        try {
            runBlocking {
                app.settings.setDemo(false)
                app.settings.setTab(CalendarTab.DAY)
                dao.insertFamily(CategoryFamilyEntity(familyId, "Tests LIFE02C.2", 0))
                dao.insertCategory(CategoryEntity(categoryId, familyId, "Série horaire", 0))
                dao.insertValue(CategoryValueEntity(valueId, categoryId, "⏰", "Horaire", 0))
                repository.saveSeries(root, rule, creating = true)
                val earlierOccurrence = RecurringEventProjector.baseOccurrence(root, rule, 1).copy(description = "Exception préexistante")
                repository.editSeriesFromOccurrence(
                    earlierOccurrence, seriesId, 1, RecurrenceEditScope.THIS_OCCURRENCE,
                    "DAILY", 1, until.toString(), OccurrenceOverride.DESCRIPTION,
                )
            }
            vm.selectDate(selectedDate)
            vm.chooseTab(CalendarTab.DAY)
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("Série horaire").fetchSemanticsNodes().isNotEmpty()
            }

            // Follow the same visible path as a user: open the occurrence, enter edit, save, choose scope.
            compose.onNodeWithText("Série horaire").performClick()
            compose.onAllNodesWithText("09:00 – 10:00").assertCountEquals(2)
            compose.onNodeWithText("Modifier").performClick()
            compose.waitUntil(5_000) { vm.draft.value.occurrenceSeriesId == seriesId && vm.draft.value.occurrenceOrdinal == 2L }
            compose.runOnIdle {
                vm.updateDraft { it.copy(startTime = "14:00", endTime = "15:00") }
            }
            compose.onNodeWithText("Enregistrer").performClick()
            compose.onNodeWithText("Toute la série").performClick()
            compose.onNodeWithText("Cette occurrence uniquement").performClick()
            compose.onNodeWithText("Continuer").performClick()
            compose.waitUntil(10_000) {
                vm.events.value.any { it.id == "$seriesId@2" && it.startTime == "14:00" }
            }

            compose.onNodeWithText("Série horaire").performClick()
            compose.onAllNodesWithText("14:00 – 15:00").assertCountEquals(2)

            val projected = runBlocking {
                repository.eventsBetween(anchor, until).first().associateBy { it.recurrence?.ordinal }
            }
            assertEquals((0L..5L).toSet(), projected.keys)
            (0L..5L).forEach { ordinal ->
                val expectedStart = if (ordinal == 2L) "14:00" else "09:00"
                val expectedEnd = if (ordinal == 2L) "15:00" else "10:00"
                assertEquals(expectedStart, projected.getValue(ordinal).startTime)
                assertEquals(expectedEnd, projected.getValue(ordinal).endTime)
            }

            val savedRoot = requireNotNull(runBlocking { dao.event(seriesId) })
            assertEquals("09:00", savedRoot.startTime)
            assertEquals("10:00", savedRoot.endTime)
            val exceptions = runBlocking { dao.exceptionsForSeries(seriesId).associateBy { it.occurrenceOrdinal } }
            assertEquals(setOf(1L, 2L), exceptions.keys)
            assertEquals("Exception préexistante", exceptions.getValue(1L).description)
            assertEquals(OccurrenceOverride.DESCRIPTION, exceptions.getValue(1L).overrideMask)
            assertEquals(OccurrenceOverride.START_TIME or OccurrenceOverride.END_TIME, exceptions.getValue(2L).overrideMask)

            // A second Room connection verifies the same projections after database reload.
            val reopened = AppDatabase.create(compose.activity, "lifestudio.db")
            try {
                val afterReload = runBlocking { CalendarRepository(reopened).eventsBetween(anchor, until).first().associateBy { it.recurrence?.ordinal } }
                (0L..5L).forEach { ordinal ->
                    assertEquals(if (ordinal == 2L) "14:00" else "09:00", afterReload.getValue(ordinal).startTime)
                    assertEquals(if (ordinal == 2L) "15:00" else "10:00", afterReload.getValue(ordinal).endTime)
                }
            } finally {
                reopened.close()
            }
        } finally {
            runBlocking {
                runCatching { dao.event(seriesId)?.let { dao.deleteEvent(it) } }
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
