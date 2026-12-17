package com.studiostefan.lifestudio.core.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecurringEventProjectorTest {
    private val template = EventEntity("series", "value", "Voyage", "2026-01-10", "2026-01-12", taskState = "DONE")
    private val rule = RecurrenceRuleEntity("series", "MONTHLY", 1, null, "2026-01-10")

    @Test fun projectsMultidayOccurrencesOnEachQueriedPeriod() {
        val feb = RecurringEventProjector.project(listOf(template), listOf(rule), emptyList(), LocalDate.parse("2026-02-11"), LocalDate.parse("2026-02-11"))
        assertEquals(1, feb.size)
        assertEquals("2026-02-10", feb.single().startDate)
        assertEquals("2026-02-12", feb.single().endDate)
        assertEquals("TODO", feb.single().taskState)
    }

    @Test fun movedOccurrenceIsFoundInDestinationWindowAndHiddenAtOrigin() {
        val exception = OccurrenceExceptionEntity("series", 1, "OVERRIDE", OccurrenceOverride.START_DATE or OccurrenceOverride.END_DATE,
            startDate = "2026-03-20", endDate = "2026-03-22")
        val atOld = RecurringEventProjector.project(listOf(template), listOf(rule), listOf(exception), LocalDate.parse("2026-02-10"), LocalDate.parse("2026-02-12"))
        val atNew = RecurringEventProjector.project(listOf(template), listOf(rule), listOf(exception), LocalDate.parse("2026-03-21"), LocalDate.parse("2026-03-21"))
        assertFalse(atOld.any { it.recurrence?.ordinal == 1L })
        assertEquals("2026-03-20", atNew.single().startDate)
        assertEquals("series@1", atNew.single().id)
    }

    @Test fun cancellationPersistsAsMissingOccurrence() {
        val exception = OccurrenceExceptionEntity("series", 1, "CANCELLED")
        val values = RecurringEventProjector.project(listOf(template), listOf(rule), listOf(exception), LocalDate.parse("2026-02-01"), LocalDate.parse("2026-02-28"))
        assertTrue(values.isEmpty())
    }

    @Test fun customFieldsOverlayTemplateAndTaskStatusDoesNotLeak() {
        val exception = OccurrenceExceptionEntity("series", 1, "OVERRIDE", OccurrenceOverride.TITLE or OccurrenceOverride.TASK_STATE,
            title = "Voyage décalé", taskState = "DONE")
        val projected = RecurringEventProjector.project(listOf(template), listOf(rule), listOf(exception), LocalDate.parse("2026-02-10"), LocalDate.parse("2026-02-10"))
        assertEquals("Voyage décalé", projected.single().title)
        assertEquals("DONE", projected.single().taskState)
        assertEquals("TODO", RecurringEventProjector.project(listOf(template),listOf(rule),emptyList(),LocalDate.parse("2026-03-10"),LocalDate.parse("2026-03-10")).single().taskState)
    }


    @Test fun recurringTimesAndLocationAreProjectedAndOccurrenceCanOverrideThem() {
        val timed = template.copy(startTime = "09:15", endTime = "10:00", locationText = "Studio")
        val exception = OccurrenceExceptionEntity("series", 1, "OVERRIDE", OccurrenceOverride.START_TIME or OccurrenceOverride.LOCATION,
            startTime = "11:30", locationText = "Salle 2")
        val base = RecurringEventProjector.project(listOf(timed), listOf(rule), emptyList(), LocalDate.parse("2026-02-10"), LocalDate.parse("2026-02-10")).single()
        assertEquals("09:15", base.startTime)
        assertEquals("10:00", base.endTime)
        assertEquals("Studio", base.locationText)
        val changed = RecurringEventProjector.project(listOf(timed), listOf(rule), listOf(exception), LocalDate.parse("2026-02-10"), LocalDate.parse("2026-02-10")).single()
        assertEquals("11:30", changed.startTime)
        assertEquals("10:00", changed.endTime)
        assertEquals("Salle 2", changed.locationText)
        assertEquals("09:15 – 00:00", com.studiostefan.lifestudio.domain.calendar.CalendarEventRules.timeLabel(base, LocalDate.parse(base.startDate)))
        assertEquals("00:00 – 00:00", com.studiostefan.lifestudio.domain.calendar.CalendarEventRules.timeLabel(base, LocalDate.parse(base.startDate).plusDays(1)))
        assertEquals("00:00 – 10:00", com.studiostefan.lifestudio.domain.calendar.CalendarEventRules.timeLabel(base, LocalDate.parse(base.endDate)))
        assertEquals("09:15 – 10:00", com.studiostefan.lifestudio.domain.calendar.CalendarEventRules.timeLabel(timed.copy(startDate = base.startDate, endDate = base.startDate), LocalDate.parse(base.startDate)))
    }
    @Test fun startDateOverridePreservesMultidayDuration() {
        val exception = OccurrenceExceptionEntity("series", 1, "OVERRIDE", OccurrenceOverride.START_DATE, startDate="2026-03-20")
        val moved = RecurringEventProjector.project(listOf(template),listOf(rule),listOf(exception),LocalDate.parse("2026-03-21"),LocalDate.parse("2026-03-21")).single()
        assertEquals("2026-03-22",moved.endDate)
    }
}
