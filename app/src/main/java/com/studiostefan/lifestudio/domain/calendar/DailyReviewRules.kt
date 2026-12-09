package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.CategoryEntity
import com.studiostefan.lifestudio.core.data.EventEntity
import java.math.BigDecimal

data class DailyReviewMeasure(val value: String, val unit: String, val durationMinutes: Int? = null)

object DailyReviewRules {
    fun isIndependentCompletedEvent(event: EventEntity): Boolean =
        event.reviewDate == null && event.source != "REVIEW" && event.taskState !in setOf("TODO", "CANCELLED")

    fun aggregateMeasure(events: List<EventEntity>, category: CategoryEntity): DailyReviewMeasure? {
        val measurable = events.filter(::isIndependentCompletedEvent)
        if (measurable.isEmpty()) return null
        return when (category.measureType) {
            "DURATION" -> {
                if (measurable.any { it.durationMinutes == null || it.measurementType != "DURATION" }) return null
                val minutes = measurable.sumOf { it.durationMinutes!! }
                DailyReviewMeasure(formatDuration(minutes), "min", minutes)
            }
            "INTEGER", "DECIMAL" -> {
                val unit = category.measureUnit ?: return null
                if (unit.lowercase() !in setOf("km", "m", "mi")) return null
                if (measurable.any { it.numericValue?.toBigDecimalOrNull() == null || it.numericUnit != unit }) return null
                val total = measurable.fold(BigDecimal.ZERO) { sum, event -> sum + event.numericValue!!.toBigDecimal() }
                DailyReviewMeasure(total.stripTrailingZeros().toPlainString(), unit)
            }
            else -> null
        }
    }

    fun formatDuration(minutes: Int): String = "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
}
