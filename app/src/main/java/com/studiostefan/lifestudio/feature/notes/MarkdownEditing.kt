package com.studiostefan.lifestudio.feature.notes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.math.BigInteger

enum class MarkdownTool { H1,H2,H3,BOLD,ITALIC,STRIKE,BULLET,NUMBERED,CHECKLIST,QUOTE,CODE,LINK,RULE,TABLE,IMAGE,UNDO,REDO,HELP }

object MarkdownEditing {
    fun apply(value: TextFieldValue, tool: MarkdownTool): TextFieldValue {
        val source = value.text
        val start = value.selection.min.coerceIn(0, source.length)
        val end = value.selection.max.coerceIn(start, source.length)
        val selected = source.substring(start, end)
        val (replacement, cursor) = when (tool) {
            MarkdownTool.H1 -> return heading(value, "# ")
            MarkdownTool.H2 -> return heading(value, "## ")
            MarkdownTool.H3 -> return heading(value, "### ")
            MarkdownTool.BOLD -> wrap(selected, "**", "**", "**")
            MarkdownTool.ITALIC -> wrap(selected, "*", "*", "*")
            MarkdownTool.STRIKE -> wrap(selected, "~~", "~~", "~~")
            MarkdownTool.BULLET -> prefixLines(selected, "- ")
            MarkdownTool.NUMBERED -> prefixLines(selected, "1. ")
            MarkdownTool.CHECKLIST -> prefixLines(selected, "- [ ] ")
            MarkdownTool.QUOTE -> prefixLines(selected, "> ")
            MarkdownTool.CODE -> wrap(selected, 96.toChar().toString(), 96.toChar().toString(), 96.toChar().toString())
            MarkdownTool.LINK -> if (selected.isEmpty()) "[](https://)" to 1 else "[$selected](https://)" to (selected.length + 11)
            MarkdownTool.RULE -> "\n---\n" to 4
            MarkdownTool.TABLE -> "|  |  |\n| --- | --- |\n|  |  |" to 2
            MarkdownTool.IMAGE -> return value
            MarkdownTool.UNDO, MarkdownTool.REDO, MarkdownTool.HELP -> return value
        }
        val next = source.replaceRange(start, end, replacement)
        return TextFieldValue(next, TextRange((start + cursor).coerceIn(0, next.length)))
    }

    fun insertImages(value: TextFieldValue, references: List<String>): TextFieldValue {
        if (references.isEmpty()) return value
        val source = value.text
        val start = value.selection.min.coerceIn(0, source.length)
        val end = value.selection.max.coerceIn(start, source.length)
        val before = source.substring(0, start)
        val after = source.substring(end)
        val prefix = if (before.isNotEmpty() && !before.endsWith("\n\n")) if (before.endsWith('\n')) "\n" else "\n\n" else ""
        val suffix = if (after.isNotEmpty() && !after.startsWith("\n\n")) if (after.startsWith('\n')) "\n" else "\n\n" else ""
        val insertion = references.joinToString("\n\n") { "![]($it)" }
        val replacement = prefix + insertion + suffix
        val next = source.replaceRange(start, end, replacement)
        return TextFieldValue(next, TextRange(start + prefix.length + insertion.length))
    }

    private fun wrap(selected: String, prefix: String, suffix: String, pair: String): Pair<String, Int> {
        val insertion = if (selected.isEmpty()) prefix + suffix else prefix + selected + suffix
        return insertion to if (selected.isEmpty()) pair.length else insertion.length
    }

    private fun heading(value: TextFieldValue, prefix: String): TextFieldValue {
        val source = value.text
        val start = value.selection.min.coerceIn(0, source.length)
        val end = value.selection.max.coerceIn(start, source.length)
        if (start != end) {
            val selected = source.substring(start, end)
            val replacement = selected.lines().joinToString("\n") { line ->
                prefix + line.replace(Regex("^#{1,3}\\s+"), "")
            }
            val next = source.replaceRange(start, end, replacement)
            return TextFieldValue(next, TextRange(start + replacement.length))
        }
        val lineStart = source.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val lineEnd = source.indexOf('\n', start).let { if (it < 0) source.length else it }
        val line = source.substring(lineStart, lineEnd)
        val oldPrefix = Regex("^#{1,3}\\s+").find(line)?.value
        val next = source.replaceRange(lineStart, lineStart + (oldPrefix?.length ?: 0), prefix)
        val cursor = if (oldPrefix == null) start + prefix.length else start - oldPrefix.length + prefix.length
        return TextFieldValue(next, TextRange(cursor.coerceIn(0, next.length)))
    }

    private fun prefixLines(selected: String, prefix: String): Pair<String, Int> {
        if (selected.isEmpty()) return prefix to prefix.length
        val replacement = selected.lines().joinToString("\n") { "$prefix$it" }
        return replacement to replacement.length
    }

    /** Continues an active Markdown list after Enter; an empty item exits the list. */
    fun continueList(old: TextFieldValue, edited: TextFieldValue): TextFieldValue {
        if (edited.text.length != old.text.length + 1) return edited
        val caret = edited.selection.start.coerceIn(0, edited.text.length)
        if (caret == 0 || edited.text.getOrNull(caret - 1) != '\n') return edited
        val lineEnd = caret - 1
        val lineStart = edited.text.lastIndexOf('\n', (lineEnd - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val line = edited.text.substring(lineStart, lineEnd)
        val match = Regex("^(\\s*(?:>\\s*)?)([-+*]|(\\d+)([.)]))\\s+(?:\\[([ xX])\\]\\s+)?(.*)$").matchEntire(line) ?: return edited
        val indentAndQuote = match.groupValues[1]
        val marker = match.groupValues[2]
        val number = match.groupValues[3]
        val delimiter = match.groupValues[4]
        val taskState = match.groupValues[5]
        val content = match.groupValues[6]
        return if (content.isBlank()) {
            TextFieldValue(edited.text.removeRange(lineStart, lineEnd), TextRange(lineStart))
        } else {
            val nextMarker = if (number.isEmpty()) marker else BigInteger(number).add(BigInteger.ONE).toString() + delimiter
            val prefix = indentAndQuote + nextMarker + " " + if (taskState.isNotEmpty()) "[ ] " else ""
            TextFieldValue(edited.text.substring(0, caret) + prefix + edited.text.substring(caret), TextRange(caret + prefix.length))
        }
    }
}
