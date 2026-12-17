package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DailyEventValueFormatterTest {
    private val category = CategoryEntity("c", "f", "PPC", 0, measureType = "DURATION", measureUnit = "min")
    private val choices = listOf(CategoryValueEntity("a", "c", "", "Utilisation complète", 0),
        CategoryValueEntity("b", "c", "", "Non utilisée", 1))
    private val event = EventEntity("e", "a", "Titre personnalisé", "2026-12-17", "2026-12-17")
    private fun suffix(e: EventEntity, c: CategoryEntity? = category, v: List<CategoryValueEntity> = choices) =
        DailyEventValueFormatter.suffix(e, c, v)

    @Test fun durationWinsAndSupportsZeroAndMoreThanADay() {
        assertEquals("5h30", suffix(event.copy(durationMinutes = 330)))
        assertEquals("0h00", suffix(event.copy(durationMinutes = 0)))
        assertEquals("26h10", suffix(event.copy(durationMinutes = 1570, source = "REVIEW")))
        assertEquals("Non utilisée", suffix(event.copy(valueId = "b")))
        assertEquals("Utilisation complète", suffix(event.copy(durationMinutes = null)))
        assertNull(suffix(event, v = choices.take(1)))
        assertNull(suffix(event.copy(valueId = "missing")))
    }

    @Test fun numbersPreservePrecisionUnitsAndMonetaryScale() {
        val numeric = category.copy(measureType = "DECIMAL", measureUnit = "kg")
        assertEquals("85,2 kg", suffix(event.copy(numericValue = "85.200"), numeric))
        assertEquals("-1,23456 kg", suffix(event.copy(numericValue = "-1.23456"), numeric))
        assertEquals("0 kg", suffix(event.copy(numericValue = "0"), numeric))
        assertEquals("35,50 €", suffix(event.copy(numericValue = "35.5"), numeric.copy(measureUnit = "€")))
        assertEquals("35,501 €", suffix(event.copy(numericValue = "35.501"), numeric.copy(measureUnit = "€")))
        assertEquals("3", suffix(event.copy(numericValue = "3"), numeric.copy(measureType = "INTEGER", measureUnit = null)))
        assertEquals("4,5 km", suffix(event.copy(numericValue = "4,5", numericUnit = "km"), null))
    }

    @Test fun changesAndRemovalUseCurrentValuesWithoutChangingTitle() {
        val measured = event.copy(durationMinutes = 330)
        assertEquals("5h30", suffix(measured))
        assertEquals("7h00", suffix(measured.copy(durationMinutes = 420)))
        assertEquals("Utilisation complète", suffix(measured.copy(durationMinutes = null)))
        assertEquals("Titre personnalisé", measured.title)
        val rule = RecurrenceRuleEntity("e", "DAILY", 1, null, "2026-12-17")
        val exception = OccurrenceExceptionEntity("e", 1, "OVERRIDE", OccurrenceOverride.DURATION_MINUTES,
            durationMinutes = 45)
        val date = LocalDate.parse("2026-12-18")
        val occurrence = RecurringEventProjector.project(listOf(measured), listOf(rule), listOf(exception), date, date).single()
        assertEquals("0h45", suffix(occurrence))
        assertEquals("Titre personnalisé", occurrence.title)
    }

    @Test fun automaticScreenTimeUsesTheSameSingleDuration() {
        val screen = event.copy(title = "Temps d’écran", source = "AUTOMATIC_SCREEN_TIME", durationMinutes = 90)
        assertEquals("1h30", suffix(screen, category.copy(measureType = null, measureUnit = null), choices.take(1)))
    }
}
