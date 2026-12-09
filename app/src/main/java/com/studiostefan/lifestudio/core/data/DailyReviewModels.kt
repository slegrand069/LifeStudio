package com.studiostefan.lifestudio.core.data

data class DailyReviewAnswerDraft(
    val selectedValueId: String? = null,
    val isSelected: Boolean = false,
    val numericValue: String? = null,
    val durationMinutes: Int? = null,
    val durationHoursText: String = "",
    val durationMinutesText: String = ""
) {
    val isAnswered: Boolean get() = isSelected || !numericValue.isNullOrBlank() || durationMinutes != null
}
