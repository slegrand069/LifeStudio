package com.studiostefan.lifestudio.domain.recurrence

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Frequencies supported by the manual recurrence engine. */
enum class RecurrenceFrequency { DAILY, WEEKDAYS, WEEKLY, MONTHLY, YEARLY }
enum class RecurrenceEditScope { THIS_OCCURRENCE, THIS_AND_FOLLOWING, ENTIRE_SERIES }
enum class RecurrenceDeleteScope { THIS_OCCURRENCE, THIS_AND_FOLLOWING, ENTIRE_SERIES }

data class RecurrenceDefinition(
    val anchorDate: LocalDate,
    val frequency: RecurrenceFrequency,
    val interval: Int = 1,
    val untilDate: LocalDate? = null,
    val firstOrdinal: Long = 0L,
) {
    init {
        require(interval > 0) { "L’intervalle de récurrence doit être strictement positif." }
        require(frequency != RecurrenceFrequency.WEEKDAYS || interval == 1) { "La fréquence du lundi au vendredi n’accepte pas d’intervalle personnalisé." }
        require(firstOrdinal >= 0) { "Le rang initial ne peut pas être négatif." }
    }

    /** Calculate from the original anchor every time, so month-end dates never drift. */
    fun dateAt(ordinal: Long): LocalDate {
        require(ordinal >= firstOrdinal) { "Le rang précède le début de cette série." }
        val amount = Math.multiplyExact(ordinal, interval.toLong())
        val date = when (frequency) {
            RecurrenceFrequency.DAILY -> anchorDate.plusDays(amount)
            RecurrenceFrequency.WEEKDAYS -> weekdayDateAt(ordinal)
            RecurrenceFrequency.WEEKLY -> anchorDate.plusWeeks(amount)
            RecurrenceFrequency.MONTHLY -> {
                val month = anchorDate.withDayOfMonth(1).plusMonths(amount)
                month.withDayOfMonth(minOf(anchorDate.dayOfMonth, month.lengthOfMonth()))
            }
            RecurrenceFrequency.YEARLY -> {
                val year = anchorDate.plusYears(amount).withMonth(anchorDate.monthValue).withDayOfMonth(1)
                year.withDayOfMonth(minOf(anchorDate.dayOfMonth, year.lengthOfMonth()))
            }
        }
        return date
    }

    fun includesStartDate(date: LocalDate): Boolean = untilDate == null || !date.isAfter(untilDate)

    /** First ordinal whose start is on/after [date], found arithmetically rather than from ordinal zero. */
    fun firstOrdinalOnOrAfter(date: LocalDate): Long {
        var ordinal = estimateOrdinal(date).coerceAtLeast(firstOrdinal)
        while (dateAt(ordinal).isBefore(date)) ordinal = Math.addExact(ordinal, 1L)
        while (ordinal > firstOrdinal && !dateAt(ordinal - 1L).isBefore(date)) ordinal--
        return ordinal
    }

    /** Occurrences with a start no later than [windowEnd] and an inclusive end overlapping [windowStart]. */
    fun overlappingOrdinals(windowStart: LocalDate, windowEnd: LocalDate, durationDays: Long): LongRange {
        require(!windowEnd.isBefore(windowStart))
        require(durationDays >= 0)
        val earliestStart = windowStart.minusDays(durationDays)
        val first = firstOrdinalOnOrAfter(earliestStart)
        var last = latestOrdinalOnOrBefore(windowEnd)
        if (untilDate != null) last = minOf(last, latestOrdinalOnOrBefore(untilDate))
        return if (last < first || !includesStartDate(dateAt(first))) LongRange.EMPTY else first..last
    }

    /** True when at least one pair of consecutive occurrences overlaps on the calendar. */
    fun hasOverlappingOccurrences(durationDays: Long): Boolean {
        require(durationDays >= 0)
        if (durationDays == 0L) return false
        val cycleLength = when (frequency) {
            RecurrenceFrequency.DAILY, RecurrenceFrequency.WEEKLY -> 1L
            RecurrenceFrequency.WEEKDAYS -> 5L
            RecurrenceFrequency.MONTHLY -> 4800L / gcd(4800L, interval.toLong())
            RecurrenceFrequency.YEARLY -> 400L / gcd(400L, interval.toLong())
        }
        val last = untilDate?.let { latestOrdinalOnOrBefore(it) } ?: Long.MAX_VALUE
        val availablePairs = if (last == Long.MAX_VALUE) cycleLength else (last - firstOrdinal).coerceAtLeast(0L)
        val pairsToCheck = minOf(cycleLength, availablePairs)
        var offset = 0L
        while (offset < pairsToCheck) {
            val current = dateAt(Math.addExact(firstOrdinal, offset))
            val next = dateAt(Math.addExact(firstOrdinal, offset + 1L))
            if (ChronoUnit.DAYS.between(current, next) <= durationDays) return true
            offset++
        }
        return false
    }

    private fun gcd(a: Long, b: Long): Long {
        var left = a
        var right = b
        while (right != 0L) {
            val remainder = left % right
            left = right
            right = remainder
        }
        return left
    }

    private fun latestOrdinalOnOrBefore(date: LocalDate): Long {
        var ordinal = estimateOrdinal(date).coerceAtLeast(firstOrdinal)
        while (ordinal > firstOrdinal && dateAt(ordinal).isAfter(date)) ordinal--
        while (!dateAt(ordinal).isAfter(date)) {
            val next = runCatching { Math.addExact(ordinal, 1L) }.getOrNull() ?: break
            val nextDate = runCatching { dateAt(next) }.getOrNull() ?: break
            if (nextDate.isAfter(date)) break
            ordinal = next
        }
        return ordinal.takeIf { !dateAt(it).isAfter(date) } ?: (firstOrdinal - 1L)
    }

    private fun estimateOrdinal(date: LocalDate): Long {
        val steps = when (frequency) {
            RecurrenceFrequency.DAILY -> ChronoUnit.DAYS.between(anchorDate, date)
            RecurrenceFrequency.WEEKDAYS -> return estimateWeekdayOrdinal(date)
            RecurrenceFrequency.WEEKLY -> ChronoUnit.DAYS.between(anchorDate, date) / 7L
            RecurrenceFrequency.MONTHLY -> ChronoUnit.MONTHS.between(anchorDate.withDayOfMonth(1), date.withDayOfMonth(1))
            RecurrenceFrequency.YEARLY -> ChronoUnit.YEARS.between(anchorDate, date)
        }
        return (steps / interval.toLong()).coerceAtLeast(0L)
    }

    private fun weekdayDateAt(ordinal: Long): LocalDate {
        val first = firstWeekdayDate()
        val monday = first.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val position = Math.addExact((first.dayOfWeek.value - 1).toLong(), ordinal)
        return monday.plusWeeks(position / 5L).plusDays(position % 5L)
    }

    private fun firstWeekdayDate(): LocalDate = when (anchorDate.dayOfWeek) {
        java.time.DayOfWeek.SATURDAY -> anchorDate.plusDays(2)
        java.time.DayOfWeek.SUNDAY -> anchorDate.plusDays(1)
        else -> anchorDate
    }

    private fun estimateWeekdayOrdinal(date: LocalDate): Long {
        val first = firstWeekdayDate()
        if (date.isBefore(first)) return firstOrdinal
        val target = when (date.dayOfWeek) {
            java.time.DayOfWeek.SATURDAY, java.time.DayOfWeek.SUNDAY -> date.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.FRIDAY))
            else -> date
        }
        val firstMonday = first.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val targetMonday = target.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val weeks = ChronoUnit.WEEKS.between(firstMonday, targetMonday)
        return (weeks * 5L + target.dayOfWeek.value - 1L - (first.dayOfWeek.value - 1L)).coerceAtLeast(0L)
    }
}

object RecurrenceSummary {
    fun format(rule: RecurrenceDefinition): String {
        val cadence = when (rule.frequency) {
            RecurrenceFrequency.DAILY -> if (rule.interval == 1) "Tous les jours" else "Tous les ${rule.interval} jours"
            RecurrenceFrequency.WEEKDAYS -> "Du lundi au vendredi"
            RecurrenceFrequency.WEEKLY -> if (rule.interval == 1) "Toutes les semaines" else "Toutes les ${rule.interval} semaines"
            RecurrenceFrequency.MONTHLY -> if (rule.interval == 1) "Tous les mois" else "Tous les ${rule.interval} mois"
            RecurrenceFrequency.YEARLY -> if (rule.interval == 1) "Tous les ans" else "Tous les ${rule.interval} ans"
        }
        return rule.untilDate?.let { "$cadence · jusqu’au ${it.dayOfMonth} ${it.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.FRANCE)} ${it.year}" } ?: "$cadence · sans date de fin"
    }
}
