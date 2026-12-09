package com.studiostefan.lifestudio.feature.notes

import org.commonmark.Extension
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.text.TextContentRenderer
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.task.list.items.TaskListItemsExtension

data class MarkdownTask(val lineStart: Int, val markerOffset: Int, val checked: Boolean)

object MarkdownPreviewSupport {
    private val extensions: List<Extension> = listOf(TablesExtension.create(), StrikethroughExtension.create(), TaskListItemsExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    private data class ListFrame(val ordered: Boolean, var nextNumber: Int)

    fun tasks(markdown: String): List<MarkdownTask> {
        val result = mutableListOf<MarkdownTask>()
        var offset = 0
        var fenceChar: Char? = null
        var fenceLength = 0
        markdown.split('\n').forEach { line ->
            val fence = Regex("^\\s{0,3}(`{3,}|~{3,}).*$").find(line)
            if (fence != null) {
                val token = fence.groupValues[1]
                if (fenceChar == null) { fenceChar = token.first(); fenceLength = token.length }
                else if (token.first() == fenceChar && token.length >= fenceLength) { fenceChar = null; fenceLength = 0 }
            } else if (fenceChar == null) {
                val match = Regex("^(\\s*(?:>\\s*)*(?:[-+*]|\\d+[.)])\\s+)\\[([ xX])]($|\\s)").find(line)
                if (match != null) {
                    val marker = match.groups[2]!!.range.first
                    result += MarkdownTask(offset, offset + marker, line[marker] != ' ')
                }
            }
            offset += line.length + 1
        }
        return result
    }

    fun toggle(markdown: String, taskIndex: Int, checked: Boolean): String {
        val task = tasks(markdown).getOrNull(taskIndex) ?: return markdown
        val marker = task.markerOffset
        val next = if (checked) 'x' else ' '
        return if (markdown.getOrNull(marker) == next) markdown else markdown.replaceRange(marker, marker + 1, next.toString())
    }

    fun renderedHtml(markdown: String): String {
        var html = renderer.render(parser.parse(preserveBlankLines(markdown)))
        html = formatListMarkup(html)
        html = Regex("<input\\b[^>]*type=[\"']checkbox[\"'][^>]*/?>", RegexOption.IGNORE_CASE).replace(html) { match ->
            val checked = Regex("\\bchecked(?:=[\"']checked[\"'])?", RegexOption.IGNORE_CASE).containsMatchIn(match.value)
            val glyph = if (checked) '\uE001' else '\uE000'
            "<span>$glyph</span>"
        }
        return html
    }

    private fun preserveBlankLines(markdown: String): String {
        val lines = markdown.split('\n').map { if (it.isBlank()) "" else it }
        val output = mutableListOf<String>()
        var index = 0
        var fence: Char? = null
        var fenceSize = 0
        while (index < lines.size) {
            val line = lines[index]
            val fenceToken = Regex("^\\s{0,3}(`{3,}|~{3,}).*$").find(line)?.groupValues?.get(1)
            if (fenceToken != null) {
                if (fence == null) { fence = fenceToken.first(); fenceSize = fenceToken.length }
                else if (fenceToken.first() == fence && fenceToken.length >= fenceSize) { fence = null; fenceSize = 0 }
                output += line
                index++
            } else if (fence == null && line.isEmpty()) {
                var end = index
                while (end < lines.size && lines[end].isEmpty()) end++
                val count = end - index
                repeat(count.coerceAtLeast(1)) { output += "" }
                repeat((count - 1).coerceAtLeast(0)) {
                    output += "<!--LIFESTUDIO_GAP-->"
                    output += ""
                }
                index = end
            } else {
                output += line
                index++
            }
        }
        return output.joinToString("\n")
    }

    private fun formatListMarkup(html: String): String {
        val token = Regex("</?(?:ol|ul|li)\\b[^>]*>", RegexOption.IGNORE_CASE)
        val lists = mutableListOf<ListFrame>()
        val items = mutableListOf<Pair<Int, Int>>()
        val output = StringBuilder()
        var sourceIndex = 0
        var itemId = 0
        token.findAll(html).forEach { match ->
            output.append(html, sourceIndex, match.range.first)
            val raw = match.value
            val closing = raw.startsWith("</")
            val name = Regex("[a-z]+", RegexOption.IGNORE_CASE).find(raw)?.value?.lowercase().orEmpty()
            when (name) {
                "ol", "ul" -> if (!closing) {
                    val start = Regex("\\bstart=[\"'](\\d+)[\"']", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 1
                    lists += ListFrame(name == "ol", start)
                    output.append("<br />")
                } else {
                    if (lists.isNotEmpty()) lists.removeAt(lists.lastIndex)
                    output.append("<br />")
                }
                "li" -> if (!closing) {
                    val frame = lists.lastOrNull()
                    val id = itemId++
                    val afterOpen = html.substring(match.range.last + 1)
                    val isTask = Regex("^\\s*<input\\b[^>]*type=[\"']checkbox[\"']", RegexOption.IGNORE_CASE).containsMatchIn(afterOpen)
                    val marker = when {
                        isTask -> ""
                        frame?.ordered == true -> "${frame.nextNumber++}. "
                        else -> "• "
                    }
                    val level = (lists.size - 1).coerceAtLeast(0)
                    items += id to level
                    output.append("<span>").append(listMarker(id, level, true)).append("</span>")
                    repeat(level * 3) { output.append("&nbsp;") }
                    output.append(marker.replace(" ", "&nbsp;"))
                } else {
                    val (id, level) = items.removeAt(items.lastIndex)
                    output.append("<span>").append(listMarker(id, level, false)).append("</span><br />")
                }
            }
            sourceIndex = match.range.last + 1
        }
        output.append(html, sourceIndex, html.length)
        return output.toString().replace("<!--LIFESTUDIO_GAP-->", "<br /><br />")
    }

    private fun listMarker(id: Int, level: Int, start: Boolean): String = "\uE100" + id + ":" + level + ":" + if (start) "S\uE101" else "E\uE101"

    fun plainText(markdown: String): String = TextContentRenderer.builder().extensions(extensions).build().render(parser.parse(markdown)).trim()
}
