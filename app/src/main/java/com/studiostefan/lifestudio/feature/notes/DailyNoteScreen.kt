package com.studiostefan.lifestudio.feature.notes

import android.content.Intent
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.LeadingMarginSpan
import android.text.style.StrikethroughSpan
import android.view.View
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.core.text.HtmlCompat

private enum class NoteMode { EDIT, PREVIEW }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyNoteScreen(vm: CalendarViewModel, date: LocalDate, onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val preferences by vm.preferences.collectAsState()
    val imageStorage = remember(context, preferences.demoMode) { NoteImageStorage(context, preferences.demoMode) }
    var imageRecords by remember { mutableStateOf(emptyList<com.studiostefan.lifestudio.core.data.NoteImageEntity>()) }
    var imageError by remember { mutableStateOf<String?>(null) }
    var viewerSource by remember { mutableStateOf<String?>(null) }
    var markdown by rememberSaveable(date.toString(), stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var baseline by rememberSaveable(date.toString()) { mutableStateOf("") }
    var mode by rememberSaveable(date.toString()) { mutableStateOf(NoteMode.EDIT) }
    var initialized by rememberSaveable(date.toString()) { mutableStateOf(false) }
    var existing by rememberSaveable(date.toString()) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmAbandon by remember { mutableStateOf(false) }
    var confirmEmpty by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val undo = remember { mutableStateListOf<TextFieldValue>() }
    val redo = remember { mutableStateListOf<TextFieldValue>() }
    val isDirty = markdown.text != baseline
    val tasks = remember(markdown.text) { MarkdownPreviewSupport.tasks(markdown.text) }
    val previewScroll = rememberScrollState()
    val previewImages = remember(markdown.text) { MarkdownPreviewSupport.previewBlocks(markdown.text).filterIsInstance<MarkdownPreviewBlock.Image>() }
    val viewerImages = remember(previewImages, imageRecords, imageStorage) {
        previewImages.mapNotNull { image ->
            val record = imageRecords.firstOrNull { it.relativePath == image.source } ?: return@mapNotNull null
            imageStorage.resolve(image.source, imageRecords)?.let { NoteViewerImage(record, it, image.alt) }
        }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            imageError = null
            var imported: List<com.studiostefan.lifestudio.core.data.NoteImageEntity> = emptyList()
            runCatching {
                imported = imageStorage.importAll(uris)
                vm.registerNoteImages(imported)
                val next = MarkdownEditing.insertImages(markdown, imported.map { it.relativePath })
                if (next.text != markdown.text) { undo.add(markdown); redo.clear(); markdown = next }
                imageRecords = vm.noteImages()
                feedback = if (imported.size == 1) "Image insérée" else "${imported.size} images insérées"
            }.onFailure { failure ->
                imported.forEach(imageStorage::delete)
                imageError = failure.message ?: "L’importation des images a échoué."
            }
        }
    }
    val dateLabel = remember(date) { date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRANCE)).replaceFirstChar { it.uppercase(Locale.FRANCE) } }

    LaunchedEffect(date, preferences.demoMode) {
        imageStorage.cleanupInterruptedImports()
        val result = runCatching { vm.loadNote(date) }
        if (!initialized && result.isSuccess) {
            val note = result.getOrNull()
            existing = note != null
            baseline = note?.markdown.orEmpty()
            markdown = TextFieldValue(baseline, TextRange(baseline.length))
            mode = if (note == null) NoteMode.EDIT else NoteMode.PREVIEW
            initialized = true
        } else if (result.isFailure) {
            loadError = "Impossible de charger cette note. L’enregistrement est suspendu tant que la lecture échoue."
        }
        runCatching { vm.noteImages() }.onSuccess { records ->
            imageRecords = records
            imageStorage.cleanupUntrackedFiles(records)
            runCatching {
                val saved = vm.noteMarkdowns()
                val pending = records.filterNot { it.isCommitted }
                val stale = imageStorage.removeUnused(pending, saved, listOf(markdown.text))
                if (stale.isNotEmpty()) vm.removeNoteImageMetadata(stale)
                imageRecords = vm.noteImages()
            }
        }
    }
    LaunchedEffect(feedback) { if (feedback != null) { kotlinx.coroutines.delay(2200); feedback = null } }

    fun leave() { if (isDirty) confirmAbandon = true else scope.launch { cleanupImages(vm, imageStorage, imageRecords, emptyList()); onBack() } }
    BackHandler(enabled = true) { leave() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF395979)).windowInsetsPadding(WindowInsets.statusBars).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::leave) { Icon(Icons.Default.ArrowBack, "Retour", tint = Color.White) }
            Text("Note quotidienne", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleLarge)
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Actions", tint = Color.White) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Copier le Markdown") }, onClick = { clipboard.setText(AnnotatedString(markdown.text)); menu = false; feedback = "Markdown copié" })
                    DropdownMenuItem(text = { Text("Copier le texte brut") }, onClick = { clipboard.setText(AnnotatedString(MarkdownPreviewSupport.plainText(markdown.text))); menu = false; feedback = "Texte copié" })
                    DropdownMenuItem(text = { Text("Partager la note") }, onClick = {
                        menu = false
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, MarkdownPreviewSupport.plainText(markdown.text))
                        context.startActivity(Intent.createChooser(send, "Partager la note"))
                    })
                    DropdownMenuItem(text = { Text("Aide Markdown") }, onClick = { menu = false; showHelp = true })
                    if (existing) DropdownMenuItem(text = { Text("Supprimer la note") }, onClick = { menu = false; confirmDelete = true })
                }
            }
        }
        Text(dateLabel, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f)).padding(4.dp)) {
            listOf(NoteMode.EDIT to "Édition", NoteMode.PREVIEW to "Aperçu").forEach { (tab, label) ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (mode == tab) MaterialTheme.colorScheme.surface else Color.Transparent).clickable { mode = tab }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = if (mode == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (mode == tab) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
        if (!initialized) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else {
            if (mode == NoteMode.EDIT) {
                MarkdownToolbar(
                    enabledUndo = undo.isNotEmpty(), enabledRedo = redo.isNotEmpty(), onTool = { tool ->
                        if (tool == MarkdownTool.HELP) showHelp = true
                        else if (tool == MarkdownTool.IMAGE) imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        else if (tool == MarkdownTool.UNDO) { if (undo.isNotEmpty()) { redo.add(markdown); markdown = undo.removeAt(undo.lastIndex) } }
                        else if (tool == MarkdownTool.REDO) { if (redo.isNotEmpty()) { undo.add(markdown); markdown = redo.removeAt(redo.lastIndex) } }
                        else { undo.add(markdown); redo.clear(); markdown = MarkdownEditing.apply(markdown, tool) }
                    }
                )
                loadError?.let { Text(it, Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                CompositionLocalProvider(
                    LocalTextSelectionColors provides TextSelectionColors(
                        handleColor = MaterialTheme.colorScheme.primary,
                        backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = .38f)
                    )
                ) {
                    BasicTextField(
                        value = markdown,
                        onValueChange = { changed ->
                            if (changed.text != markdown.text) { undo.add(markdown); redo.clear() }
                            markdown = MarkdownEditing.continueList(markdown, changed)
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp).testTag("daily-note-editor"),
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, lineHeight = 24.sp),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        decorationBox = { inner -> Box(Modifier.fillMaxSize()) { if (markdown.text.isEmpty()) Text("Écris ta note en Markdown…", color = MaterialTheme.colorScheme.onSurfaceVariant); inner() } }
                    )
                }
            } else {
                val complete = tasks.count { it.checked }
                if (tasks.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                        Text("$complete / ${tasks.size} tâches · ${complete * 100 / tasks.size} %", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LinearProgressIndicator(progress = { complete.toFloat() / tasks.size }, Modifier.fillMaxWidth().padding(top = 5.dp).height(4.dp), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
                if (markdown.text.isBlank()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Aucun contenu à afficher", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                else MarkdownPreviewContent(markdown.text, imageStorage, imageRecords, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp), onTask = { index, checked ->
                    val next = MarkdownPreviewSupport.toggle(markdown.text, index, checked)
                    if (next != markdown.text) {
                        markdown = TextFieldValue(next, markdown.selection)
                        if (existing && !isDirty) scope.launch { runCatching { vm.saveNote(date, next, imageIds(next, imageRecords, imageStorage)) }.onSuccess { baseline = next; feedback = "Note enregistrée"; cleanupImages(vm, imageStorage, imageRecords, listOf(next) + undo.map { it.text } + redo.map { it.text }) }.onFailure { feedback = "Enregistrement impossible" } }
                    }
                }, onImageClick = { viewerSource = it })
            }
        }
        imageError?.let { Text(it, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 10.dp).navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
            if (feedback != null) Text(feedback!!, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            else Spacer(Modifier.weight(1f))
            Button(onClick = {
                if (existing && markdown.text.isBlank()) confirmEmpty = true
                else if (markdown.text.isNotBlank()) scope.launch {
                    saving = true
                    runCatching { vm.saveNote(date, markdown.text, imageIds(markdown.text, imageRecords, imageStorage)) }.onSuccess { existing = true; baseline = markdown.text; feedback = "Note enregistrée"; cleanupImages(vm, imageStorage, imageRecords, listOf(markdown.text) + undo.map { it.text } + redo.map { it.text }) }.onFailure { feedback = "Échec de l’enregistrement" }
                    saving = false
                }
            }, enabled = initialized && loadError == null && !saving && isDirty, modifier = Modifier.testTag("daily-note-save")) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Enregistrer")
            }
        }
    }

    if (confirmDelete || confirmEmpty) AlertDialog(onDismissRequest = { confirmDelete = false; confirmEmpty = false }, title = { Text("Supprimer la note ?") }, text = { Text("La note du $dateLabel sera supprimée. Les événements et le bilan quotidien ne seront pas modifiés.") }, confirmButton = { TextButton(onClick = { confirmDelete = false; confirmEmpty = false; scope.launch { runCatching { vm.deleteNote(date) }.onSuccess { existing = false; baseline = ""; markdown = TextFieldValue(""); undo.clear(); redo.clear(); feedback = "Note supprimée"; cleanupImages(vm, imageStorage, imageRecords, emptyList()) }.onFailure { feedback = "Suppression impossible" } } }) { Text("Supprimer") } }, dismissButton = { TextButton(onClick = { confirmDelete = false; confirmEmpty = false }) { Text("Annuler") } })
    if (confirmAbandon) AlertDialog(onDismissRequest = { confirmAbandon = false }, title = { Text("Abandonner les modifications ?") }, text = { Text("Les modifications non enregistrées seront perdues.") }, confirmButton = { TextButton(onClick = { confirmAbandon = false; scope.launch { cleanupImages(vm, imageStorage, imageRecords, emptyList()); onBack() } }) { Text("Abandonner") } }, dismissButton = { TextButton(onClick = { confirmAbandon = false }) { Text("Continuer") } })
    if (showHelp) AlertDialog(onDismissRequest = { showHelp = false }, title = { Text("Aide Markdown") }, text = { Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) { listOf("# Titre 1", "## Titre 2", "### Titre 3", "**gras** · *italique* · ~~barré~~", "- Liste à puces", "1. Liste numérotée", "- [ ] Tâche", "> Citation", "`Code`", "[Lien](https://exemple.fr)", "--- Séparateur", "| A | B |\n|---|---|\n| 1 | 2 | Tableau").forEach { Text(it, Modifier.padding(vertical = 4.dp), style = MaterialTheme.typography.bodyMedium) } } }, confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Fermer") } })
    viewerSource?.let { source ->
        val index = viewerImages.indexOfFirst { it.entity.relativePath == source }.coerceAtLeast(0)
        NoteImageViewer(viewerImages, index, imageStorage) { viewerSource = null }
    }
}

@Composable
private fun MarkdownToolbar(enabledUndo: Boolean, enabledRedo: Boolean, onTool: (MarkdownTool) -> Unit) {
    val scroll = rememberScrollState()
    val tools = listOf(MarkdownTool.UNDO, MarkdownTool.REDO, MarkdownTool.H1, MarkdownTool.H2, MarkdownTool.H3, MarkdownTool.BOLD, MarkdownTool.ITALIC, MarkdownTool.STRIKE, MarkdownTool.BULLET, MarkdownTool.NUMBERED, MarkdownTool.CHECKLIST, MarkdownTool.QUOTE, MarkdownTool.CODE, MarkdownTool.LINK, MarkdownTool.RULE, MarkdownTool.TABLE, MarkdownTool.IMAGE, MarkdownTool.HELP)
    Box(Modifier.fillMaxWidth().height(54.dp)) {
        Row(Modifier.fillMaxSize().horizontalScroll(scroll).testTag("markdown-toolbar"), verticalAlignment = Alignment.CenterVertically) {
            tools.forEach { tool ->
                val label = when (tool) { MarkdownTool.UNDO -> "↶"; MarkdownTool.REDO -> "↷"; MarkdownTool.H1 -> "H1"; MarkdownTool.H2 -> "H2"; MarkdownTool.H3 -> "H3"; MarkdownTool.BOLD -> "B"; MarkdownTool.ITALIC -> "I"; MarkdownTool.STRIKE -> "S̶"; MarkdownTool.BULLET -> "• ≡"; MarkdownTool.NUMBERED -> "1. ≡"; MarkdownTool.CHECKLIST -> "☐"; MarkdownTool.QUOTE -> "❝"; MarkdownTool.CODE -> "‹ ›"; MarkdownTool.LINK -> "🔗"; MarkdownTool.RULE -> "―"; MarkdownTool.TABLE -> "▦"; MarkdownTool.IMAGE -> "+"; MarkdownTool.HELP -> "?" }
                val enabled = when (tool) { MarkdownTool.UNDO -> enabledUndo; MarkdownTool.REDO -> enabledRedo; else -> true }
                Box(Modifier.width(48.dp).fillMaxHeight().clickable(enabled = enabled) { onTool(tool) }.semantics { contentDescription = if (tool == MarkdownTool.IMAGE) "Insérer des images" else tool.name; role = androidx.compose.ui.semantics.Role.Button }, contentAlignment = Alignment.Center) { if (tool == MarkdownTool.IMAGE) Icon(Icons.Default.AddPhotoAlternate, null, tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(.35f), modifier = Modifier.size(22.dp)) else Text(label, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(.35f), fontWeight = if (tool in setOf(MarkdownTool.BOLD, MarkdownTool.H1, MarkdownTool.H2, MarkdownTool.H3)) FontWeight.Bold else FontWeight.Normal, fontSize = 15.sp) }
            }
        }
        if (scroll.maxValue > 0 && scroll.canScrollForward) Icon(Icons.Default.ChevronRight, "Faire défiler les outils", Modifier.align(Alignment.CenterEnd).padding(end = 4.dp).size(20.dp).background(MaterialTheme.colorScheme.surface.copy(.88f), RoundedCornerShape(8.dp)), tint = MaterialTheme.colorScheme.primary)
    }
}

private fun imageIds(markdown: String, records: List<com.studiostefan.lifestudio.core.data.NoteImageEntity>, storage: NoteImageStorage): List<String> {
    val paths = storage.references(markdown).toSet()
    return records.filter { it.relativePath in paths }.map { it.id }.distinct()
}

private suspend fun cleanupImages(
    vm: CalendarViewModel,
    storage: NoteImageStorage,
    records: List<com.studiostefan.lifestudio.core.data.NoteImageEntity>,
    liveMarkdown: List<String>
) {
    runCatching {
        val unused = storage.removeUnused(records, vm.noteMarkdowns(), liveMarkdown)
        if (unused.isNotEmpty()) vm.removeNoteImageMetadata(unused)
    }
}

@Composable
private fun AndroidMarkdownPreview(markdown: String, modifier: Modifier = Modifier, onTask: (Int, Boolean) -> Unit) {
    val color = MaterialTheme.colorScheme.onBackground
    val density = androidx.compose.ui.platform.LocalDensity.current
    AndroidView(modifier = modifier.testTag("markdown-preview"), factory = { context ->
        TextView(context).apply { tag = "daily-note-preview-native"; textSize = 16f; typeface = context.resources.getFont(com.studiostefan.lifestudio.R.font.inter_variable); setLineSpacing(7f, 1f); movementMethod = LinkMovementMethod.getInstance(); highlightColor = android.graphics.Color.TRANSPARENT; setTextColor(android.graphics.Color.BLACK) }
    }, update = { view ->
        view.setTextColor(android.graphics.Color.rgb((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()))
        val html = MarkdownPreviewSupport.renderedHtml(markdown)
        val styled = SpannableStringBuilder(HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY))
        val listMarker = Regex("[\uE100](\\d+):(\\d+):([SE])[\uE101]")
        val markerMatches = listMarker.findAll(styled).toList()
        val openings = markerMatches.filter { it.groupValues[3] == "S" }.associateBy { it.groupValues[1] }
        markerMatches.filter { it.groupValues[3] == "E" }.forEach { end ->
            val start = openings[end.groupValues[1]] ?: return@forEach
            val contentStart = start.range.last + 1
            val contentEnd = end.range.first
            if (contentEnd > contentStart) {
                val level = end.groupValues[2].toIntOrNull() ?: 0
                val base = with(density) { (level * 18).dp.roundToPx() }
                val hanging = with(density) { 18.dp.roundToPx() }
                styled.setSpan(LeadingMarginSpan.Standard(base, base + hanging), contentStart, contentEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        markerMatches.asReversed().forEach { styled.replace(it.range.first, it.range.last + 1, "") }
        val regex = Regex("[\uE000\uE001]")
        // One private-use marker per task keeps source offsets stable while becoming a checkbox glyph.
        regex.findAll(styled).forEachIndexed { taskIndex, match ->
            val checked = match.value == "\uE001"
            val start = match.range.first
            val end = match.range.last + 1
            styled.replace(start, end, if (checked) "☑" else "☐")
            if (checked) {
                val lineEnd = styled.indexOf("\n", start + 1).let { if (it < 0) styled.length else it }
                if (lineEnd > start + 1) styled.setSpan(StrikethroughSpan(), start + 1, lineEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            styled.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) = onTask(taskIndex, !checked)
                override fun updateDrawState(ds: android.text.TextPaint) { ds.color = android.graphics.Color.rgb((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()); ds.isUnderlineText = false }
            }, start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        view.text = styled
    })
}
