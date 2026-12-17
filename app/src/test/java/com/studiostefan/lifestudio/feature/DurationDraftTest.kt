package com.studiostefan.lifestudio.feature

import com.studiostefan.lifestudio.core.data.EventEntity
import com.studiostefan.lifestudio.domain.events.DurationFormat
import com.studiostefan.lifestudio.domain.events.EventInput
import com.studiostefan.lifestudio.domain.events.EventInputValidator
import com.studiostefan.lifestudio.feature.calendar.numericUnitForDraft
import org.junit.Assert.*
import org.junit.Test

class DurationDraftTest {
    @Test fun legacyReviewAndAutomaticDurationCanBeReopenedWithoutGenericUnit() {
        listOf("REVIEW", "AUTOMATIC_SCREEN_TIME", "MANUAL").forEach { source ->
            val event = EventEntity("id", "v", "PPC", "2026-12-17", "2026-12-17",
                source = source, numericUnit = "min", measurementType = "DURATION", durationMinutes = 300)
            val fields = DurationFormat.fields(event.durationMinutes!!)
            val input = EventInput(event.valueId, event.title, event.startDate, event.endDate, null, null,
                null, event.numericValue.orEmpty(), event.numericUnitForDraft(), "DURATION", "min", fields.first, fields.second)
            val result = EventInputValidator.validate(input, setOf("v"))
            assertEquals(300, result.durationMinutes)
            assertNull(result.numericUnit)
            assertEquals("min", event.numericUnit)
            assertThrows(IllegalArgumentException::class.java) {
                EventInputValidator.validate(input.copy(numericValue = "5"), setOf("v"))
            }
        }
    }

    @Test fun numericUnitsArePreservedForNumericEvents() {
        val event = EventEntity("id", "v", "Pesée", "2026-12-17", "2026-12-17",
            numericValue = "85.2", numericUnit = "kg", measurementType = "DECIMAL")
        assertEquals("kg", event.numericUnitForDraft())
    }
}
