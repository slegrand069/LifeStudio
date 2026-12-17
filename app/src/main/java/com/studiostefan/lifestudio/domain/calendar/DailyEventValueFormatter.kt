package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.CategoryEntity
import com.studiostefan.lifestudio.core.data.CategoryValueEntity
import com.studiostefan.lifestudio.core.data.EventEntity
import java.math.BigDecimal

/** Formats the effective event without changing its stored title or values. */
object DailyEventValueFormatter {
    fun suffix(event: EventEntity, category: CategoryEntity?, values: List<CategoryValueEntity>): String? {
        event.durationMinutes?.let { return "${it / 60}h${(it % 60).toString().padStart(2, '0')}" }
        val number = event.numericValue?.trim()?.replace(',', '.')?.toBigDecimalOrNull()
        if (number != null) {
            val unit = category?.measureUnit?.takeIf { it.isNotBlank() }
                ?: event.numericUnit?.takeIf { it.isNotBlank() }
            val formatted = formatNumber(number, monetary = unit == "€")
            return if (unit == null) formatted else "$formatted $unit"
        }
        if (category == null) return null
        val choices = values.filter { it.categoryId == category.id }
        if (choices.size <= 1) return null
        return choices.firstOrNull { it.id == event.valueId }?.meaning?.takeIf { it.isNotBlank() }
    }

    private fun formatNumber(number: BigDecimal, monetary: Boolean): String {
        val normalized = number.stripTrailingZeros()
        val precise = if (monetary && normalized.scale() < 2) normalized.setScale(2) else normalized
        return precise.toPlainString().replace('.', ',')
    }
}
