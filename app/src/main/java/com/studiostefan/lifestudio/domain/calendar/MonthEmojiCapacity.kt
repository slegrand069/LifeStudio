package com.studiostefan.lifestudio.domain.calendar

/** Keeps the existing emoji size and only adds a third row when the measured cell area fits it. */
object MonthEmojiCapacity {
    const val THREE_ROW_MIN_HEIGHT_DP = 60f

    fun forAvailableHeightDp(heightDp: Float): Int =
        if (heightDp >= THREE_ROW_MIN_HEIGHT_DP) 9 else 6
}
