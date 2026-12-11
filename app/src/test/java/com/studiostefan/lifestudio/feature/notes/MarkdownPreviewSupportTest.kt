package com.studiostefan.lifestudio.feature.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownPreviewSupportTest {
    @Test fun rendersEveryToolbarSyntaxFamilyIncludingTablesAndTasks() {
        val html = MarkdownPreviewSupport.renderedHtml("# titre\n**gras** *italique* ~~barré~~\n- [ ] tâche\n> citation\n`code`\n[lien](https://example.org)\n\n| A | B |\n|---|---|\n| 1 | 2 |\n\n---")
        listOf("<h1>", "<strong>", "<em>", "<del>", "<blockquote>", "<code>", "href=\"https://example.org\"", "<table>", "<hr").forEach { assertTrue("missing $it", html.contains(it)) }
        assertEquals(1, html.count { it == '\uE000' })
    }

    @Test fun previewPreservesExtraBlankLinesAndWhitespaceOnlyBlankLines() {
        val html = MarkdownPreviewSupport.renderedHtml("Premier paragraphe\n \t \n\nDeuxième paragraphe")
        assertTrue(html.contains("<br /><br />"))
    }

    @Test fun previewKeepsOrderedMarkersAndOmitsBulletsForChecklistRows() {
        val html = MarkdownPreviewSupport.renderedHtml("1. Premier\n2. Deuxième\n\n- [ ] tâche")
        assertTrue(html.contains("1.&nbsp;"))
        assertTrue(html.contains("2.&nbsp;"))
        assertTrue(html.contains('\uE100'))
        assertEquals(1, html.count { it == '\uE000' })
        assertTrue(!html.contains("•&nbsp;"))
    }

    @Test fun togglesOnlyTheSelectedDuplicateTaskAndPreservesSource() {
        val source = "préface\n- [ ] même libellé\n- [ ] même libellé\nfin  **inchangé**"
        val expected = "préface\n- [ ] même libellé\n- [x] même libellé\nfin  **inchangé**"
        assertEquals(expected, MarkdownPreviewSupport.toggle(source, 1, true))
    }

    @Test fun ignoresTaskExamplesInFencedCodeAndSupportsNestedChecklists() {
        val source = "```markdown\n- [ ] exemple\n```\n- [ ] racine\n  - [x] imbriquée\n> - [ ] citation"
        assertEquals(3, MarkdownPreviewSupport.tasks(source).size)
        assertEquals("imbriquée", source.substring(MarkdownPreviewSupport.tasks(source)[1].lineStart).substringAfter("] ").substringBefore('\n'))
        assertTrue(MarkdownPreviewSupport.tasks(source)[1].checked)
    }

    @Test fun calculatesChecklistProgressAcrossAllGroups() {
        val tasks = MarkdownPreviewSupport.tasks("- [x] un\n\n```\n- [ ] exemple\n```\n1. [ ] deux\n- [X] trois")
        assertEquals(3, tasks.size)
        assertEquals(2, tasks.count { it.checked })
    }

    @Test fun plainTextCopyOmitsMarkdownMarkers() {
        val text = MarkdownPreviewSupport.plainText("# Titre\n\n**mot** et [lien](https://exemple.fr)\n- [x] fait")
        assertTrue(text.contains("Titre"))
        assertTrue(text.contains("mot"))
        assertTrue(text.contains("lien"))
        assertTrue(text.contains("fait"))
        assertTrue(!text.contains("**") && !text.contains("[x]"))
    }

    @Test fun previewBlocksKeepMarkdownTablesStructuredAndRespectColumnAlignment() {
        val blocks = MarkdownPreviewSupport.previewBlocks("Avant\n\n| Nom | Valeur | Note |\n|:---|:---:|---:|\n| Lune | 12 | OK |\n\nAprès")
        val table = blocks.filterIsInstance<MarkdownPreviewBlock.Table>().single()
        assertEquals(2, table.rows.size)
        assertEquals(listOf("Nom", "Valeur", "Note"), table.rows.first().map { HtmlText.forTest(it.html) })
        assertEquals(listOf("left", "center", "right"), table.rows.first().map { it.alignment })
        assertTrue(blocks.first() is MarkdownPreviewBlock.Text)
        assertTrue(blocks.last() is MarkdownPreviewBlock.Text)
    }

    @Test fun previewKeepsImageNodesBetweenOtherMarkdownBlocksInSourceOrder() {
        val blocks = MarkdownPreviewSupport.previewBlocks("Premier\n\n![Légende](images/123e4567-e89b-12d3-a456-426614174000.jpg)\n\n| A | B |\n|---|---|\n| 1 | 2 |\n\nDernier")
        assertTrue(blocks[0] is MarkdownPreviewBlock.Text)
        val image = blocks.filterIsInstance<MarkdownPreviewBlock.Image>().single()
        val table = blocks.filterIsInstance<MarkdownPreviewBlock.Table>().single()
        assertEquals("Légende", image.alt)
        assertEquals("images/123e4567-e89b-12d3-a456-426614174000.jpg", image.source)
        assertTrue(blocks.indexOf(image) < blocks.indexOf(table))
        assertTrue(blocks.last() is MarkdownPreviewBlock.Text)
    }

    @Test fun plainTextCopyIncludesImageCaptionButNotPrivateFileReference() {
        val text = MarkdownPreviewSupport.plainText("Avant\n\n![Promenade](images/123e4567-e89b-12d3-a456-426614174000.jpg)\n\nAprès")
        assertTrue(text.contains("Promenade"))
        assertTrue(!text.contains("images/"))
        val titled = MarkdownPreviewSupport.plainText("![Légende](images/123e4567-e89b-12d3-a456-426614174000.jpg \"titre technique\")")
        assertTrue(titled.contains("Légende"))
        assertTrue(!titled.contains("images/") && !titled.contains("titre technique"))
    }

    @Test fun onlyStablePrivateRelativeImageReferencesAreAccepted() {
        assertTrue(NoteImageStorage.SAFE_REFERENCE.matches("images/123e4567-e89b-12d3-a456-426614174000.jpg"))
        assertTrue(!NoteImageStorage.SAFE_REFERENCE.matches("../private.jpg"))
        assertTrue(!NoteImageStorage.SAFE_REFERENCE.matches("file:///storage/emulated/0/photo.jpg"))
        assertTrue(!NoteImageStorage.SAFE_REFERENCE.matches("https://example.org/photo.jpg"))
    }

    private object HtmlText {
        fun forTest(value: String) = value.replace(Regex("<[^>]+>"), "").trim()
    }
}
