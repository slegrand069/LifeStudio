package com.studiostefan.lifestudio.core.data

import com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Bit mask allowing nullable values (such as a cleared end time) to override the series template. */
object OccurrenceOverride {
    const val VALUE_ID = 1 shl 0
    const val TITLE = 1 shl 1
    const val START_DATE = 1 shl 2
    const val END_DATE = 1 shl 3
    const val START_TIME = 1 shl 4
    const val END_TIME = 1 shl 5
    const val DESCRIPTION = 1 shl 6
    const val TASK_STATE = 1 shl 7
    const val NUMERIC_VALUE = 1 shl 8
    const val NUMERIC_UNIT = 1 shl 9
    const val MEASUREMENT_TYPE = 1 shl 10
    const val DURATION_MINUTES = 1 shl 11
    const val MONTHLY_PRIORITY = 1 shl 12
    const val LOCATION = 1 shl 13
}

object RecurringEventProjector {
    fun project(
        events: List<EventEntity>,
        rules: List<RecurrenceRuleEntity>,
        exceptions: List<OccurrenceExceptionEntity>,
        windowStart: LocalDate,
        windowEnd: LocalDate,
    ): List<EventEntity> {
        require(!windowEnd.isBefore(windowStart))
        val ruleBySeries = rules.associateBy { it.seriesEventId }
        val eventById = events.associateBy { it.id }
        val exceptionByKey = exceptions.associateBy { it.seriesEventId to it.occurrenceOrdinal }
        val result = mutableListOf<EventEntity>()
        events.filter { it.id !in ruleBySeries }.forEach { event ->
            if (overlaps(event.startDate, event.endDate, windowStart, windowEnd)) result += event
        }
        val emitted = mutableSetOf<Pair<String, Long>>()
        rules.forEach { storedRule ->
            val template = eventById[storedRule.seriesEventId] ?: return@forEach
            val definition = runCatching {
                RecurrenceDefinition(
                    anchorDate = LocalDate.parse(storedRule.anchorDate),
                    frequency = RecurrenceFrequency.valueOf(storedRule.frequency),
                    interval = storedRule.interval,
                    untilDate = storedRule.untilDate?.let(LocalDate::parse),
                    firstOrdinal = storedRule.firstOrdinal,
                )
            }.getOrElse { return@forEach }
            val templateStart = LocalDate.parse(template.startDate)
            val templateEnd = LocalDate.parse(template.endDate)
            val duration = ChronoUnit.DAYS.between(templateStart, templateEnd).coerceAtLeast(0L)
            val ordinals = runCatching { definition.overlappingOrdinals(windowStart, windowEnd, duration) }.getOrDefault(LongRange.EMPTY)
            ordinals.forEach { ordinal ->
                val key = storedRule.seriesEventId to ordinal
                val exception = exceptionByKey[key]
                if (exception?.kind != CANCELLED) {
                    occurrence(template, storedRule, definition, ordinal, duration, exception)?.let { occurrence ->
                        if (overlaps(occurrence.startDate, occurrence.endDate, windowStart, windowEnd)) result += occurrence
                    }
                }
                emitted += key
            }
        }
        // A moved occurrence may originate outside this window. Inspect sparse overrides directly.
        exceptions.filter { it.kind != CANCELLED && it.startDate != null }.forEach { exception ->
            val key = exception.seriesEventId to exception.occurrenceOrdinal
            if (key in emitted) return@forEach
            val storedRule = ruleBySeries[exception.seriesEventId] ?: return@forEach
            val template = eventById[exception.seriesEventId] ?: return@forEach
            val definition = runCatching {
                RecurrenceDefinition(LocalDate.parse(storedRule.anchorDate), RecurrenceFrequency.valueOf(storedRule.frequency), storedRule.interval,
                    storedRule.untilDate?.let(LocalDate::parse), storedRule.firstOrdinal)
            }.getOrNull() ?: return@forEach
            val duration = ChronoUnit.DAYS.between(LocalDate.parse(template.startDate), LocalDate.parse(template.endDate)).coerceAtLeast(0L)
            val occurrence = runCatching { occurrence(template, storedRule, definition, exception.occurrenceOrdinal, duration, exception) }.getOrNull() ?: return@forEach
            if (overlaps(occurrence.startDate, occurrence.endDate, windowStart, windowEnd)) result += occurrence
        }
        return result
    }

    fun baseOccurrence(template: EventEntity, rule: RecurrenceRuleEntity, ordinal: Long): EventEntity {
        val definition = RecurrenceDefinition(LocalDate.parse(rule.anchorDate), RecurrenceFrequency.valueOf(rule.frequency), rule.interval,
            rule.untilDate?.let(LocalDate::parse), rule.firstOrdinal)
        val duration = ChronoUnit.DAYS.between(LocalDate.parse(template.startDate), LocalDate.parse(template.endDate)).coerceAtLeast(0L)
        return occurrence(template, rule, definition, ordinal, duration, null)!!
    }

    private fun occurrence(template: EventEntity, rule: RecurrenceRuleEntity, definition: RecurrenceDefinition, ordinal: Long,
        duration: Long, exception: OccurrenceExceptionEntity?): EventEntity? {
        val start = definition.dateAt(ordinal)
        val end = start.plusDays(duration)
        var event = template.copy(
            id = logicalId(rule.seriesEventId, ordinal), startDate = start.toString(), endDate = end.toString(),
            taskState = template.taskState?.let { "TODO" },
        )
        exception?.let { e ->
            val mask = e.overrideMask
            val shiftedStart = if (mask and OccurrenceOverride.START_DATE != 0) e.startDate ?: return null else event.startDate
            val shiftedEnd = if (mask and OccurrenceOverride.END_DATE != 0) e.endDate ?: return null else if (mask and OccurrenceOverride.START_DATE != 0) LocalDate.parse(shiftedStart).plusDays(duration).toString() else event.endDate
            event = event.copy(
                valueId = if (mask and OccurrenceOverride.VALUE_ID != 0) e.valueId ?: return null else event.valueId,
                title = if (mask and OccurrenceOverride.TITLE != 0) e.title ?: "" else event.title,
                startDate = shiftedStart, endDate = shiftedEnd,
                startTime = if (mask and OccurrenceOverride.START_TIME != 0) e.startTime else event.startTime,
                endTime = if (mask and OccurrenceOverride.END_TIME != 0) e.endTime else event.endTime,
                description = if (mask and OccurrenceOverride.DESCRIPTION != 0) e.description.orEmpty() else event.description,
                taskState = if (mask and OccurrenceOverride.TASK_STATE != 0) e.taskState else event.taskState,
                numericValue = if (mask and OccurrenceOverride.NUMERIC_VALUE != 0) e.numericValue else event.numericValue,
                numericUnit = if (mask and OccurrenceOverride.NUMERIC_UNIT != 0) e.numericUnit else event.numericUnit,
                measurementType = if (mask and OccurrenceOverride.MEASUREMENT_TYPE != 0) e.measurementType else event.measurementType,
                durationMinutes = if (mask and OccurrenceOverride.DURATION_MINUTES != 0) e.durationMinutes else event.durationMinutes,
                monthlyPriority = if (mask and OccurrenceOverride.MONTHLY_PRIORITY != 0) e.monthlyPriority else event.monthlyPriority,
                locationText = if (mask and OccurrenceOverride.LOCATION != 0) e.locationText.orEmpty() else event.locationText,
            )

        }
        event.recurrence = RecurrenceRef(rule.seriesEventId, ordinal, exception != null, rule.frequency, rule.interval, rule.untilDate, rule.anchorDate, rule.firstOrdinal,
            ordinal == rule.firstOrdinal)
        return event
    }

    private fun overlaps(start: String, end: String, windowStart: LocalDate, windowEnd: LocalDate): Boolean =
        !LocalDate.parse(start).isAfter(windowEnd) && !LocalDate.parse(end).isBefore(windowStart)

    fun logicalId(seriesId: String, ordinal: Long): String = "$seriesId@$ordinal"

    private const val CANCELLED = "CANCELLED"
}
