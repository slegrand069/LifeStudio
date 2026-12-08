package com.studiostefan.lifestudio.domain.events

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime

data class EventInput(
    val valueId: String?,
    val title: String,
    val startDate: String,
    val endDate: String,
    val startTime: String?,
    val endTime: String?,
    val taskState: String?,
    val numericValue: String,
    val numericUnit: String,
    val measurementType: String? = null,
    val defaultUnit: String? = null,
    val durationHoursText: String = "",
    val durationMinutesText: String = ""
)

data class ValidatedEventInput(
    val valueId: String,
    val title: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val startTime: LocalTime?,
    val endTime: LocalTime?,
    val taskState: String?,
    val numericValue: String?,
    val numericUnit: String?,
    val measurementType: String?,
    val durationMinutes: Int?
)

object DurationFormat {
    fun parseFields(hoursText: String, minutesText: String): Int? {
        val hours = hoursText.trim()
        val minutes = minutesText.trim()
        if (hours.isEmpty() && minutes.isEmpty()) return null
        require(hours.isEmpty() || hours.all(Char::isDigit)) {
            "Saisissez un nombre entier d’heures positif ou nul."
        }
        require(minutes.isEmpty() || minutes.all(Char::isDigit)) {
            "Saisissez un nombre entier de minutes compris entre 0 et 59."
        }
        val hourCount = hours.ifEmpty { "0" }.toLongOrNull()
            ?: throw IllegalArgumentException("Cette durée est trop élevée.")
        val minuteCount = minutes.ifEmpty { "0" }.toLongOrNull()
            ?: throw IllegalArgumentException("Cette durée est trop élevée.")
        require(minuteCount in 0..59) { "Les minutes doivent être comprises entre 0 et 59." }
        require(hourCount <= (Int.MAX_VALUE.toLong() - minuteCount) / 60L) { "Cette durée est trop élevée." }
        val total = hourCount * 60L + minuteCount
        return total.toInt()
    }

    fun fields(minutes: Int): Pair<String, String> {
        require(minutes >= 0) { "Une durée ne peut pas être négative." }
        return (minutes / 60).toString() to (minutes % 60).toString()
    }

    fun parse(text: String): Int? {
        val input = text.trim()
        if (input.isEmpty()) return null
        val match = Regex("^([0-9]+):([0-5][0-9])$").matchEntire(input)
            ?: throw IllegalArgumentException("Saisissez une durée au format H:MM, avec des minutes entre 00 et 59.")
        val total = match.groupValues[1].toLongOrNull()?.times(60L)
            ?.plus(match.groupValues[2].toLong())
            ?: throw IllegalArgumentException("Cette durée est trop élevée.")
        require(total <= Int.MAX_VALUE) { "Cette durée est trop élevée." }
        return total.toInt()
    }

    fun format(minutes: Int): String {
        require(minutes >= 0) { "Une durée ne peut pas être négative." }
        return "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
    }
}

object EventInputValidator {
    private val taskStates = setOf("TODO", "DONE", "CANCELLED")
    private val measureTypes = setOf("INTEGER", "DECIMAL", "DURATION")

    fun validate(input: EventInput, allowedValueIds: Set<String>): ValidatedEventInput {
        val valueId = requireNotNull(input.valueId?.takeIf(String::isNotBlank)) { "Choisissez une catégorie." }
        require(valueId in allowedValueIds) { "La valeur choisie est invalide." }
        val title = input.title.trim()
        require(title.isNotEmpty()) { "Le titre est obligatoire." }

        val start = runCatching { LocalDate.parse(input.startDate) }.getOrNull()
        val end = runCatching { LocalDate.parse(input.endDate) }.getOrNull()
        requireNotNull(start) { "La date est obligatoire ou invalide." }
        requireNotNull(end) { "La date de fin est invalide." }
        require(!end.isBefore(start)) { "La date de fin doit suivre la date de début." }

        val startTime = input.startTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        val endTime = input.endTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        require(input.startTime == null || startTime != null) { "L’heure de début est invalide." }
        require(input.endTime == null || endTime != null) { "L’heure de fin est invalide." }
        require(endTime == null || startTime != null) { "L’heure de fin nécessite une heure de début." }
        if (start == end && startTime != null && endTime != null) {
            require(endTime.isAfter(startTime)) { "L’heure de fin doit suivre l’heure de début." }
        }
        require(input.taskState == null || input.taskState in taskStates) { "État de tâche invalide." }

        val genericOverride = input.measurementType.equals("GENERIC", ignoreCase = true)
        val type = input.measurementType?.uppercase()?.takeUnless { genericOverride }
        require(genericOverride || type == null || type in measureTypes) { "Type de mesure invalide." }
        if (type == "DURATION") {
            require(input.numericValue.isBlank() && input.numericUnit.isBlank()) { "Une durée ne peut pas être combinée à une valeur numérique générique." }
            val minutes = DurationFormat.parseFields(input.durationHoursText, input.durationMinutesText)
            return ValidatedEventInput(valueId, title, start, end, startTime, endTime, input.taskState,
                null, null, minutes?.let { "DURATION" }, minutes)
        }
        require(input.durationHoursText.isBlank() && input.durationMinutesText.isBlank()) { "Cette catégorie n’accepte pas une durée." }
        val raw = input.numericValue.trim()
        val decimal = if (raw.isEmpty()) null else runCatching { BigDecimal(raw.replace(',', '.')) }.getOrNull()
        require(raw.isEmpty() || decimal != null) { "Saisissez une valeur numérique valide." }
        if (type == "INTEGER" && decimal != null) {
            require(decimal.stripTrailingZeros().scale() <= 0) { "Saisissez un nombre entier." }
        }
        val typedUnit = input.numericUnit.trim()
        val presetUnit = input.defaultUnit?.trim()?.takeIf(String::isNotEmpty)
        require(presetUnit == null || typedUnit.isEmpty() || typedUnit == presetUnit) { "L’unité ne correspond pas à la catégorie." }
        val unit = when {
            decimal == null -> null
            type != null -> presetUnit ?: typedUnit.takeIf(String::isNotEmpty)
            else -> typedUnit
        }
        if (type == null) {
            require(decimal == null || !unit.isNullOrEmpty()) { "Précisez l’unité de la valeur." }
            require(decimal != null || typedUnit.isEmpty()) { "Une unité nécessite une valeur." }
        }
        return ValidatedEventInput(valueId, title, start, end, startTime, endTime, input.taskState,
            decimal?.stripTrailingZeros()?.toPlainString(), unit, if (decimal == null) null else type, null)
    }
}
