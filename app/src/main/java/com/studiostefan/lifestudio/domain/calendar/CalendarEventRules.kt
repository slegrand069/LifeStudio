package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.CategoryEntity
import com.studiostefan.lifestudio.core.data.CategoryValueEntity
import com.studiostefan.lifestudio.core.data.EventEntity
import java.time.LocalDate

object CalendarEventRules {
    val taskStates = setOf("TODO", "DONE", "CANCELLED")

    fun includesDate(event: EventEntity, date: LocalDate): Boolean =
        date.toString() >= event.startDate && date.toString() <= event.endDate &&
            !(event.startTime != null && event.endTime == "00:00" && event.endDate > event.startDate && date.toString() == event.endDate)

    fun timeLabel(event: EventEntity, date: LocalDate): String? {
        val dateLabel = when (date.toString()) {
            event.startDate -> event.startTime?.let { if (event.endDate == event.startDate && event.endTime != null) it + " – " + event.endTime else it }
            event.endDate -> event.endTime
            else -> null
        }
        if (dateLabel != null || event.recurrence == null || date.toString() !in event.startDate..event.endDate) return dateLabel

        // A recurring occurrence remains one scheduled item across its whole date span.
        // On intermediate days, retain its hours instead of comparing against the series anchor.
        return event.startTime?.let { start -> event.endTime?.let { "$start – $it" } ?: start }
    }

    fun forDay(date: LocalDate, events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, families: List<com.studiostefan.lifestudio.core.data.CategoryFamilyEntity> = emptyList()): List<EventEntity> =
        events.filter { includesDate(it, date) }.sortedWith(calendarOrder(categories, values, families))

    fun forWeekDay(date: LocalDate, events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, families: List<com.studiostefan.lifestudio.core.data.CategoryFamilyEntity> = emptyList()): List<EventEntity> =
        events.filter { includesDate(it, date) && isVisible(it, categories, values, weekly = true) }
            .sortedWith(calendarOrder(categories, values, families))

    /** Monthly priority applies only here, before the caller applies the cell's 6/9 item capacity. */
    fun forMonthCell(date: LocalDate, events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): List<EventEntity> =
        events.filter { includesDate(it, date) && isVisible(it, categories, values, weekly = false) }
            .sortedWith(compareByDescending<EventEntity> { effectiveMonthlyPriority(it, categories, values).weight }
                .thenBy { it.startTime != null }
                .thenBy { it.startTime.orEmpty() }
                .thenBy { categoryPriority(it, categories, values) }
                .thenBy { it.title.lowercase() }
                .thenBy { it.id })

    fun effectiveMonthlyPriority(event: EventEntity, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): MonthlyDisplayPriority =
        MonthlyDisplayPriority.parse(event.monthlyPriority ?: categoryFor(event, categories, values)?.monthlyDisplayPriority)

    fun eligibleMonthlyEmojiEvents(events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): List<EventEntity> =
        events.filter { effectiveMonthlyPriority(it, categories, values) != MonthlyDisplayPriority.LOW }

    fun monthlyEmojiEvents(events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, capacity: Int): List<EventEntity> =
        eligibleMonthlyEmojiEvents(events, categories, values).take(capacity)

    fun monthlyOverflowCount(events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, capacity: Int): Int =
        events.size - monthlyEmojiEvents(events, categories, values, capacity).size

    fun fixedMonthlyEmojiRows(emojis: List<String>, capacity: Int): List<List<String?>> =
        emojis.take(capacity).chunked(3).map { row -> List(3) { column -> row.getOrNull(column) } }

    fun visibleEmojiCount(size: Int, capacity: Int = 6): Int = CalendarMath.visibleEmojiCount(size, capacity)
    fun visibleEmojiEvents(events: List<EventEntity>, capacity: Int = 6): List<EventEntity> = events.take(visibleEmojiCount(events.size, capacity))
    fun overflowCount(size: Int, capacity: Int = 6): Int = CalendarMath.overflowCount(size, capacity)
    fun overflowCount(events: List<EventEntity>, capacity: Int = 6): Int = overflowCount(events.size, capacity)

    fun requireValidTaskState(state: String?) {
        require(state == null || state in taskStates) { "Unsupported task state: $state" }
    }

    private fun calendarOrder(categories: List<CategoryEntity>, values: List<CategoryValueEntity>, families: List<com.studiostefan.lifestudio.core.data.CategoryFamilyEntity>) =
        compareBy<EventEntity> { it.startTime != null }
            .thenBy { if (it.startTime == null) familyDisplayOrder(it, categories, values, families) else 0 }
            .thenBy { it.startTime.orEmpty() }
            .thenBy { categoryPriority(it, categories, values) }
            .thenBy { it.title.lowercase() }
            .thenBy { it.id }

    private fun isVisible(event: EventEntity, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, weekly: Boolean): Boolean {
        val category = categoryFor(event, categories, values) ?: return false
        return if (weekly) category.showWeekly else category.showMonthly
    }

    private fun categoryFor(event: EventEntity, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): CategoryEntity? =
        values.firstOrNull { it.id == event.valueId }?.let { value -> categories.firstOrNull { it.id == value.categoryId } }

    private fun categoryPriority(event: EventEntity, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): Int =
        categoryFor(event, categories, values)?.priority ?: Int.MAX_VALUE

    private fun familyDisplayOrder(event: EventEntity, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, families: List<com.studiostefan.lifestudio.core.data.CategoryFamilyEntity>): Int {
        val familyId = categoryFor(event, categories, values)?.familyId ?: return Int.MAX_VALUE
        val family = families.firstOrNull { it.id == familyId } ?: return Int.MAX_VALUE
        val key = family.seedKey ?: family.systemCode?.removePrefix("family:")
        val preferred = when (key) {
            "astronomie", "astronomy" -> 0
            "meteo-et-nature", "weather-and-nature" -> 1
            "sommeil", "sleep" -> 2
            "sante-et-soins", "health-and-care" -> 3
            else -> 4
        }
        return preferred * 100_000 + family.priority
    }
}
