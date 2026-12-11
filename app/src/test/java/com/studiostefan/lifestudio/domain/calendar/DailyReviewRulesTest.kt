package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.CategoryEntity
import com.studiostefan.lifestudio.core.data.EventEntity
import java.time.LocalDateTime
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class DailyReviewRulesTest {
    @Test fun ignoresTasksNotCompletedAndEventsOwnedByReview() {
        assertTrue(DailyReviewRules.isIndependentCompletedEvent(EventEntity("normal", "v", "Marche", "2026-12-07", "2026-12-07")))
        assertFalse(DailyReviewRules.isIndependentCompletedEvent(EventEntity("todo", "v", "Marche", "2026-12-07", "2026-12-07", taskState = "TODO")))
        assertFalse(DailyReviewRules.isIndependentCompletedEvent(EventEntity("cancelled", "v", "Marche", "2026-12-07", "2026-12-07", taskState = "CANCELLED")))
        assertFalse(DailyReviewRules.isIndependentCompletedEvent(EventEntity("review", "v", "Marche", "2026-12-07", "2026-12-07", source = "REVIEW", reviewDate = "2026-12-07", reviewItemId = "walk")))
    }

    @Test fun aggregatesOnlyDurationsAndKnownDistances() {
        val durationCategory = CategoryEntity("sleep", "family", "Sommeil", 0, measureType = "DURATION", measureUnit = "min")
        val duration = DailyReviewRules.aggregateMeasure(listOf(
            EventEntity("a", "v", "Sommeil", "2026-12-07", "2026-12-07", measurementType = "DURATION", durationMinutes = 90),
            EventEntity("b", "v", "Sommeil", "2026-12-07", "2026-12-07", measurementType = "DURATION", durationMinutes = 410)
        ), durationCategory)
        assertEquals("8:20", duration?.value)
        assertEquals(500, duration?.durationMinutes)

        val walk = CategoryEntity("walk", "family", "Marche", 0, measureType = "DECIMAL", measureUnit = "km")
        val distance = DailyReviewRules.aggregateMeasure(listOf(
            EventEntity("c", "v", "Marche", "2026-12-07", "2026-12-07", numericValue = "2.5", numericUnit = "km", measurementType = "DECIMAL"),
            EventEntity("d", "v", "Marche", "2026-12-07", "2026-12-07", numericValue = "1.25", numericUnit = "km", measurementType = "DECIMAL")
        ), walk)
        assertEquals("3.75", distance?.value)
        assertEquals("km", distance?.unit)

        val weight = CategoryEntity("weight", "family", "Poids", 0, measureType = "DECIMAL", measureUnit = "kg")
        assertNull(DailyReviewRules.aggregateMeasure(listOf(EventEntity("w", "v", "Poids", "2026-12-07", "2026-12-07", numericValue = "72", numericUnit = "kg", measurementType = "DECIMAL")), weight))
    }

    @Test fun reminderChoosesNextSelectedWeekdayWithoutCatchUp() {
        val settings = com.studiostefan.lifestudio.core.data.DailyReminderSettings(true, 21, 30, setOf(1, 3, 5))
        assertEquals(LocalDateTime.of(2026, 12, 7, 21, 30), DailyReminderSchedule.nextTrigger(settings, LocalDateTime.of(2026, 12, 7, 10, 0)))
        assertEquals(LocalDateTime.of(2026, 12, 9, 21, 30), DailyReminderSchedule.nextTrigger(settings, LocalDateTime.of(2026, 12, 7, 22, 0)))
        assertNull(DailyReminderSchedule.nextTrigger(settings.copy(weekdays = emptySet()), LocalDateTime.of(2026, 12, 7, 10, 0)))
    }

    @Test fun reminderEligibilityDependsOnlyOnEnabledStateAndSelectedDay() {
        val settings = com.studiostefan.lifestudio.core.data.DailyReminderSettings(true, 21, 30, setOf(1, 3, 5))
        assertTrue(DailyReminderSchedule.shouldNotify(settings, LocalDate.of(2026, 12, 11)))
        assertFalse(DailyReminderSchedule.shouldNotify(settings, LocalDate.of(2026, 12, 12)))
        assertFalse(DailyReminderSchedule.shouldNotify(settings.copy(enabled = false), LocalDate.of(2026, 12, 11)))
    }
}
