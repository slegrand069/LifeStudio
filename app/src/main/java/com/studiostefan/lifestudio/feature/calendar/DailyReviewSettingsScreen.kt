package com.studiostefan.lifestudio.feature.calendar

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.domain.catalog.frenchLabelComparator
import kotlinx.coroutines.launch

private enum class ReviewSettingsTab { QUESTIONS, ACTIVITIES, REMINDER }

@Composable
fun DailyReviewSettingsScreen(vm: CalendarViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val config by vm.dailyReviewConfig.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val values by vm.values.collectAsStateWithLifecycle()
    val families by vm.families.collectAsStateWithLifecycle()
    val reminder by vm.dailyReminder.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(ReviewSettingsTab.QUESTIONS) }
    var addingSection by remember { mutableStateOf<String?>(null) }
    var permissionError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.setDailyReminder(reminder.copy(enabled = true)) else permissionError = true
    }
    val exactAlarmLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val alarmManager = context.getSystemService(android.content.Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) permissionError = true
        else if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.setDailyReminder(reminder.copy(enabled = true))
    }
    fun requestReminderEnable() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(android.content.Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                exactAlarmLauncher.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                return
            }
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.setDailyReminder(reminder.copy(enabled = true))
    }
    LaunchedEffect(reminder) { DailyReviewReminderScheduler.scheduleNext(context, reminder) }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().background(if (MaterialTheme.colorScheme.background == androidx.compose.ui.graphics.Color(0xFF141C26)) androidx.compose.ui.graphics.Color(0xFF263D55) else androidx.compose.ui.graphics.Color(0xFF395979)).windowInsetsPadding(WindowInsets.statusBars).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, Modifier.size(48.dp)) { Icon(Icons.Default.ArrowBack, "Retour", tint = androidx.compose.ui.graphics.Color.White) }
            Text("Configuration du bilan", Modifier.weight(1f), color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TabRow(selectedTabIndex = tab.ordinal) {
            listOf(ReviewSettingsTab.QUESTIONS to "Questions", ReviewSettingsTab.ACTIVITIES to "Activités", ReviewSettingsTab.REMINDER to "Rappel").forEach { (key, label) ->
                Tab(selected = tab == key, onClick = { tab = key }, text = { Text(label, maxLines = 1) })
            }
        }
        when (tab) {
            ReviewSettingsTab.QUESTIONS -> ConfigList("Questions du bilan", "Faites glisser une ligne pour changer l’ordre. Les anciennes réponses sont conservées.", "QUESTION", config, categories, values, families, vm, onAdd = { addingSection = "QUESTION" })
            ReviewSettingsTab.ACTIVITIES -> ConfigList("Activités quotidiennes", "Choisissez les catégories proposées dans le bilan. Les mesures facultatives suivent le référentiel.", "ACTIVITY", config, categories, values, families, vm, onAdd = { addingSection = "ACTIVITY" })
            ReviewSettingsTab.REMINDER -> ReminderSettings(reminder, onChange = vm::setDailyReminder, onEnable = ::requestReminderEnable, onPermissionError = { permissionError = true })
        }
    }
    if (permissionError) AlertDialog(onDismissRequest = { permissionError = false }, title = { Text("Autorisation requise") }, text = { Text("Autorise les notifications et l’accès « Alarmes et rappels » dans les paramètres Android pour recevoir le rappel à l’heure programmée. Les restrictions d’économie d’énergie du téléphone peuvent encore retarder une notification.") }, confirmButton = { TextButton(onClick = { permissionError = false }) { Text("Compris") } })
    addingSection?.let { section ->
        val configured = config.map { it.categoryId }.toSet()
        val eligible = categories.filter { category -> category.isEnabled && category.id !in configured && (section == "ACTIVITY" || values.any { it.categoryId == category.id && it.isEnabled }) }
        AddReviewCategoryDialog(section, eligible, values, families, onDismiss = { addingSection = null }, onChoose = { id ->
            vm.addReviewCategory(id, section) { permissionError = true }
            addingSection = null
        })
    }
}

@Composable private fun ConfigList(title: String, description: String, section: String, config: List<DailyReviewConfigEntity>, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, families: List<CategoryFamilyEntity>, vm: CalendarViewModel, onAdd: () -> Unit) {
    val rows = config.filter { it.section == section }.sortedBy { it.sortOrder }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(description, Modifier.padding(top = 8.dp, bottom = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        rows.forEachIndexed { index, item ->
            val category = categories.firstOrNull { it.id == item.categoryId } ?: return@forEachIndexed
            val value = values.firstOrNull { it.categoryId == category.id }
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).heightIn(min = 54.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)).padding(start = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("☷", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${value?.emoji.orEmpty()}  ${category.name}", Modifier.weight(1f).padding(horizontal = 10.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { val ordered = rows.map { it.id }.toMutableList(); if (index > 0) { val prior = ordered[index - 1]; ordered[index - 1] = ordered[index]; ordered[index] = prior; vm.reorderReviewConfig(section, ordered) } }, enabled = index > 0, modifier = Modifier.size(36.dp)) { Icon(Icons.Default.KeyboardArrowUp, "Monter") }
                IconButton(onClick = { val ordered = rows.map { it.id }.toMutableList(); if (index < ordered.lastIndex) { val next = ordered[index + 1]; ordered[index + 1] = ordered[index]; ordered[index] = next; vm.reorderReviewConfig(section, ordered) } }, enabled = index < rows.lastIndex, modifier = Modifier.size(36.dp)) { Icon(Icons.Default.KeyboardArrowDown, "Descendre") }
                Switch(checked = item.enabled, onCheckedChange = { vm.setReviewConfigEnabled(item.id, it) })
            }
        }
        TextButton(onClick = onAdd, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)) { Text(if (section == "QUESTION") "Ajouter une question" else "Ajouter des activités") }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable private fun AddReviewCategoryDialog(section: String, categories: List<CategoryEntity>, values: List<CategoryValueEntity>, families: List<CategoryFamilyEntity>, onDismiss: () -> Unit, onChoose: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val normalized = remember(query) { java.text.Normalizer.normalize(query.trim(), java.text.Normalizer.Form.NFD).replace("\\p{M}+".toRegex(), "").lowercase() }
    val familyNames = remember(families) { families.associate { it.id to it.name } }
    val matches = categories.filter { category ->
        val haystack = java.text.Normalizer.normalize("${category.name} ${familyNames[category.familyId].orEmpty()}", java.text.Normalizer.Form.NFD).replace("\\p{M}+".toRegex(), "").lowercase()
        normalized.isBlank() || haystack.contains(normalized)
    }.sortedWith(compareBy(frenchLabelComparator()) { it.name })
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (section == "QUESTION") "Ajouter une question" else "Ajouter des activités") }, text = {
        Column(Modifier.heightIn(max = 520.dp)) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Rechercher une catégorie") }, singleLine = true)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                matches.forEach { category ->
                    val emoji = values.firstOrNull { it.categoryId == category.id }?.emoji.orEmpty()
                    Row(Modifier.fillMaxWidth().clickable { onChoose(category.id) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(emoji, Modifier.width(32.dp), fontSize = 20.sp)
                        Column { Text(category.name, style = MaterialTheme.typography.bodyMedium); Text(familyNames[category.familyId].orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    HorizontalDivider()
                }
                if (matches.isEmpty()) Text("Aucune catégorie trouvée", Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } })
}

@Composable private fun ReminderSettings(settings: DailyReminderSettings, onChange: (DailyReminderSettings) -> Unit, onEnable: () -> Unit, onPermissionError: () -> Unit) {
    val context = LocalContext.current
    val days = listOf("L" to 1, "M" to 2, "M" to 3, "J" to 4, "V" to 5, "S" to 6, "D" to 7)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)).clickable { if (!settings.enabled) onEnable() else onChange(settings.copy(enabled = false)) }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Rappel quotidien", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Switch(checked = settings.enabled, onCheckedChange = { if (it) onEnable() else onChange(settings.copy(enabled = false)) })
        }
        Text("Le rappel est envoyé à l’heure choisie, même si le bilan du jour existe déjà.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = { TimePickerDialog(context, { _, h, m -> onChange(settings.copy(hour = h, minute = m)) }, settings.hour, settings.minute, true).show() }, modifier = Modifier.fillMaxWidth().height(58.dp)) {
            Text("Heure", Modifier.weight(1f)); Text("%02d:%02d".format(settings.hour, settings.minute)); Text("  ›")
        }
        Text("Jours de la semaine", style = MaterialTheme.typography.labelLarge)
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha=.45f), RoundedCornerShape(10.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Jours de rappel", style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                days.forEach { (label, day) ->
                    val selected = day in settings.weekdays
                    val shape = RoundedCornerShape(8.dp)
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(shape).background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.primary, shape).selectable(selected, role = Role.Checkbox) {
                        val next = if (selected) settings.weekdays - day else settings.weekdays + day
                        onChange(settings.copy(weekdays = next))
                    }.testTag("reminder-day-$day"), contentAlignment = Alignment.Center) {
                        Text(label, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(12.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary)); Text("Activé", Modifier.padding(start = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.width(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(12.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(50))); Text("Désactivé", Modifier.padding(start = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}
