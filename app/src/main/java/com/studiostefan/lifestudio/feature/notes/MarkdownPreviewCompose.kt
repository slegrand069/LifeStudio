package com.studiostefan.lifestudio.feature.notes

import android.graphics.Bitmap
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.LeadingMarginSpan
import android.text.style.StrikethroughSpan
import android.view.View
import android.widget.TextView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.text.HtmlCompat
import com.studiostefan.lifestudio.core.data.NoteImageEntity
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.parser.Parser

internal val NoteImageViewerScaleKey = SemanticsPropertyKey<Float>("NoteImageViewerScale")
internal var SemanticsPropertyReceiver.noteImageViewerScale by NoteImageViewerScaleKey

internal data class NoteViewerImage(val entity: NoteImageEntity, val file: File, val alt: String)

@Composable
internal fun MarkdownPreviewContent(
    markdown: String,
    storage: NoteImageStorage,
    records: List<NoteImageEntity>,
    modifier: Modifier = Modifier,
    onTask: (Int, Boolean) -> Unit,
    onImageClick: (String) -> Unit
) {
    val blocks = remember(markdown) { MarkdownPreviewSupport.previewBlocks(markdown) }
    val taskStarts = remember(blocks) {
        var index = 0
        blocks.map { block ->
            val start = index
            if (block is MarkdownPreviewBlock.Text) index += block.html.count { it == '\uE000' || it == '\uE001' }
            start
        }
    }
    LazyColumn(modifier.testTag("markdown-preview"), contentPadding = PaddingValues(vertical = 10.dp)) {
        itemsIndexed(blocks, key = { index, _ -> "preview-block-$index" }) { index, block ->
            when (block) {
                is MarkdownPreviewBlock.Text -> if (block.html.isNotBlank()) AndroidMarkdownHtmlPreview(block.html, taskStarts[index], onTask)
                is MarkdownPreviewBlock.Table -> MarkdownTable(block)
                is MarkdownPreviewBlock.Image -> {
                    val entity = records.firstOrNull { it.relativePath == block.source }
                    val file = remember(entity, storage, block.source) { entity?.let { storage.resolve(block.source, records) } }
                    if (file != null) {
                        NoteImagePreview(block.alt, file, storage, Modifier.fillMaxWidth(), onClick = { onImageClick(block.source) })
                    } else {
                        UnavailableNoteImage(block.alt)
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidMarkdownHtmlPreview(html: String, taskIndexStart: Int, onTask: (Int, Boolean) -> Unit) {
    val color = MaterialTheme.colorScheme.onBackground
    val density = LocalDensity.current
    AndroidView(modifier = Modifier.fillMaxWidth().testTag("markdown-preview-native"), factory = { context ->
        TextView(context).apply {
            tag = "daily-note-preview-native"
            textSize = 16f
            typeface = context.resources.getFont(com.studiostefan.lifestudio.R.font.inter_variable)
            setLineSpacing(7f, 1f)
            movementMethod = LinkMovementMethod.getInstance()
            highlightColor = android.graphics.Color.TRANSPARENT
        }
    }, update = { view ->
        view.setTextColor(android.graphics.Color.rgb((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()))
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
        Regex("[\uE000\uE001]").findAll(styled).toList().forEachIndexed { localIndex, match ->
            val checked = match.value == "\uE001"
            val start = match.range.first
            styled.replace(start, match.range.last + 1, if (checked) "☑" else "☐")
            if (checked) {
                val lineEnd = styled.indexOf("\n", start + 1).let { if (it < 0) styled.length else it }
                if (lineEnd > start + 1) styled.setSpan(StrikethroughSpan(), start + 1, lineEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            styled.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) = onTask(taskIndexStart + localIndex, !checked)
                override fun updateDrawState(ds: android.text.TextPaint) { ds.color = android.graphics.Color.rgb((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()); ds.isUnderlineText = false }
            }, start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        view.text = styled
    })
}

@Composable
private fun MarkdownTable(table: MarkdownPreviewBlock.Table) {
    val border = MaterialTheme.colorScheme.outlineVariant
    val header = MaterialTheme.colorScheme.secondaryContainer
    val body = MaterialTheme.colorScheme.surface
    val cellTextColor = MaterialTheme.colorScheme.onSurface
    Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 10.dp)) {
        Column(Modifier.background(border, RoundedCornerShape(4.dp)).padding(1.dp)) {
            table.rows.forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    row.forEachIndexed { cellIndex, cell ->
                        val alignment = when (cell.alignment) { "center" -> TextAlign.Center; "right" -> TextAlign.End; else -> TextAlign.Start }
                        Box(Modifier.width(142.dp).heightIn(min = 48.dp).background(if (rowIndex == 0) header else body).padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.CenterStart) {
                            AndroidView(factory = { context -> TextView(context).apply { tag = "markdown-table-cell-$rowIndex-$cellIndex"; textSize = 14f; typeface = context.resources.getFont(com.studiostefan.lifestudio.R.font.inter_variable); setTextColor(android.graphics.Color.BLACK) } }, update = { view ->
                                view.setTextColor(android.graphics.Color.rgb((cellTextColor.red * 255).toInt(), (cellTextColor.green * 255).toInt(), (cellTextColor.blue * 255).toInt()))
                                view.text = HtmlCompat.fromHtml(cell.html, HtmlCompat.FROM_HTML_MODE_LEGACY)
                                view.textAlignment = when (alignment) { TextAlign.Center -> View.TEXT_ALIGNMENT_CENTER; TextAlign.End -> View.TEXT_ALIGNMENT_VIEW_END; else -> View.TEXT_ALIGNMENT_VIEW_START }
                                view.setTypeface(view.typeface, if (rowIndex == 0) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                            }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteImagePreview(alt: String, file: File, storage: NoteImageStorage, modifier: Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var bitmap by remember(file) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(file) { mutableStateOf(false) }
    BoxWithConstraints(modifier.padding(vertical = 10.dp)) {
        val widthPx = with(density) { maxWidth.roundToPx() }
        LaunchedEffect(file, widthPx) {
            bitmap = runCatching { storage.decodeForDisplay(file, widthPx) }.getOrNull()
            failed = bitmap == null
        }
        if (failed) UnavailableNoteImage(alt, Modifier.fillMaxWidth())
        else bitmap?.let { decoded ->
            val fit = minOf(
                1f,
                with(density) { maxWidth.toPx() / decoded.width },
                with(density) { 560.dp.toPx() / decoded.height }
            )
            val imageWidth = with(density) { (decoded.width * fit).toDp() }
            val imageHeight = with(density) { (decoded.height * fit).toDp() }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(decoded.asImageBitmap(), contentDescription = alt.ifBlank { "Image de la note" }, modifier = Modifier.width(imageWidth).height(imageHeight).clickable(onClick = onClick), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                if (alt.isNotBlank()) Text(HtmlCompat.fromHtml(alt, HtmlCompat.FROM_HTML_MODE_LEGACY).toString(), Modifier.fillMaxWidth().padding(top = 5.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun UnavailableNoteImage(alt: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(min = 104.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.BrokenImage, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Image indisponible", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        if (alt.isNotBlank()) Text(HtmlCompat.fromHtml(alt, HtmlCompat.FROM_HTML_MODE_LEGACY).toString(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun NoteImageViewer(images: List<NoteViewerImage>, initialIndex: Int, storage: NoteImageStorage, onDismiss: () -> Unit) {
    if (images.isEmpty()) return
    var index by remember(images, initialIndex) { mutableIntStateOf(initialIndex.coerceIn(images.indices)) }
    var controlsVisible by remember { mutableStateOf(true) }
    val zoomState = remember { mutableFloatStateOf(1f) }
    var scale by zoomState
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    val currentIndexState = rememberUpdatedState(index)
    val context = LocalContext.current
    var bitmap by remember(index, images) { mutableStateOf<Bitmap?>(null) }
    var imageLoading by remember(index, images) { mutableStateOf(true) }
    LaunchedEffect(index) {
        val target = images[index]
        imageLoading = true
        bitmap = runCatching { storage.decodeForDisplay(target.file, 2560) }.getOrNull()
        imageLoading = false
        zoomState.floatValue = 1f; panX = 0f; panY = 0f
    }
    BackHandler(onBack = onDismiss)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black).testTag("note-image-viewer")) {
            bitmap?.let { decoded ->
                Image(decoded.asImageBitmap(), contentDescription = "Image ${index + 1} sur ${images.size}", modifier = Modifier.fillMaxSize().testTag("note-image-viewer-image").semantics { noteImageViewerScale = scale }.graphicsLayer { scaleX = scale; scaleY = scale; translationX = panX; translationY = panY }.pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (zoomState.floatValue <= 1.05f && zoom <= 1.01f && abs(pan.x) > abs(pan.y)) {
                            if (pan.x < -38f && currentIndexState.value < images.lastIndex) index = currentIndexState.value + 1
                            else if (pan.x > 38f && currentIndexState.value > 0) index = currentIndexState.value - 1
                        } else {
                            zoomState.floatValue = (zoomState.floatValue * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) { panX += pan.x; panY += pan.y } else { panX = 0f; panY = 0f }
                        }
                    }
                }.pointerInput(index) {
                    detectTapGestures(onTap = { controlsVisible = !controlsVisible }, onDoubleTap = {
                        zoomState.floatValue = if (zoomState.floatValue > 1f) 1f else 2.5f
                        if (zoomState.floatValue == 1f) { panX = 0f; panY = 0f }
                    })
                }, contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            }
            if (bitmap == null && !imageLoading) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.BrokenImage, null, tint = Color.White)
                Text("Image indisponible", color = Color.White)
            }
            if (controlsVisible) {
                IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp).size(48.dp)) { Icon(Icons.Default.Close, "Fermer", tint = Color.White) }
                Text("${index + 1} / ${images.size}", Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 22.dp), color = Color.White, style = MaterialTheme.typography.titleMedium)
                images[index].alt.takeIf(String::isNotBlank)?.let { Text(HtmlCompat.fromHtml(it, HtmlCompat.FROM_HTML_MODE_LEGACY).toString(), Modifier.align(Alignment.BottomCenter).navigationBarsPadding().fillMaxWidth().background(Color.Black.copy(.55f)).padding(14.dp), color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}
