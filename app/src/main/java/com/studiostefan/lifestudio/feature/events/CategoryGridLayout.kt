package com.studiostefan.lifestudio.feature.events

/** Display-only layout rules for category tiles. Stored category labels remain unchanged. */
object CategoryGridLayout {
    fun columnsForWidthDp(widthDp: Float): Int = if (widthDp >= 432f) 6 else 5

    fun displayLabel(name: String): String = when (name.trim().lowercase()) {
        "calcstudiopro" -> "CalcStudio / Pro"
        "mathslabstudio" -> "MathsLab / Studio"
        "subtitlestudio" -> "Subtitle / Studio"
        else -> name
    }
}
