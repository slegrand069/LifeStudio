package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.EventEntity
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CalendarEventRulesMidnightTest {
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