package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.CategoryEntity
import com.studiostefan.lifestudio.core.data.CategoryFamilyEntity
import com.studiostefan.lifestudio.core.data.CategoryValueEntity
import com.studiostefan.lifestudio.core.data.EventEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class Life04CalendarRulesTest {
    private val date = LocalDate.of(2026, 12, 11)
    private val families = listOf(
        CategoryFamilyEntity("other", "Autre", 22, "family:autre", "autre"),
        CategoryFamilyEntity("health", "Santé et soins", 2, "family:sante-et-soins", "sante-et-soins"),
        CategoryFamilyEntity("sleep", "Sommeil", 3, "family:sommeil", "sommeil"),
        CategoryFamilyEntity("weather", "Météo et nature", 19, "family:meteo-et-nature", "meteo-et-nature"),
        CategoryFamilyEntity("astro", "Astronomie", 20, "family:astronomie", "astronomie")
    )
    private val categories = families.mapIndexed { index, family ->
        CategoryEntity("cat-${family.id}", family.id, family.name, index + 1, monthlyDisplayPriority = "NORMAL")
    }
    private val values = categories.map { CategoryValueEntity("v-${it.id}", it.id, "🌱", it.name, 0) }

    @Test fun lowPriorityNeverUsesMonthlySlotsAndStillCountsInOverflow() {
        val normal = event("n", "cat-other").copy(monthlyPriority = "NORMAL")
        val events = listOf(normal) + (1..2).map { event("low$it", "cat-other").copy(monthlyPriority = "LOW") }

        assertEquals(1, CalendarEventRules.monthlyEmojiEvents(events, categories, values, 9).size)
        assertEquals(2, CalendarEventRules.monthlyOverflowCount(events, categories, values, 9))
        assertEquals(3, CalendarEventRules.monthlyOverflowCount(events, categories, values, 0))
        assertEquals(3, CalendarEventRules.forDay(date, events, categories, values).size)
    }

    @Test fun highAndNormalFillCapacityBeforeLowPriorityOverflow() {
        val events = listOf(
            event("h1", "cat-other").copy(monthlyPriority = "HIGH"),
            event("h2", "cat-other").copy(monthlyPriority = "HIGH"),
            *(1..5).map { event("n$it", "cat-other") }.toTypedArray(),
            *(1..3).map { event("l$it", "cat-other").copy(monthlyPriority = "LOW") }.toTypedArray()
        )
        assertEquals(7, CalendarEventRules.monthlyEmojiEvents(events, categories, values, 9).size)
        assertEquals(3, CalendarEventRules.monthlyOverflowCount(events, categories, values, 9))
        assertEquals(4, CalendarEventRules.monthlyOverflowCount(events, categories, values, 6))
        val secondDay = listOf(*(1..2).map { event("h$it", "cat-other").copy(monthlyPriority = "HIGH") }.toTypedArray(), *(1..9).map { event("n$it", "cat-other") }.toTypedArray(), *(1..4).map { event("l$it", "cat-other").copy(monthlyPriority = "LOW") }.toTypedArray())
        assertEquals(9, CalendarEventRules.monthlyEmojiEvents(secondDay, categories, values, 9).size)
        assertEquals(6, CalendarEventRules.monthlyOverflowCount(secondDay, categories, values, 9))
    }

    @Test fun categoryInheritedLowPriorityCanBeOverriddenForOneEvent() {
        val cat = categories.first { it.id == "cat-other" }.copy(monthlyDisplayPriority = "LOW")
        val events = listOf(event("inherits", cat.id), event("override", cat.id).copy(monthlyPriority = "HIGH"))
        assertEquals(listOf("override"), CalendarEventRules.monthlyEmojiEvents(events, categories.map { if (it.id == cat.id) cat else it }, values, 9).map { it.id })
    }

    @Test fun unscheduledEventsGroupByPreferredFamilyAndTimedEventsRemainChronological() {
        val unscheduled = listOf("other", "health", "sleep", "weather", "astro").map { id -> event("$id-no-time", "cat-$id") }
        val timed = listOf(event("late", "cat-astro", "18:00"), event("early", "cat-other", "07:30"))
        val result = CalendarEventRules.forDay(date, unscheduled + timed, categories, values, families)
        assertEquals(listOf("astro-no-time", "weather-no-time", "sleep-no-time", "health-no-time", "other-no-time", "early", "late"), result.map { it.id })
        assertEquals(result, CalendarEventRules.forWeekDay(date, unscheduled + timed, categories, values, families))
    }

    @Test fun fixedGridKeepsIncompleteRowsInThreeStableColumnsForOneThroughNineItems() {
        (1..9).forEach { count ->
            val rows = CalendarEventRules.fixedMonthlyEmojiRows((1..count).map { "e$it" }, 9)
            assertEquals((count + 2) / 3, rows.size)
            rows.forEach { assertEquals(3, it.size) }
            assertEquals("e1", rows.first().first())
            if (count >= 2) assertEquals("e2", rows.first()[1])
            if (count >= 3) assertEquals("e3", rows.first()[2])
            if (count % 3 != 0) assertEquals(null, rows.last().last())
        }
        assertEquals(2, CalendarEventRules.fixedMonthlyEmojiRows((1..9).map { "e$it" }, 6).size)
    }

    private fun event(id: String, categoryId: String, time: String? = null) = EventEntity(
        id = id, valueId = "v-$categoryId", title = id, startDate = date.toString(), endDate = date.toString(), startTime = time
    )
}
