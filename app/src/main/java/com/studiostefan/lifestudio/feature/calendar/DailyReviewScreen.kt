package com.studiostefan.lifestudio.feature.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.domain.calendar.DailyReviewRules
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DailyReviewScreen(vm: CalendarViewModel, onBack: () -> Unit, onSettings: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val date by vm.reviewDate.collectAsStateWithLifecycle()
    val answers by vm.reviewAnswers.collectAsStateWithLifecycle()
    val config by vm.dailyReviewConfig.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val values by vm.values.collectAsStateWithLifecycle()
    val external by vm.reviewExternalEvents.collectAsStateWithLifecycle()
    val loading by vm.reviewLoading.collectAsStateWithLifecycle()
    val saving by vm.reviewSaving.collectAsStateWithLifecycle()
    val error by vm.reviewError.collectAsStateWithLifecycle()
    val saved by vm.reviewSaved.collectAsStateWithLifecycle()
    val discardPrompt = remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val hasChanges = vm.hasReviewDraftChanges()
    val formatter = remember { DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRANCE) }
    val dateLabel = remember(date) { date.format(formatter).replaceFirstChar { it.uppercase(Locale.FRANCE) } }
    fun leave() { keyboard?.hide(); onBack() }
    BackHandler { if (hasChanges) discardPrompt.value = true else leave() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        ReviewToolbar(onBack = { if (hasChanges) discardPrompt.value = true else leave() }, onSettings = onSettings)
        Row(Modifier.fillMaxWidth().height(48.dp).background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(dateLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onBackground)
        }
        if (loading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
                val enabled = config.filter { it.enabled }
                val questionItems = enabled.filter { it.section == "QUESTION" }.mapNotNull { item -> categories.firstOrNull { it.id == item.categoryId } }
                val activityItems = enabled.filter { it.section == "ACTIVITY" }.mapNotNull { item -> categories.firstOrNull { it.id == item.categoryId } }
                questionItems.filter { values.count { value -> value.categoryId == it.id && value.isEnabled } > 1 }.forEach { category ->
                    val categoryEvents = external.filter { eventCategoryId(it, values) == category.id }
                    SemanticQuestion(category, values.filter { it.categoryId == category.id && it.isEnabled }, answers[category.id], categoryEvents, vm::setReviewSemantic)
                    if (category.measureType != null) MeasureInput(category, values.firstOrNull { it.categoryId == category.id }?.emoji.orEmpty(), answers[category.id], categoryEvents, onNumeric = { vm.setReviewNumeric(category.id, it) }, onDuration = { h, m -> vm.setReviewDuration(category.id, h, m) })
                    ReviewDivider()
                }
                if (activityItems.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Activités", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    }
                    activityItems.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { category ->
                                val categoryEvents = external.filter { eventCategoryId(it, values) == category.id }
                                val answer = answers[category.id]
                                val categoryValues = values.filter { it.categoryId == category.id && it.isEnabled }
                                val checked = answer?.isSelected == true || categoryEvents.isNotEmpty()
                                val emoji = answer?.selectedValueId?.let { selected -> categoryValues.firstOrNull { it.id == selected }?.emoji }
                                    ?: categoryValues.singleOrNull()?.emoji.orEmpty().ifBlank { "◉" }
                                ActivityTile(category, emoji, checked, categoryEvents.isNotEmpty(), Modifier.weight(1f)) {
                                    if (categoryEvents.isEmpty() || answer?.isSelected == true) vm.setReviewActivity(category.id, !checked)
                                }
                            }
                            repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    if (external.any { eventCategoryId(it, values) in activityItems.map(CategoryEntity::id) }) {
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarToday, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("  Présent au calendrier", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    activityItems.filter { category ->
                        values.count { it.categoryId == category.id && it.isEnabled } > 1 &&
                            (answers[category.id]?.isSelected == true || external.any { eventCategoryId(it, values) == category.id })
                    }.forEach { category ->
                        val categoryEvents = external.filter { eventCategoryId(it, values) == category.id }
                        SemanticQuestion(category, values.filter { it.categoryId == category.id && it.isEnabled }, answers[category.id], categoryEvents, vm::setReviewSemantic)
                    }
                    activityItems.filter { it.measureType != null }.forEach { category ->
                        val categoryEvents = external.filter { eventCategoryId(it, values) == category.id }
                        val answer = answers[category.id]
                        val checked = answer?.isSelected == true || categoryEvents.isNotEmpty()
                        if (checked) {
                            MeasureInput(category, values.firstOrNull { it.categoryId == category.id }?.emoji.orEmpty(), answer, categoryEvents, onNumeric = { vm.setReviewNumeric(category.id, it) }, onDuration = { h, m -> vm.setReviewDuration(category.id, h, m) })
                        }
                    }
                    ReviewDivider()
                }
                val additional = questionItems.filter { values.count { value -> value.categoryId == it.id && value.isEnabled } <= 1 }
                if (additional.isNotEmpty()) {
                    Text("Autres questions", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 8.dp))
                    additional.forEachIndexed { index, category ->
                        val choices = values.filter { it.categoryId == category.id && it.isEnabled }
                        val categoryEvents = external.filter { eventCategoryId(it, values) == category.id }
                        when {
                            category.measureType != null -> MeasureInput(category, choices.firstOrNull()?.emoji.orEmpty(), answers[category.id], categoryEvents, onNumeric = { vm.setReviewNumeric(category.id, it) }, onDuration = { h, m -> vm.setReviewDuration(category.id, h, m) })
                            choices.isNotEmpty() -> SemanticQuestion(category, choices, answers[category.id], categoryEvents, vm::setReviewSemantic)
                        }
                        if (index != additional.lastIndex) ReviewDivider()
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp)) }
                Spacer(Modifier.height(12.dp))
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Button(onClick = { keyboard?.hide(); vm.saveDailyReview(onSaved) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(48.dp).testTag("dailyReviewSave"), enabled = !loading && !saving && error == null, shape = RoundedCornerShape(8.dp)) {
            Text(if (saving) "Enregistrement…" else if (saved && !hasChanges) "Enregistré" else "Enregistrer")
        }
    }
    if (discardPrompt.value) AlertDialog(onDismissRequest = { discardPrompt.value = false }, title = { Text("Abandonner les modifications ?") }, text = { Text("Les réponses modifiées ne seront pas enregistrées.") }, confirmButton = { TextButton(onClick = { vm.discardDailyReviewDraft(); discardPrompt.value = false; leave() }) { Text("Abandonner") } }, dismissButton = { TextButton(onClick = { discardPrompt.value = false }) { Text("Continuer") } })
}

@Composable private fun ReviewToolbar(onBack: () -> Unit, onSettings: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background == androidx.compose.ui.graphics.Color(0xFF141C26)
    Row(Modifier.fillMaxWidth().background(if (dark) androidx.compose.ui.graphics.Color(0xFF263D55) else androidx.compose.ui.graphics.Color(0xFF395979)).windowInsetsPadding(WindowInsets.statusBars).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, Modifier.size(48.dp)) { Icon(Icons.Default.ArrowBack, "Retour", tint = androidx.compose.ui.graphics.Color.White) }
        Text("Bilan quotidien", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = androidx.compose.ui.graphics.Color.White, maxLines = 1)
        IconButton(onClick = onSettings, Modifier.size(48.dp)) { Icon(Icons.Default.Settings, "Configuration du bilan", tint = androidx.compose.ui.graphics.Color.White) }
    }
}

@Composable private fun SemanticQuestion(category: CategoryEntity, options: List<CategoryValueEntity>, answer: DailyReviewAnswerDraft?, independent: List<EventEntity>, choose: (String, String) -> Unit) {
    val externalValues = independent.map { it.valueId }.distinct()
    val selected = answer?.selectedValueId ?: externalValues.singleOrNull()
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(category.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (independent.isNotEmpty()) Icon(Icons.Default.CalendarToday, "Présent au calendrier", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            val label = options.firstOrNull { it.id == selected }?.meaning
            if (label != null) Text(label, Modifier.padding(start = 8.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                val isSelected = selected == option.id
                OutlinedButton(onClick = {
                    val alreadyOwned = answer?.selectedValueId == option.id
                    if (alreadyOwned || externalValues.singleOrNull() != option.id) choose(category.id, option.id)
                }, modifier = Modifier.size(width = 53.dp, height = 48.dp).testTag("reviewOption-${category.id}-${option.id}"), contentPadding = PaddingValues(0.dp), shape = RoundedCornerShape(8.dp), border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface)) {
                    Text(option.emoji, fontSize = 22.sp)
                }
            }
        }
        if (externalValues.size > 1) Text("Plusieurs réponses indépendantes sont déjà au calendrier : elles sont conservées séparément.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (independent.size > 1) Text(independent.joinToString(" · ") { event -> options.firstOrNull { it.id == event.valueId }?.let { "${it.emoji} ${it.meaning}" } ?: event.title }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun ActivityTile(category: CategoryEntity, emoji: String, selected: Boolean, independent: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.testTag("reviewActivity-${category.id}").height(56.dp).clip(RoundedCornerShape(8.dp)).background(if (selected) colors.secondary else colors.surface).clickable(onClick = onClick).padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(emoji, fontSize = 21.sp, maxLines = 1)
        Text(category.name, fontSize = 10.sp, lineHeight = 12.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, color = colors.onSurface)
        if (independent) Icon(Icons.Default.CalendarToday, "Déjà présent au calendrier", Modifier.size(12.dp), tint = colors.primary)
    }
}

@Composable private fun MeasureInput(category: CategoryEntity, emoji: String, answer: DailyReviewAnswerDraft?, independent: List<EventEntity>, onNumeric: (String) -> Unit, onDuration: (String, String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val independentMeasure = DailyReviewRules.aggregateMeasure(independent, category)
    val editable = independent.isEmpty()
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$emoji  ${category.name}", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (independent.isNotEmpty()) Icon(Icons.Default.CalendarToday, "Mesure provenant du calendrier", Modifier.size(18.dp), tint = colors.primary)
        }
        if (!editable) {
            val text = independentMeasure?.let { if (it.durationMinutes != null) it.value else "${it.value} ${it.unit}" }
                ?: independent.joinToString(" · ") { event ->
                    when {
                        event.durationMinutes != null -> DailyReviewRules.formatDuration(event.durationMinutes)
                        event.numericValue != null -> "${event.numericValue} ${event.numericUnit.orEmpty()}".trim()
                        else -> "Sans mesure"
                    }
                }
            Text(text, Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).background(colors.secondary.copy(alpha = .55f)).padding(12.dp), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        } else if (category.measureType == "DURATION") {
            val hoursText = answer?.durationHoursText.orEmpty()
            val minutesText = answer?.durationMinutesText.orEmpty()
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(hoursText, { h -> onDuration(h.filter(Char::isDigit), minutesText) }, Modifier.weight(1f).testTag("reviewDurationHours-${category.id}"), label = { Text("Heures") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(minutesText, { m -> onDuration(hoursText, m.filter(Char::isDigit)) }, Modifier.weight(1f).testTag("reviewDurationMinutes-${category.id}"), label = { Text("Minutes") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(answer?.numericValue.orEmpty(), onNumeric, Modifier.weight(1f).testTag("reviewNumeric-${category.id}"), label = { Text("Valeur") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                if (!category.measureUnit.isNullOrBlank()) Surface(color = colors.secondary, shape = RoundedCornerShape(8.dp), modifier = Modifier.height(56.dp).widthIn(min = 64.dp)) { Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text(category.measureUnit, color = colors.onSurfaceVariant) } }
            }
        }
    }
}

@Composable private fun ReviewDivider() { HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline) }

private fun eventCategoryId(event: EventEntity, values: List<CategoryValueEntity>) = values.firstOrNull { it.id == event.valueId }?.categoryId
