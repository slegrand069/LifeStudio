package com.studiostefan.lifestudio.domain.calendar
import java.time.*
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
object CalendarMath {
 fun weekStart(date:LocalDate)=date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
 fun weekDays(date:LocalDate)= (0L..6L).map(weekStart(date)::plusDays)
 fun monthStart(date:LocalDate)=date.withDayOfMonth(1)
 fun monthCells(date:LocalDate):List<LocalDate>{val start=weekStart(monthStart(date));val end=date.with(TemporalAdjusters.lastDayOfMonth());val rows=((java.time.temporal.ChronoUnit.DAYS.between(start,end)+1+6)/7).toInt();return (0 until rows*7).map{start.plusDays(it.toLong())}}
 fun previous(date:LocalDate,tab:String)=when(tab){"DAY"->date.minusDays(1);"WEEK"->date.minusWeeks(1);else->date.minusMonths(1)}
 fun next(date:LocalDate,tab:String)=when(tab){"DAY"->date.plusDays(1);"WEEK"->date.plusWeeks(1);else->date.plusMonths(1)}
 fun visibleEmojiCount(size:Int,capacity:Int=6)=minOf(size,capacity.coerceIn(0,9))
 fun overflowCount(size:Int,capacity:Int=6)=maxOf(0,size-capacity.coerceIn(0,9))
}
