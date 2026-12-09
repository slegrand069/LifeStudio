package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.CategoryEntity
import com.studiostefan.lifestudio.core.data.CategoryValueEntity
import com.studiostefan.lifestudio.core.data.EventEntity
import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarMathTest {
    @Test fun weeksStartOnMondayAndContainSevenDays() {
        val days = CalendarMath.weekDays(LocalDate.of(2026, 12, 9))
        assertEquals(DayOfWeek.MONDAY, days.first().dayOfWeek)
        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 12, 7), days.first())
    }

    @Test fun dayNavigationCrossesMonthAndYearBoundaries() {
        assertEquals(LocalDate.of(2027, 1, 1), CalendarMath.next(LocalDate.of(2026, 12, 31), "DAY"))
        assertEquals(LocalDate.of(2026, 12, 31), CalendarMath.previous(LocalDate.of(2027, 1, 1), "DAY"))
    }

    @Test fun monthNavigationUsesTheReferenceDate() {
        assertEquals(LocalDate.of(2027, 1, 7), CalendarMath.next(LocalDate.of(2026, 12, 7), "MONTH"))
        assertEquals(LocalDate.of(2026, 11, 7), CalendarMath.previous(LocalDate.of(2026, 12, 7), "MONTH"))
    }

    @Test fun leapYearFebruaryHasTwentyNineDays() {
        assertEquals(29, YearMonth.of(2028, 2).lengthOfMonth())
        assertEquals(28, YearMonth.of(2027, 2).lengthOfMonth())
    }

    @Test fun monthGridUsesFourToSixRows() {
        assertEquals(4, CalendarMath.monthCells(LocalDate.of(2021, 2, 1)).size / 7)
        assertEquals(5, CalendarMath.monthCells(LocalDate.of(2026, 12, 1)).size / 7)
        assertEquals(6, CalendarMath.monthCells(LocalDate.of(2026, 8, 1)).size / 7)
    }

    @Test fun adjacentCellsAreIncluded() {
        val cells = CalendarMath.monthCells(LocalDate.of(2026, 12, 15))
        assertEquals(LocalDate.of(2026, 11, 30), cells.first())
        assertTrue(cells.contains(LocalDate.of(2026, 12, 15)))
        assertEquals(LocalDate.of(2027, 1, 3), cells.last())
    }

    @Test fun daySortPutsUntimedEventsBeforeChronologicalEvents() {
        val categories = listOf(CategoryEntity("first", "f", "First", 0), CategoryEntity("second", "f", "Second", 1))
        val values = listOf(CategoryValueEntity("v1", "first", "🎵", "Music", 0), CategoryValueEntity("v2", "second", "📚", "Read", 0))
        val events = listOf(
            event("late", "v1", "Late timed", "2026-12-07", time="18:00"),
            event("early", "v1", "Early timed", "2026-12-07", time="08:30"),
            event("priority2", "v2", "Later category", "2026-12-07"),
            event("priority1", "v1", "First category", "2026-12-07")
        )
        assertEquals(listOf("priority1", "priority2", "early", "late"), CalendarEventRules.forDay(LocalDate.of(2026, 12, 7), events, categories, values).map { it.id })
    }

    @Test fun multiDayEventsAppearOnEveryCoveredDateIncludingEnds() {
        val stay = event("stay", "v", "Stay", "2026-12-12", end="2026-12-14")
        assertTrue(CalendarEventRules.includesDate(stay, LocalDate.of(2026, 12, 12)))
        assertTrue(CalendarEventRules.includesDate(stay, LocalDate.of(2026, 12, 14)))
        assertFalse(CalendarEventRules.includesDate(stay, LocalDate.of(2026, 12, 15)))
    }

    @Test fun weeklyAndMonthlyVisibilityAreIndependent() {
        val categories = listOf(CategoryEntity("shown", "f", "Shown", 0, true, true), CategoryEntity("weekOnly", "f", "Week only", 1, true, false), CategoryEntity("hidden", "f", "Hidden", 2, false, false))
        val values = listOf(CategoryValueEntity("a", "shown", "🎵", "A", 0), CategoryValueEntity("b", "weekOnly", "📚", "B", 0), CategoryValueEntity("c", "hidden", "🫥", "C", 0))
        val date = LocalDate.of(2026, 12, 7)
        val events = listOf(event("a", "a", "A", date.toString()), event("b", "b", "B", date.toString()), event("c", "c", "C", date.toString()))
        assertEquals(listOf("a", "b"), CalendarEventRules.forWeekDay(date, events, categories, values).map { it.id })
        assertEquals(listOf("a"), CalendarEventRules.forMonthCell(date, events, categories, values).map { it.id })
    }

    @Test fun monthlyPreviewUsesPriorityAndOverflowAfterFiltering() {
        val cats = listOf(CategoryEntity("a", "f", "A", 0), CategoryEntity("b", "f", "B", 1))
        val values = listOf(CategoryValueEntity("va", "a", "😀", "A", 0), CategoryValueEntity("vb", "b", "📚", "B", 0))
        val date = "2026-12-07"
        val events = (1..8).map { event("$it", if (it <= 6) "vb" else "va", "Event $it", date) }
        val visible = CalendarEventRules.forMonthCell(LocalDate.parse(date), events, cats, values)
        assertEquals(listOf("7", "8", "1", "2", "3", "4", "5", "6"), visible.map { it.id })
        assertEquals(6, CalendarEventRules.visibleEmojiEvents(visible).size)
        assertEquals(2, CalendarEventRules.overflowCount(visible))
        assertEquals(8, CalendarEventRules.visibleEmojiEvents(visible, 9).size)
        assertEquals(0, CalendarEventRules.overflowCount(visible, 9))
        assertEquals(2, CalendarEventRules.overflowCount(visible, 6))
    }

    @Test fun monthEmojiCapacityUsesMeasuredCellHeightAndOverflowFollowsCapacity() {
        assertEquals(6, MonthEmojiCapacity.forAvailableHeightDp(59.9f))
        assertEquals(9, MonthEmojiCapacity.forAvailableHeightDp(60f))
        assertEquals(6, CalendarEventRules.visibleEmojiCount(9, 6))
        assertEquals(9, CalendarEventRules.visibleEmojiCount(9, 9))
        assertEquals(3, CalendarEventRules.overflowCount(9, 6))
        assertEquals(0, CalendarEventRules.overflowCount(9, 9))
        assertEquals(1, CalendarEventRules.overflowCount(10, 9))
    }


    @Test fun monthlyPrioritySortIsSeparateFromDayAndWeekAndHonorsEventOverride() {
        val categories = listOf(CategoryEntity("first", "f", "First", 0, monthlyDisplayPriority = "LOW"), CategoryEntity("second", "f", "Second", 1, monthlyDisplayPriority = "HIGH"))
        val values = listOf(CategoryValueEntity("v1", "first", "🎵", "Music", 0), CategoryValueEntity("v2", "second", "📚", "Read", 0))
        val date = LocalDate.parse("2026-12-07")
        val events = listOf(
            event("normal-timed", "v1", "Normal timed", date.toString(), "08:00").copy(monthlyPriority = "NORMAL"),
            event("high-timed", "v2", "High timed", date.toString(), "08:00").copy(monthlyPriority = "HIGH")
        )
        assertEquals(listOf("high-timed", "normal-timed"),
            CalendarEventRules.forMonthCell(date, events, categories, values).map { it.id })
        assertEquals(listOf("normal-timed", "high-timed"),
            CalendarEventRules.forDay(date, events, categories, values).map { it.id })
    }
    @Test fun taskStateSetContainsTheThreeSupportedStatesOnly() {
        CalendarEventRules.taskStates.forEach(CalendarEventRules::requireValidTaskState)
        CalendarEventRules.requireValidTaskState(null)
        assertThrows(IllegalArgumentException::class.java) { CalendarEventRules.requireValidTaskState("SKIPPED") }
    }

    private fun event(id: String, value: String, title: String, date: String, time: String? = null, end: String = date) =
        EventEntity(id, value, title, date, end, time, null, "", null, "DEMO")
}
