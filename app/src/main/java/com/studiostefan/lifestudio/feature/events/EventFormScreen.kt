package com.studiostefan.lifestudio.feature.events

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

@Composable
fun EventFormScreen(vm: CalendarViewModel, title: String, onBack: () -> Unit, onCategories: () -> Unit, onSaved: () -> Unit) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val families by vm.families.collectAsStateWithLifecycle()
    val values by vm.values.collectAsStateWithLifecycle()
    val error by vm.saveError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var discardDialog by remember { mutableStateOf(false) }
    var multi by remember(draft.editingId) { mutableStateOf(draft.startDate != draft.endDate) }
    var timeOpen by remember(draft.editingId) { mutableStateOf(draft.startTime != null || draft.endTime != null) }
    var taskOpen by remember(draft.editingId) { mutableStateOf(draft.taskState != null) }
    var numericOpen by remember(draft.editingId) { mutableStateOf(draft.numericValue.isNotBlank() || draft.durationHoursText.isNotBlank() || draft.durationMinutesText.isNotBlank()) }
    var priorityOpen by remember(draft.editingId) { mutableStateOf(draft.monthlyPriority != null) }
    var locationOpen by remember(draft.editingId) { mutableStateOf(draft.locationText.isNotBlank()) }
    var descriptionOpen by remember(draft.editingId) { mutableStateOf(draft.description.isNotBlank()) }
    var recurrenceDialogOpen by remember { mutableStateOf(false) }
    var recurrenceSectionOpen by remember(draft.editingId) { mutableStateOf(draft.recurrenceFrequency != null) }
    var recurrenceScopeDialog by remember { mutableStateOf(false) }
    var overlapConfirmationOpen by remember { mutableStateOf(false) }
    var pendingOverlapScope by remember { mutableStateOf(com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.THIS_OCCURRENCE) }
    var selectedEditScope by remember { mutableStateOf(com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.THIS_OCCURRENCE) }
    var pendingFrequency by remember { mutableStateOf<String?>(draft.recurrenceFrequency ?: "WEEKLY") }
    var pendingInterval by remember { mutableStateOf(draft.recurrenceInterval.toString()) }
    var pendingUntilDate by remember { mutableStateOf(draft.recurrenceUntilDate) }
    var recurrenceError by remember { mutableStateOf<String?>(null) }
    val value = values.firstOrNull { it.id == draft.valueId }
    val category = value?.let { v -> categories.firstOrNull { it.id == v.categoryId } }
    val displayedMeasureType = if (draft.measurementType == "GENERIC") null else category?.measureType ?: draft.measurementType
    val dirty = vm.hasDraftChanges()
    BackHandler { if (dirty) discardDialog = true else onBack() }
    val persistConfirmed: (com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope) -> Unit = { editScope ->
        if (!saving) {
            saving = true
            scope.launch {
                val result = vm.saveDraft(editScope)
                withContext(Dispatchers.Main.immediate) {
                    saving = false
                    result.onSuccess { onSaved() }.onFailure { vm.saveError.value = it.message ?: "Erreur d’enregistrement." }
                }
            }
        }
    }
    val persist: (com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope) -> Unit = { editScope ->
        val isSeriesOperation = draft.occurrenceSeriesId == null || editScope != com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.THIS_OCCURRENCE
        if (isSeriesOperation && draft.recurrenceFrequency != null && recurrenceWouldOverlap(draft)) {
            pendingOverlapScope = editScope
            overlapConfirmationOpen = true
        } else persistConfirmed(editScope)
    }
    fun openRecurrenceDialog() {
        pendingFrequency = draft.recurrenceFrequency ?: "WEEKLY"
        pendingInterval = draft.recurrenceInterval.toString()
        pendingUntilDate = draft.recurrenceUntilDate
        recurrenceError = null
        recurrenceDialogOpen = true
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        EventToolbar(title, onBack = { if (dirty) discardDialog = true else onBack() })
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                Text(value?.emoji ?: "📅", fontSize = 28.sp)
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(category?.name ?: "Nouvel événement", style = MaterialTheme.typography.titleSmall)
                Text(families.firstOrNull { it.id == category?.familyId }?.name ?: "Famille de catégorie", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Informations obligatoires", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onCategories, Modifier.fillMaxWidth().height(62.dp), shape = RoundedCornerShape(8.dp)) {
                Text(category?.name ?: "Catégorie", Modifier.weight(1f)); Text("›", fontSize = 20.sp)
            }
            OutlinedTextField(
                value = draft.title, onValueChange = vm::setTitle, modifier = Modifier.fillMaxWidth(),
                label = { Text("Titre") }, singleLine = true, isError = error?.contains("titre", true) == true
            )
            val startDate = runCatching { LocalDate.parse(draft.startDate) }.getOrDefault(LocalDate.now())
            OutlinedButton(
                onClick = {
                    DatePickerDialog(context, { _, year, month, day ->
                        val chosen = LocalDate.of(year, month + 1, day)
                        vm.updateDraft { it.copy(startDate = chosen.toString(), endDate = if (multi) it.endDate else chosen.toString()) }
                    }, startDate.year, startDate.monthValue - 1, startDate.dayOfMonth).show()
                }, modifier = Modifier.fillMaxWidth().height(58.dp)
            ) {
                Text("Date", Modifier.weight(1f))
                Text(startDate.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.FRANCE)))
            }
            val categoryValues = values.filter { it.categoryId == category?.id }
            if (categoryValues.size > 1) {
                Text("Valeur de l’événement", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    categoryValues.forEach { option ->
                        FilterChip(
                            selected = draft.valueId == option.id,
                            onClick = { vm.selectValue(option.id) },
                            label = { Text(option.emoji + " " + option.meaning, fontSize = 11.sp) },
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }
            }
            Text("Options", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Section("Horaire", timeOpen, { timeOpen = it }, draft.startTime?.let { t ->
                if (draft.endTime == null) "Début " + t else "Début " + t + " · fin " + draft.endTime
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        val t = draft.startTime?.let(LocalTime::parse) ?: LocalTime.NOON
                        TimePickerDialog(context, { _, hour, minute ->
                            vm.updateDraft { it.copy(startTime = "%02d:%02d".format(hour, minute)) }
                        }, t.hour, t.minute, true).show()
                    }) { Text(draft.startTime?.let { "Début · " + it } ?: "Ajouter une heure de début") }
                    if (draft.startTime != null) TextButton(onClick = { vm.updateDraft { it.copy(startTime = null, endTime = null) } }) { Text("Retirer") }
                }
                if (draft.startTime != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        val t = draft.endTime?.let(LocalTime::parse) ?: LocalTime.parse(draft.startTime).plusHours(1)
                        TimePickerDialog(context, { _, hour, minute ->
                            vm.updateDraft { it.copy(endTime = "%02d:%02d".format(hour, minute)) }
                        }, t.hour, t.minute, true).show()
                    }) { Text(draft.endTime?.let { "Fin · " + it } ?: "Ajouter une heure de fin") }
                    if (draft.endTime != null) TextButton(onClick = { vm.updateDraft { it.copy(endTime = null) } }) { Text("Retirer") }
                }
            }
            Section("Plusieurs jours", multi, { enabled ->
                multi = enabled
                if (!enabled) vm.updateDraft { it.copy(endDate = it.startDate) }
            }, if (multi) "Jusqu’au " + draft.endDate else null) {
                val endDate = runCatching { LocalDate.parse(draft.endDate) }.getOrDefault(startDate)
                OutlinedButton(onClick = {
                    DatePickerDialog(context, { _, year, month, day ->
                        vm.updateDraft { it.copy(endDate = LocalDate.of(year, month + 1, day).toString()) }
                    }, endDate.year, endDate.monthValue - 1, endDate.dayOfMonth).show()
                }) { Text("Date de fin · " + draft.endDate) }
            }
            Section("Récurrence", recurrenceSectionOpen, { expanded -> recurrenceSectionOpen = expanded; if (expanded && draft.recurrenceFrequency == null) openRecurrenceDialog() },
                draft.recurrenceFrequency?.let { frequency ->
                    runCatching { com.studiostefan.lifestudio.domain.recurrence.RecurrenceSummary.format(
                        com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition(startDate,
                            com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency.valueOf(frequency), draft.recurrenceInterval,
                            draft.recurrenceUntilDate?.let(LocalDate::parse))) }.getOrNull()
                }) {
                TextButton(onClick = ::openRecurrenceDialog) { Text(if (draft.recurrenceFrequency == null) "Configurer la récurrence" else "Modifier la récurrence") }
                if (draft.occurrenceSeriesId != null) Text("La portée sera choisie lors de l’enregistrement.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (draft.recurrenceFrequency != null) TextButton(onClick = { vm.updateDraft { it.copy(recurrenceFrequency = null, recurrenceInterval = 1, recurrenceUntilDate = null) } }) { Text("Retirer la récurrence") }
            }
            if (recurrenceDialogOpen) AlertDialog(
                onDismissRequest = { recurrenceDialogOpen = false },
                title = { Text("Récurrence") },
                text = {
                    Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Fréquence de répétition", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(null to "Jamais", "DAILY" to "Tous les jours", "WEEKDAYS" to "Du lundi au vendredi", "WEEKLY" to "Toutes les semaines", "MONTHLY" to "Tous les mois", "YEARLY" to "Tous les ans").forEach { (key, label) ->
                            Row(Modifier.fillMaxWidth().clickable { pendingFrequency = key }, verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = pendingFrequency == key, onClick = { pendingFrequency = key }); Text(label)
                            }
                        }
                        if (pendingFrequency != null) {
                            if (pendingFrequency != "WEEKDAYS")
                            OutlinedTextField(pendingInterval, { value -> if (value.all { it in '0'..'9' }) pendingInterval = value },
                                Modifier.fillMaxWidth(), label = { Text("Intervalle") }, supportingText = { Text("Entier strictement positif") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            if (pendingFrequency == "WEEKDAYS") Text("Jours fériés compris", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                            Row(Modifier.fillMaxWidth().clickable { pendingUntilDate = null }, verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = pendingUntilDate == null, onClick = { pendingUntilDate = null }); Text("Sans date de fin")
                            }
                            Row(Modifier.fillMaxWidth().clickable { if (pendingUntilDate == null) pendingUntilDate = draft.startDate }, verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = pendingUntilDate != null, onClick = { if (pendingUntilDate == null) pendingUntilDate = draft.startDate }); Text("Jusqu’à une date précise")
                            }
                            pendingUntilDate?.let { iso ->
                                val selectedDate = runCatching { LocalDate.parse(iso) }.getOrDefault(startDate)
                                OutlinedButton(onClick = {
                                    DatePickerDialog(context, { _, year, month, day -> pendingUntilDate = LocalDate.of(year, month + 1, day).toString() }, selectedDate.year, selectedDate.monthValue - 1, selectedDate.dayOfMonth).show()
                                }, Modifier.fillMaxWidth()) { Text("Fin · $iso") }
                            }
                        }
                        recurrenceError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    val interval = if (pendingFrequency == "WEEKDAYS") 1 else pendingInterval.toIntOrNull()
                    if (pendingFrequency != null && pendingFrequency != "WEEKDAYS" && (interval == null || interval <= 0)) recurrenceError = "Saisis un intervalle entier strictement positif."
                    else if (pendingUntilDate?.let { runCatching { LocalDate.parse(it).isBefore(startDate) }.getOrDefault(true) } == true) recurrenceError = "La fin ne peut pas précéder le début de l’événement."
                    else { vm.updateDraft { it.copy(recurrenceFrequency = pendingFrequency, recurrenceInterval = if (pendingFrequency == null || pendingFrequency == "WEEKDAYS") 1 else interval ?: 1, recurrenceUntilDate = if (pendingFrequency == null) null else pendingUntilDate) }; recurrenceDialogOpen = false }
                }) { Text("Appliquer") } },
                dismissButton = { TextButton(onClick = { recurrenceDialogOpen = false }) { Text("Annuler") } }
            )
            Section("Tâche", taskOpen, { taskOpen = it }, draft.taskState?.let {
                when (it) { "TODO" -> "À faire"; "DONE" -> "Réalisée"; else -> "Annulée" }
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = draft.taskState != null, onCheckedChange = { enabled ->
                        vm.updateDraft { it.copy(taskState = if (enabled) "TODO" else null) }
                    })
                    Text("Transformer en tâche")
                }
                if (draft.taskState != null) Row(Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("TODO" to "À faire", "DONE" to "Réalisée", "CANCELLED" to "Annulée").forEach { (key, label) ->
                        FilterChip(draft.taskState == key, { vm.updateDraft { it.copy(taskState = key) } }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
            }
            val effectivePriority = com.studiostefan.lifestudio.domain.calendar.MonthlyDisplayPriority.parse(draft.monthlyPriority ?: category?.monthlyDisplayPriority)
            val prioritySummary = draft.monthlyPriority?.let { com.studiostefan.lifestudio.domain.calendar.MonthlyDisplayPriority.parse(it).label + " · individuelle" } ?: ("Héritée · " + effectivePriority.label)
            Section("Priorité d’affichage", priorityOpen, { priorityOpen = it }, prioritySummary) {
                Text("Cette priorité concerne uniquement la vue mensuelle.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(null to ("Héritée de la catégorie · " + effectivePriority.label), "HIGH" to "Haute", "NORMAL" to "Normale", "LOW" to "Basse").forEach { (key, label) ->
                    Row(Modifier.fillMaxWidth().clickable { vm.updateDraft { it.copy(monthlyPriority = key) } }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = draft.monthlyPriority == key, onClick = { vm.updateDraft { it.copy(monthlyPriority = key) } }); Text(label)
                    }
                }
            }
            val measurementSummary = when (displayedMeasureType) {
                "DURATION" -> when {
                    draft.durationHoursText.isBlank() && draft.durationMinutesText.isBlank() -> null
                    else -> runCatching {
                        com.studiostefan.lifestudio.domain.events.DurationFormat.parseFields(draft.durationHoursText, draft.durationMinutesText)
                            ?.let(com.studiostefan.lifestudio.domain.events.DurationFormat::format)
                    }.getOrElse { "${draft.durationHoursText.ifBlank { "0" }}:${draft.durationMinutesText.ifBlank { "0" }}" }
                }
                else -> draft.numericValue.takeIf { it.isNotBlank() }?.let { amount ->
                    listOf(amount, category?.measureUnit?.takeIf { it.isNotBlank() } ?: draft.numericUnit).filter { it.isNotBlank() }.joinToString(" ")
                }
            }
            Section("Mesure", numericOpen, { numericOpen = it }, measurementSummary) {
                when (displayedMeasureType) {
                    "DURATION" -> Column {
                        val invalidMinutes=draft.durationMinutesText.toLongOrNull()?.let { it !in 0L..59L } == true
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.durationHoursText,
                                onValueChange = { value -> if (value.all { it in '0'..'9' }) vm.updateDraft { it.copy(durationHoursText = value) } },
                                modifier = Modifier.weight(1f).testTag("duration-hours"), label = { Text("Heures") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true
                            )
                            Text("h")
                            OutlinedTextField(
                                value = draft.durationMinutesText,
                                onValueChange = { value -> if (value.all { it in '0'..'9' }) vm.updateDraft { it.copy(durationMinutesText = value) } },
                                modifier = Modifier.weight(1f).testTag("duration-minutes"), label = { Text("Minutes") },
                                isError = invalidMinutes,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true
                            )
                            Text("min")
                        }
                        Text("Heures sans limite · minutes de 0 à 59 · facultatif", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if(invalidMinutes)Text("Les minutes doivent être comprises entre 0 et 59.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
                    }
                    "INTEGER", "DECIMAL" -> {
                        OutlinedTextField(
                            value = draft.numericValue,
                            onValueChange = { value -> vm.updateDraft { it.copy(numericValue = value, numericUnit = "") } },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(if (displayedMeasureType == "INTEGER") "Nombre entier" else "Valeur décimale") },
                            keyboardOptions = KeyboardOptions(keyboardType = if (displayedMeasureType == "INTEGER") KeyboardType.Number else KeyboardType.Decimal),
                            singleLine = true
                        )
                        category?.measureUnit?.takeIf { it.isNotBlank() }?.let { Text("Unité · $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(draft.numericValue, { value -> vm.updateDraft { current -> current.copy(numericValue = value) } }, Modifier.weight(1f),
                            label = { Text("Valeur") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        OutlinedTextField(draft.numericUnit, { value -> vm.updateDraft { current -> current.copy(numericUnit = value) } }, Modifier.weight(1f),
                            label = { Text("Unité") }, singleLine = true)
                    }
                }
            }
            Section("Localisation", locationOpen, { locationOpen = it }, draft.locationText.takeIf { it.isNotBlank() }) {
                OutlinedTextField(draft.locationText, { text -> vm.updateDraft { it.copy(locationText = text) } }, Modifier.fillMaxWidth(),
                    label = { Text("Nom du lieu ou adresse") }, placeholder = { Text("Saisir un lieu") }, singleLine = true)
            }
            Section("Description", descriptionOpen, { descriptionOpen = it }, draft.description.takeIf { it.isNotBlank() }) {
                OutlinedTextField(draft.description, { value -> vm.updateDraft { current -> current.copy(description = value) } },
                    Modifier.fillMaxWidth().heightIn(min = 100.dp), label = { Text("Description") }, minLines = 3)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(8.dp))
        }
        HorizontalDivider()
        Button(
            onClick = { if (draft.occurrenceSeriesId != null) recurrenceScopeDialog = true else persist(com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.THIS_OCCURRENCE) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).navigationBarsPadding().height(48.dp),
            enabled = !saving, shape = RoundedCornerShape(8.dp)
        ) { Text(if (saving) "Enregistrement…" else "Enregistrer") }
    }
    if (recurrenceScopeDialog) AlertDialog(
        onDismissRequest = { recurrenceScopeDialog = false },
        title = { Text("Modifier un événement récurrent") },
        text = { Column {
            Text("À quels événements appliquer ces modifications ?")
            listOf(com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.THIS_OCCURRENCE to "Cette occurrence uniquement", com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.THIS_AND_FOLLOWING to "Cette occurrence et les suivantes", com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.ENTIRE_SERIES to "Toute la série").forEach { (option, label) ->
                Row(Modifier.fillMaxWidth().clickable { selectedEditScope = option }, verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = selectedEditScope == option, onClick = { selectedEditScope = option }); Text(label) }
            }
            if (selectedEditScope == com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.ENTIRE_SERIES) Text("Cette action peut également modifier les occurrences passées.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        } },
        confirmButton = { TextButton(onClick = { recurrenceScopeDialog = false; persist(selectedEditScope) }) { Text("Continuer") } },
        dismissButton = { TextButton(onClick = { recurrenceScopeDialog = false }) { Text("Annuler") } }
    )
    if (overlapConfirmationOpen) AlertDialog(
        onDismissRequest = { overlapConfirmationOpen = false },
        title = { Text("Occurrences chevauchantes") },
        text = { Text("La durée de cet événement combinée à cet intervalle fait se chevaucher des occurrences. Elles resteront distinctes dans le calendrier et ne seront pas fusionnées.") },
        confirmButton = { TextButton(onClick = { overlapConfirmationOpen = false; persistConfirmed(pendingOverlapScope) }) { Text("Continuer") } },
        dismissButton = { TextButton(onClick = { overlapConfirmationOpen = false }) { Text("Revenir au formulaire") } }
    )
    if (discardDialog) AlertDialog(
        onDismissRequest = { discardDialog = false }, title = { Text("Abandonner les modifications ?") },
        text = { Text("Le brouillon de cet événement sera perdu.") },
        confirmButton = { TextButton(onClick = onBack) { Text("Abandonner") } },
        dismissButton = { TextButton(onClick = { discardDialog = false }) { Text("Continuer") } }
    )
}

private fun recurrenceWouldOverlap(draft: com.studiostefan.lifestudio.feature.calendar.EventDraft): Boolean = runCatching {
    val frequency = draft.recurrenceFrequency ?: return false
    val start = LocalDate.parse(draft.startDate)
    val end = LocalDate.parse(draft.endDate)
    val durationDays = java.time.temporal.ChronoUnit.DAYS.between(start, end).coerceAtLeast(0L)
    com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition(
        start,
        com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency.valueOf(frequency),
        draft.recurrenceInterval,
        draft.recurrenceUntilDate?.let(LocalDate::parse)
    ).hasOverlappingOccurrences(durationDays)
}.getOrDefault(false)

@Composable
private fun Section(label: String, expanded: Boolean, onExpanded: (Boolean) -> Unit, summary: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().clickable { onExpanded(!expanded) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label)
                if (!expanded && summary != null) Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
        }
        if (expanded) Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp), content = content)
    }
}
