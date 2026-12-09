package com.studiostefan.lifestudio.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiostefan.lifestudio.core.data.CategoryEntity
import com.studiostefan.lifestudio.core.data.CanonicalNames
import com.studiostefan.lifestudio.domain.calendar.MonthlyDisplayPriority

@Composable
fun MonthlyPriorityScreen(vm: CalendarViewModel, onBack: () -> Unit) {
    val families by vm.families.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val values by vm.values.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        com.studiostefan.lifestudio.feature.events.EventToolbar("Priorités mensuelles", onBack)
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true,
            label = { Text("Rechercher une catégorie") }, leadingIcon = { Icon(Icons.Default.Search, null) })
        Text(categories.count { it.isEnabled }.toString() + " catégories", Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            var visibleCount = 0
            families.forEach { family ->
                val familyCategories = categories.filter { it.familyId == family.id && it.isEnabled }
                val familyMatch = query.isNotBlank() && CanonicalNames.of(family.name).contains(CanonicalNames.of(query))
                val matching = familyCategories.filter { query.isBlank() || familyMatch || CanonicalNames.of(it.name).contains(CanonicalNames.of(query)) }
                if (matching.isNotEmpty()) {
                    visibleCount += matching.size
                    val open = query.isNotBlank() || expanded[family.id] == true
                    Row(Modifier.fillMaxWidth().clickable { expanded[family.id] = !open }.padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(family.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text(matching.size.toString(), style = MaterialTheme.typography.labelSmall)
                        Text(if (open) "⌃" else "⌄", Modifier.padding(start = 8.dp))
                    }
                    if (open) matching.forEach { category ->
                        PriorityCategoryRow(category, values.firstOrNull { it.categoryId == category.id && it.isEnabled }?.emoji ?: "•") {
                            vm.setCategoryMonthlyPriority(category, it.name)
                        }
                    }
                    HorizontalDivider()
                }
            }
            if (visibleCount == 0) Text("Aucun résultat", Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PriorityCategoryRow(category: CategoryEntity, emoji: String, onPriority: (MonthlyDisplayPriority) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, Modifier.width(36.dp), style = MaterialTheme.typography.titleMedium)
        Text(category.name, Modifier.weight(1f), maxLines = 2, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf(MonthlyDisplayPriority.HIGH, MonthlyDisplayPriority.NORMAL, MonthlyDisplayPriority.LOW).forEach { priority ->
                val selected = MonthlyDisplayPriority.parse(category.monthlyDisplayPriority) == priority
                Surface(onClick = { if (!selected) onPriority(priority) },
                    modifier = Modifier.width(28.dp).height(30.dp), shape = MaterialTheme.shapes.small,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(priority.label.take(1), style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.semantics { contentDescription = priority.label })
                    }
                }
            }
        }
    }
}