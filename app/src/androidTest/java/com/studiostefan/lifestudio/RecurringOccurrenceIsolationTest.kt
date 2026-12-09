package com.studiostefan.lifestudio

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecurringOccurrenceIsolationTest {
    @Test fun editScopesRemainIsolatedForAllFiveFrequencies() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "life02c2-scope-${UUID.randomUUID()}.db"
        var db = AppDatabase.create(context, name)
        try {
            val dao = db.calendarDao()
            val repository = CalendarRepository(db)
            dao.insertFamily(CategoryFamilyEntity("scope-family", "Portées test", 0))
            dao.insertCategory(CategoryEntity("scope-category", "scope-family", "Portées test", 0))
            dao.insertValue(CategoryValueEntity("scope-value", "scope-category", "🔁", "Série", 0))
            val anchor = LocalDate.of(2026, 12, 10)

            RecurrenceFrequency.values().forEach { frequency ->
                RecurrenceEditScope.values().forEach { editScope ->
                    val seriesId = "scope-${frequency.name}-${editScope.name}"
                    val rule = RecurrenceRuleEntity(seriesId, frequency.name, 1, null, anchor.toString())
                    val root = EventEntity(seriesId, "scope-value", "Initial", anchor.toString(), anchor.toString(), "09:00", "10:00")
                    repository.saveSeries(root, rule, creating = true)
                    val beforeIds = dao.allEvents().mapTo(mutableSetOf()) { it.id }
                    val selected = RecurringEventProjector.baseOccurrence(root, rule, 2)
                    repository.editSeriesFromOccurrence(
                        selected.copy(title = "Modifié", startTime = "14:00", endTime = "15:00"),
                        seriesId, 2, editScope, frequency.name, 1, null,
                        OccurrenceOverride.TITLE or OccurrenceOverride.START_TIME or OccurrenceOverride.END_TIME,
                    )

                    val lastDate = RecurrenceDefinition(anchor, frequency).dateAt(5)
                    val ownedSeriesIds = dao.allEvents().filter { it.id == seriesId || it.id !in beforeIds }.map { it.id }.toSet()
                    val byOrdinal = repository.eventsBetween(anchor, lastDate).first()
                        .mapNotNull { event -> event.recurrence?.let { it.ordinal to event } }
                        .filter { (_, event) -> event.recurrence?.seriesId in ownedSeriesIds }
                        .associate { it }
                    assertEquals("$frequency / $editScope occurrence count", (0L..5L).toSet(), byOrdinal.keys)

                    (0L..5L).forEach { ordinal ->
                        val shouldBeChanged = when (editScope) {
                            RecurrenceEditScope.THIS_OCCURRENCE -> ordinal == 2L
                            RecurrenceEditScope.THIS_AND_FOLLOWING -> ordinal >= 2L
                            RecurrenceEditScope.ENTIRE_SERIES -> true
                        }
                        val event = byOrdinal.getValue(ordinal)
                        assertEquals("$frequency / $editScope / $ordinal title", if (shouldBeChanged) "Modifié" else "Initial", event.title)
                        assertEquals("$frequency / $editScope / $ordinal start", if (shouldBeChanged) "14:00" else "09:00", event.startTime)
                        assertEquals("$frequency / $editScope / $ordinal end", if (shouldBeChanged) "15:00" else "10:00", event.endTime)
                    }
                    if (editScope == RecurrenceEditScope.THIS_OCCURRENCE) {
                        assertEquals("$frequency root unchanged", "Initial", requireNotNull(dao.event(seriesId)).title)
                    }
                }
            }
            assertTrue("Every frequency and scope retained its recurrence definition", dao.allEvents().size >= 15)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun oneOccurrenceCanOverrideEveryEditableFieldWithoutLosingExistingExceptionsAfterReload() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "life02c2-fields-${UUID.randomUUID()}.db"
        var db = AppDatabase.create(context, name)
        val anchor = LocalDate.of(2026, 12, 10)
        val movedDate = anchor.plusDays(20)
        val seriesId = "all-fields-series"
        val durationSeriesId = "duration-series"
        try {
            val dao = db.calendarDao()
            val repository = CalendarRepository(db)
            dao.insertFamily(CategoryFamilyEntity("fields-family", "Champs test", 0))
            dao.insertCategory(CategoryEntity("fields-category-a", "fields-family", "A", 0))
            dao.insertCategory(CategoryEntity("fields-category-b", "fields-family", "B", 1))
            dao.insertValue(CategoryValueEntity("fields-value-a", "fields-category-a", "A", "Valeur A", 0))
            dao.insertValue(CategoryValueEntity("fields-value-b", "fields-category-b", "B", "Valeur B", 0))

            val rule = RecurrenceRuleEntity(seriesId, "DAILY", 1, anchor.plusDays(5).toString(), anchor.toString())
            val root = EventEntity(seriesId, "fields-value-a", "Initial", anchor.toString(), anchor.toString(), "09:00", "10:00",
                description = "Description source", taskState = "TODO", numericValue = "18.5", numericUnit = "km",
                measurementType = "DECIMAL", monthlyPriority = "HIGH", locationText = "Studio")
            repository.saveSeries(root, rule, creating = true)

            val targetBase = RecurringEventProjector.baseOccurrence(root, rule, 2)
            repository.editSeriesFromOccurrence(
                targetBase.copy(description = "Description personnalisée préexistante"), seriesId, 2,
                RecurrenceEditScope.THIS_OCCURRENCE, "DAILY", 1, rule.untilDate, OccurrenceOverride.DESCRIPTION,
            )
            val selected = repository.eventsBetween(anchor.plusDays(2), anchor.plusDays(2)).first().single()
            val edited = selected.copy(
                valueId = "fields-value-b", title = "Personnalisé", startDate = movedDate.toString(), endDate = movedDate.toString(),
                startTime = "14:00", endTime = "15:00", taskState = "DONE", numericValue = "22.75", numericUnit = "mi",
                measurementType = "GENERIC", monthlyPriority = "LOW", locationText = "Nouvelle salle",
            )
            val changedFields = OccurrenceOverride.VALUE_ID or OccurrenceOverride.TITLE or OccurrenceOverride.START_DATE or
                OccurrenceOverride.END_DATE or OccurrenceOverride.START_TIME or OccurrenceOverride.END_TIME or
                OccurrenceOverride.TASK_STATE or OccurrenceOverride.NUMERIC_VALUE or OccurrenceOverride.NUMERIC_UNIT or
                OccurrenceOverride.MEASUREMENT_TYPE or OccurrenceOverride.MONTHLY_PRIORITY or OccurrenceOverride.LOCATION
            repository.editSeriesFromOccurrence(edited, seriesId, 2, RecurrenceEditScope.THIS_OCCURRENCE,
                "DAILY", 1, rule.untilDate, changedFields)

            val beforeMove = repository.eventsBetween(anchor, anchor.plusDays(5)).first().associateBy { it.recurrence?.ordinal }
            assertEquals(setOf(0L, 1L, 3L, 4L, 5L), beforeMove.keys)
            assertEquals("Initial", requireNotNull(dao.event(seriesId)).title)
            assertEquals("09:00", requireNotNull(dao.event(seriesId)).startTime)
            val personalized = repository.eventsBetween(movedDate, movedDate).first().single()
            assertEquals("$seriesId@2", personalized.id)
            assertEquals("fields-value-b", personalized.valueId)
            assertEquals("Personnalisé", personalized.title)
            assertEquals("14:00", personalized.startTime)
            assertEquals("15:00", personalized.endTime)
            assertEquals("Description personnalisée préexistante", personalized.description)
            assertEquals("DONE", personalized.taskState)
            assertEquals("22.75", personalized.numericValue)
            assertEquals("mi", personalized.numericUnit)
            assertEquals("GENERIC", personalized.measurementType)
            assertEquals("LOW", personalized.monthlyPriority)
            assertEquals("Nouvelle salle", personalized.locationText)

            val targetException = dao.exceptionsForSeries(seriesId).single { it.occurrenceOrdinal == 2L }
            assertEquals(OccurrenceOverride.DESCRIPTION or changedFields, targetException.overrideMask)
            assertEquals("Description personnalisée préexistante", targetException.description)

            val durationRule = RecurrenceRuleEntity(durationSeriesId, "DAILY", 1, null, anchor.toString())
            val durationRoot = EventEntity(durationSeriesId, "fields-value-a", "Durée", anchor.toString(), anchor.toString(),
                measurementType = "DURATION", durationMinutes = 60)
            repository.saveSeries(durationRoot, durationRule, creating = true)
            val durationTarget = RecurringEventProjector.baseOccurrence(durationRoot, durationRule, 2)
            repository.editSeriesFromOccurrence(durationTarget.copy(durationMinutes = 135), durationSeriesId, 2,
                RecurrenceEditScope.THIS_OCCURRENCE, "DAILY", 1, null, OccurrenceOverride.DURATION_MINUTES)

            db.close()
            db = AppDatabase.create(context, name)
            val reloaded = CalendarRepository(db)
            val reloadedBase = reloaded.eventsBetween(anchor, anchor.plusDays(5)).first()
                .filter { it.recurrence?.seriesId == seriesId }.associateBy { it.recurrence?.ordinal }
            assertEquals("09:00", reloadedBase.getValue(0L).startTime)
            assertEquals("09:00", reloadedBase.getValue(1L).startTime)
            assertEquals("09:00", reloadedBase.getValue(3L).startTime)
            val reloadedTarget = reloaded.eventsBetween(movedDate, movedDate).first().single { it.id == "$seriesId@2" }
            assertEquals("14:00", reloadedTarget.startTime)
            assertEquals("15:00", reloadedTarget.endTime)
            assertEquals("Description personnalisée préexistante", reloadedTarget.description)
            val durationOccurrences = reloaded.eventsBetween(anchor, anchor.plusDays(2)).first()
                .filter { it.recurrence?.seriesId == durationSeriesId }.associateBy { it.recurrence?.ordinal }
            assertEquals(60, durationOccurrences.getValue(0L).durationMinutes)
            assertEquals(135, durationOccurrences.getValue(2L).durationMinutes)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
