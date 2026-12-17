package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.EventEntity
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CalendarEventRulesMidnightTest {
    @Test fun overnightSegmentsUseTheirOwnDayForDisplayAndOrdering() {
        val overnight = EventEntity("night", "v", "Nuit", "2026-12-16", "2026-12-17", "21:30", "00:30")
        val morning = EventEntity("morning", "v", "Matin", "2026-12-17", "2026-12-17", "08:00", "09:00")
        val first = LocalDate.parse("2026-12-16")
        val next = first.plusDays(1)
        assertEquals("21:30 – 00:00", CalendarEventRules.timeLabel(overnight, first))
        assertEquals("00:00 – 00:30", CalendarEventRules.timeLabel(overnight, next))
        assertEquals(listOf("night", "morning"), CalendarEventRules.forDay(next, listOf(morning, overnight), emptyList(), emptyList()).map { it.id })
        assertEquals("21:30", overnight.startTime)
        assertEquals("00:30", overnight.endTime)
    }

    @Test fun intermediateDaysAndMovedRecurringOccurrencesUseProjectedDates() {
        val template = EventEntity("series", "v", "Séjour", "2026-12-16", "2026-12-19", "21:30", "00:30")
        val rule = com.studiostefan.lifestudio.core.data.RecurrenceRuleEntity("series", "WEEKLY", 1, null, "2026-12-16")
        val exception = com.studiostefan.lifestudio.core.data.OccurrenceExceptionEntity("series", 1, "OVERRIDE",
            com.studiostefan.lifestudio.core.data.OccurrenceOverride.START_DATE, startDate = "2026-12-25")
        val date = LocalDate.parse("2026-12-26")
        val projected = com.studiostefan.lifestudio.core.data.RecurringEventProjector.project(listOf(template), listOf(rule), listOf(exception), date, date).single()
        assertEquals("00:00 – 00:00", CalendarEventRules.timeLabel(projected, date))
        assertEquals("00:00 – 00:30", CalendarEventRules.timeLabel(projected, date.plusDays(2)))
        assertEquals("2026-12-25", projected.startDate)
    }
    @Test fun anEventEndingAtMidnightDoesNotOccupyTheEndDate() {
        val event = EventEntity("overnight", "value", "Train", "2026-12-31", "2027-01-01", "23:00", "00:00")
        assertTrue(CalendarEventRules.includesDate(event, LocalDate.of(2026, 12, 31)))
        assertFalse(CalendarEventRules.includesDate(event, LocalDate.of(2027, 1, 1)))
    }

    @Test fun anUntimedMultiDayEventIncludesBothBoundaryDates() {
        val event = EventEntity("stay", "value", "Séjour", "2028-02-28", "2028-03-01")
        assertTrue(CalendarEventRules.includesDate(event, LocalDate.of(2028, 2, 28)))
        assertTrue(CalendarEventRules.includesDate(event, LocalDate.of(2028, 3, 1)))
    }
}
