package com.studiostefan.lifestudio.domain.recurrence

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RecurrenceEngineTest {
    @Test fun monthlyThirtyFirstClampsWithoutDrift() {
        val rule = RecurrenceDefinition(LocalDate.parse("2026-01-31"), RecurrenceFrequency.MONTHLY)
        assertEquals(listOf("2026-01-31", "2026-02-28", "2026-03-31", "2026-04-30", "2026-05-31"), (0L..4L).map { rule.dateAt(it).toString() })
    }

    @Test fun leapDayReturnsToFebruaryTwentyNineAfterNonLeapYear() {
        val rule = RecurrenceDefinition(LocalDate.parse("2024-02-29"), RecurrenceFrequency.YEARLY)
        assertEquals(listOf("2024-02-29", "2025-02-28", "2026-02-28", "2027-02-28", "2028-02-29"), (0L..4L).map { rule.dateAt(it).toString() })
    }

    @Test fun intervalsAndInclusiveEndDate() {
        val rule = RecurrenceDefinition(LocalDate.parse("2026-12-01"), RecurrenceFrequency.WEEKLY, 3, LocalDate.parse("2027-01-05"))
        assertEquals(listOf("2026-12-01", "2026-12-22"), rule.overlappingOrdinals(LocalDate.parse("2026-12-01"), LocalDate.parse("2027-01-31"), 0).map { rule.dateAt(it).toString() })
    }

    @Test fun farFutureWindowIsCalculatedDirectly() {
        val rule = RecurrenceDefinition(LocalDate.parse("1900-01-31"), RecurrenceFrequency.MONTHLY)
        val ordinals = rule.overlappingOrdinals(LocalDate.parse("2200-02-01"), LocalDate.parse("2200-02-28"), 0)
        assertEquals(listOf(LocalDate.parse("2200-02-28")), ordinals.map(rule::dateAt))
    }

    @Test fun multidayOverlapIncludesEarlierStartingOccurrence() {
        val rule = RecurrenceDefinition(LocalDate.parse("2026-01-10"), RecurrenceFrequency.MONTHLY)
        val ordinals = rule.overlappingOrdinals(LocalDate.parse("2026-02-11"), LocalDate.parse("2026-02-12"), 2)
        assertTrue(ordinals.any { rule.dateAt(it) == LocalDate.parse("2026-02-10") })
    }

    @Test fun detectsCalendarOverlapWithoutMergingOccurrences() {
        val overlapping = RecurrenceDefinition(LocalDate.parse("2026-01-10"), RecurrenceFrequency.DAILY, 2)
        val separate = RecurrenceDefinition(LocalDate.parse("2026-01-10"), RecurrenceFrequency.DAILY, 3)
        assertTrue(overlapping.hasOverlappingOccurrences(2))
        assertEquals(false, separate.hasOverlappingOccurrences(2))
    }


    @Test fun weekdaysSkipWeekendsAndIncludePublicHolidays() {
        val friday = RecurrenceDefinition(LocalDate.parse("2026-12-24"), RecurrenceFrequency.WEEKDAYS)
        assertEquals(listOf("2026-12-24", "2026-12-25", "2026-12-28", "2026-12-29", "2026-12-30"),
            (0L..4L).map { friday.dateAt(it).toString() })
        val saturday = RecurrenceDefinition(LocalDate.parse("2026-12-26"), RecurrenceFrequency.WEEKDAYS)
        assertEquals(listOf("2026-12-28", "2026-12-29", "2026-12-30"), (0L..2L).map { saturday.dateAt(it).toString() })
        val sunday = RecurrenceDefinition(LocalDate.parse("2026-12-27"), RecurrenceFrequency.WEEKDAYS)
        assertEquals(LocalDate.parse("2026-12-28"), sunday.dateAt(0))
    }

    @Test fun weekdaysCanBeConsultedFarAheadAndEndDateIsInclusive() {
        val rule = RecurrenceDefinition(LocalDate.parse("2026-12-26"), RecurrenceFrequency.WEEKDAYS, untilDate = LocalDate.parse("2027-01-04"))
        val dates = rule.overlappingOrdinals(LocalDate.parse("2026-12-28"), LocalDate.parse("2027-01-04"), 0).map { rule.dateAt(it) }
        assertEquals(listOf(LocalDate.parse("2026-12-28"), LocalDate.parse("2026-12-29"), LocalDate.parse("2026-12-30"),
            LocalDate.parse("2026-12-31"), LocalDate.parse("2027-01-01"), LocalDate.parse("2027-01-04")), dates)
        assertEquals(LocalDate.parse("2027-01-04"), rule.dateAt(rule.firstOrdinalOnOrAfter(LocalDate.parse("2027-01-04"))))
    }

    @Test fun weekdaysRejectCustomIntervalsAndHaveNoWeekendOverlap() {
        assertThrows(IllegalArgumentException::class.java) {
            RecurrenceDefinition(LocalDate.parse("2026-12-07"), RecurrenceFrequency.WEEKDAYS, interval = 2)
        }
        val rule = RecurrenceDefinition(LocalDate.parse("2026-12-07"), RecurrenceFrequency.WEEKDAYS)
        assertEquals(listOf(1, 2, 3, 4, 5), (0L..4L).map { rule.dateAt(it).dayOfWeek.value })
    }
    @Test fun finiteSeriesOnlyWarnsWhenItContainsAnOverlappingPair() {
        val oneOccurrence = RecurrenceDefinition(LocalDate.parse("2026-01-10"), RecurrenceFrequency.DAILY, 1, LocalDate.parse("2026-01-10"))
        val twoOccurrences = oneOccurrence.copy(untilDate = LocalDate.parse("2026-01-11"))
        assertEquals(false, oneOccurrence.hasOverlappingOccurrences(2))
        assertTrue(twoOccurrences.hasOverlappingOccurrences(1))
    }
}
