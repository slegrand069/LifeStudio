package com.studiostefan.lifestudio.feature.notes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownEditingTest {
    @Test fun wrapsSelectedTextAndKeepsCursorAfterInsertion() {
        val result = MarkdownEditing.apply(TextFieldValue("bonjour", TextRange(0, 7)), MarkdownTool.BOLD)
        assertEquals("**bonjour**", result.text)
        assertEquals(11, result.selection.start)
    }

    @Test fun insertsAtCursorInsteadOfAppendingToDocument() {
        val result = MarkdownEditing.apply(TextFieldValue("avantaprès", TextRange(5)), MarkdownTool.ITALIC)
        assertEquals("avant**après", result.text)
        assertEquals(6, result.selection.start)
    }

    @Test fun insertsOnlyFormattingMarkersAndKeepsCursorInsideThem() {
        val bold = MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.BOLD)
        assertEquals("****", bold.text)
        assertEquals(2, bold.selection.start)
        val italic = MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.ITALIC)
        assertEquals("**", italic.text)
        assertEquals(1, italic.selection.start)
        val strike = MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.STRIKE)
        assertEquals("~~~~", strike.text)
        assertEquals(2, strike.selection.start)
        val code = MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.CODE)
        assertEquals("``", code.text)
        assertEquals(1, code.selection.start)
        assertEquals("## ", MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.H2).text)
        assertEquals("- ", MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.BULLET).text)
        assertEquals("> ", MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.QUOTE).text)
        assertEquals("[](https://)", MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.LINK).text)
        assertEquals(1, MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.LINK).selection.start)
    }

    @Test fun appliesMarkersAroundSelectionWithoutAddingWordsOrSpaces() {
        val result = MarkdownEditing.apply(TextFieldValue("mot garde", TextRange(0, 3)), MarkdownTool.BOLD)
        assertEquals("**mot** garde", result.text)
        assertEquals(7, result.selection.start)
    }

    @Test fun continuesNumberedListsAndPreservesNestedIndentation() {
        assertEquals("1. Premier\n2. ", enter("1. Premier").text)
        assertEquals("8) Deuxième\n9) ", enter("8) Deuxième").text)
        assertEquals("  7. Parent\n    3. Enfant\n    4. ", enter("  7. Parent\n    3. Enfant").text)
    }

    @Test fun continuesBulletsAndCreatesFreshUncheckedTasks() {
        assertEquals("- élément\n- ", enter("- élément").text)
        assertEquals("- [x] terminé\n- [ ] ", enter("- [x] terminé").text)
        assertEquals("1. ", MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.NUMBERED).text)
    }

    @Test fun enterOnEmptyOrderedOrChecklistItemExitsTheList() {
        assertEquals("\n", enter("12. ").text)
        assertEquals("\n", enter("- [ ] ").text)
    }

    @Test fun continuesAndExitsChecklistOnEmptyItem() {
        val old = TextFieldValue("- [ ] tâche", TextRange(11))
        val typedEnter = TextFieldValue("- [ ] tâche\n", TextRange(12))
        assertEquals("- [ ] tâche\n- [ ] ", MarkdownEditing.continueList(old, typedEnter).text)
        val emptyOld = TextFieldValue("- [ ] ", TextRange(6))
        val emptyNext = TextFieldValue("- [ ] \n", TextRange(7))
        assertEquals("\n", MarkdownEditing.continueList(emptyOld, emptyNext).text)
    }

    @Test fun createsHeadingAndTableAtCursor() {
        assertEquals("## ", MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.H2).text)
        assertEquals(3, MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.H2).selection.start)
        assertTrue(MarkdownEditing.apply(TextFieldValue(""), MarkdownTool.TABLE).text.contains("| --- | --- |"))
    }

    @Test fun insertsOneImageReferenceAtTheCursorAndSeparatesMultipleImages() {
        val source = "Avant\nAprès"
        val result = MarkdownEditing.insertImages(TextFieldValue(source, TextRange(6)), listOf("images/id-1.jpg", "images/id-2.png"))
        assertEquals("Avant\n\n![](images/id-1.jpg)\n\n![](images/id-2.png)\n\nAprès", result.text)
        assertEquals(result.text.indexOf("\n\nAprès"), result.selection.start)
    }

    @Test fun insertsImageReferenceWithoutChangingTextAroundSelectionOrWithOneLineBoundary() {
        val result = MarkdownEditing.insertImages(TextFieldValue("texte", TextRange(5)), listOf("images/id.jpg"))
        assertEquals("texte\n\n![](images/id.jpg)", result.text)
        val empty = MarkdownEditing.insertImages(TextFieldValue(""), listOf("images/id.jpg"))
        assertEquals("![](images/id.jpg)", empty.text)
    }

    private fun assertTrue(value: Boolean) = org.junit.Assert.assertTrue(value)

    private fun enter(text: String): TextFieldValue {
        val old = TextFieldValue(text, TextRange(text.length))
        val changed = TextFieldValue(text + "\n", TextRange(text.length + 1))
        return MarkdownEditing.continueList(old, changed)
    }
}
