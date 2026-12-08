package com.studiostefan.lifestudio.domain.events

import org.junit.Assert.*
import org.junit.Test

class EventInputValidatorTest {
    private val allowed = setOf("cycling")
    private fun input(
        value: String? = "cycling", title: String = "  Sortie vélo  ",
        start: String = "2026-12-31", end: String = start,
        from: String? = null, until: String? = null, task: String? = null,
        amount: String = "", unit: String = "", type: String? = null, presetUnit: String? = null,
        durationHours: String = "", durationMinutes: String = ""
    ) = EventInput(value, title, start, end, from, until, task, amount, unit, type, presetUnit, durationHours, durationMinutes)

    @Test fun trimsTitleAndParsesFrenchDecimalExactly() {
        val result = EventInputValidator.validate(input(amount = "18,50", unit = "km"), allowed)
        assertEquals("Sortie vélo", result.title)
        assertEquals("18.5", result.numericValue)
        assertEquals("km", result.numericUnit)
        assertNull(result.measurementType)
    }

    @Test fun acceptsEverySupportedTaskStateAndOrdinaryEvent() {
        listOf(null, "TODO", "DONE", "CANCELLED").forEach { state ->
            assertEquals(state, EventInputValidator.validate(input(task = state), allowed).taskState)
        }
    }

    @Test fun rejectsMissingTitleAndUnauthorizedValue() {
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(title = " "), allowed)
        }
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(value = "unknown"), allowed)
        }
    }

    @Test fun validatesDatesTimesAndEndBoundaries() {
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(start = "2027-01-02", end = "2027-01-01"), allowed)
        }
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(from = null, until = "10:00"), allowed)
        }
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(from = "11:00", until = "10:00"), allowed)
        }
        val acrossLeapDay = EventInputValidator.validate(
            input(start = "2028-02-28", end = "2028-03-01", from = "23:00", until = "00:00"), allowed
        )
        assertEquals("2028-03-01", acrossLeapDay.endDate.toString())
    }

    @Test fun durationUsesUnboundedHoursAndIntegerMinutes() {
        listOf("0:15" to 15, "1:30" to 90, "7:25" to 445, "26:10" to 1570).forEach { (text, minutes) ->
            assertEquals(minutes, DurationFormat.parse(text))
            assertEquals(text, DurationFormat.format(minutes))
        }
        assertEquals(0, DurationFormat.parse("0:00"))
        assertEquals(90, DurationFormat.parse("01:30"))
        assertEquals("1:30", DurationFormat.format(90))
        listOf("-1:00", "1:60", "1:5", "24:99").forEach { value ->
            assertThrows(IllegalArgumentException::class.java) { DurationFormat.parse(value) }
        }
    }

    @Test fun configuredIntegerRejectsFractionAndSuppliesItsUnit() {
        val result = EventInputValidator.validate(input(amount = "18", unit = "", type = "INTEGER", presetUnit = "bpm"), allowed)
        assertEquals("18", result.numericValue)
        assertEquals("bpm", result.numericUnit)
        assertEquals("INTEGER", result.measurementType)
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(amount = "18,5", unit = "", type = "INTEGER", presetUnit = "bpm"), allowed)
        }
    }

    @Test fun configuredDurationIsOptionalAndNotATimeOfDay() {
        val blank = EventInputValidator.validate(input(type = "DURATION"), allowed)
        assertNull(blank.durationMinutes)
        val duration = EventInputValidator.validate(input(type = "DURATION", durationHours = "26", durationMinutes = "10"), allowed)
        assertEquals(1570, duration.durationMinutes)
        assertEquals("DURATION", duration.measurementType)
        assertNull(duration.numericValue)
    }

    @Test fun durationFieldsAcceptIndependentOptionalIntegerInputs() {
        assertNull(DurationFormat.parseFields("", ""))
        assertEquals(387, DurationFormat.parseFields("6", "27"))
        assertEquals(1570, DurationFormat.parseFields("26", "10"))
        assertEquals(15, DurationFormat.parseFields("", "15"))
        assertEquals(420, DurationFormat.parseFields("7", ""))
        assertEquals(0, DurationFormat.parseFields("", "0"))
        assertEquals("26:10", DurationFormat.format(DurationFormat.parseFields("26", "10")!!))
        assertEquals("0:15", DurationFormat.format(DurationFormat.parseFields("", "15")!!))
        assertEquals("7:00", DurationFormat.format(DurationFormat.parseFields("7", "")!!))
    }

    @Test fun durationFieldsRejectNonIntegersInvalidMinutesAndOverflow() {
        listOf("-1", "1.5", "1a").forEach { hours ->
            assertThrows(IllegalArgumentException::class.java) { DurationFormat.parseFields(hours, "0") }
        }
        listOf("-1", "1.5", "60", "999999999999999999999").forEach { minutes ->
            assertThrows(IllegalArgumentException::class.java) { DurationFormat.parseFields("1", minutes) }
        }
        assertThrows(IllegalArgumentException::class.java) { DurationFormat.parseFields("999999999999999999999", "") }
    }

    @Test fun requiresNumericValueAndUnitTogether() {
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(amount = "18,5"), allowed)
        }
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(unit = "km"), allowed)
        }
        assertThrows(IllegalArgumentException::class.java) {
            EventInputValidator.validate(input(amount = "18,x", unit = "km"), allowed)
        }
    }
}
