package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.CategoryEntity
import com.studiostefan.lifestudio.core.data.CategoryValueEntity
import com.studiostefan.lifestudio.core.data.EventEntity
import java.time.LocalDate

object CalendarEventRules {
    val taskStates = setOf("TODO", "DONE", "CANCELLED")

    fun includesDate(event: EventEntity, date: LocalDate): Boolean =
        date.toString() >= event.startDate && date.toString() <= event.endDate && !(event.startTime != null && event.endTime == "00:00" && event.endDate > event.startDate && date.toString() == event.endDate)

    fun forDay(date: LocalDate, events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): List<EventEntity> =
        events.filter { includesDate(it, date) }.sortedWith(
            compareBy<EventEntity> { it.startTime != null }
                .thenBy { if (it.startTime == null) categoryPriority(it, categories, values) else 0 }
                .thenBy { it.startTime ?: "" }
                .thenBy { it.title }
        )

    fun forWeekDay(date: LocalDate, events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): List<EventEntity> =
        events.filter { includesDate(it, date) && isVisible(it, categories, values, weekly = true) }
            .sortedWith(compareBy<EventEntity> { it.startTime != null }.thenBy { if(it.startTime==null) categoryPriority(it,categories,values) else 0 }.thenBy { it.startTime ?: "" }.thenBy { it.title })

    fun forMonthCell(date: LocalDate, events: List<EventEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): List<EventEntity> =
        events.filter { includesDate(it, date) && isVisible(it, categories, values, weekly = false) }
            .sortedWith(compareBy<EventEntity> { categoryPriority(it, categories, values) }.thenBy { it.title })

    fun visibleEmojiCount(size: Int, capacity: Int = 6): Int = CalendarMath.visibleEmojiCount(size, capacity)
    fun visibleEmojiEvents(events: List<EventEntity>, capacity: Int = 6): List<EventEntity> = events.take(visibleEmojiCount(events.size, capacity))
    fun overflowCount(size: Int, capacity: Int = 6): Int = CalendarMath.overflowCount(size, capacity)
    fun overflowCount(events: List<EventEntity>, capacity: Int = 6): Int = overflowCount(events.size, capacity)

    fun requireValidTaskState(state: String?) {
        require(state == null || state in taskStates) { "Unsupported task state: $state" }
    }

    private fun isVisible(event: EventEntity, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, weekly: Boolean): Boolean {
        val value = values.firstOrNull { it.id == event.valueId } ?: return false
        val category = categories.firstOrNull { it.id == value.categoryId } ?: return false
        return if (weekly) category.showWeekly else category.showMonthly
    }

    private fun categoryPriority(event: EventEntity, categories: List<CategoryEntity>, values: List<CategoryValueEntity>): Int {
        val value = values.firstOrNull { it.id == event.valueId } ?: return Int.MAX_VALUE
        return categories.firstOrNull { it.id == value.categoryId }?.priority ?: Int.MAX_VALUE
    }
}
