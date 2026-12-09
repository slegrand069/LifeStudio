package com.studiostefan.lifestudio.domain.calendar

enum class MonthlyDisplayPriority(val weight: Int, val label: String) {
    HIGH(3, "Haute"),
    NORMAL(2, "Normale"),
    LOW(1, "Basse");

    companion object {
        fun parse(value: String?): MonthlyDisplayPriority = entries.firstOrNull { it.name == value } ?: NORMAL
    }
}
