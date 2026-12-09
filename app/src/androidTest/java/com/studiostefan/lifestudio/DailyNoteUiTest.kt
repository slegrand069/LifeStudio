package com.studiostefan.lifestudio

import android.content.Context
import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import android.text.Spanned
import android.text.style.ClickableSpan
import android.text.style.StrikethroughSpan
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.Modifier
import androidx.room.Room
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.core.designsystem.LifeStudioTheme
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import com.studiostefan.lifestudio.feature.calendar.CalendarScreen
import com.studiostefan.lifestudio.feature.notes.DailyNoteScreen
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileOutputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyNoteUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val date = LocalDate.of(2031, 4, 17)
    private lateinit var db: AppDatabase

    private fun capture(name: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        resolver.query(collection, arrayOf(MediaStore.Images.Media._ID), "${MediaStore.Images.Media.DISPLAY_NAME}=?", arrayOf("$name.png"), null)?.use { cursor ->
            while (cursor.moveToNext()) resolver.delete(android.content.ContentUris.withAppendedId(collection, cursor.getLong(0)), null, null)
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LifeStudio-LIFE03B")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = requireNotNull(resolver.insert(collection, values))
        resolver.openOutputStream(uri)?.use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            ?: error("Impossible d’écrire la capture $name")
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        bitmap.recycle()
    }

    private fun screen(markdown: String) = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        db.calendarDao().upsertNote(DailyNoteEntity(date.toString(), markdown))
        val repo = CalendarRepository(db)
        val vm = CalendarViewModel(repo, repo, SettingsStore(context), DemoRepository(db))
        compose.setContent { LifeStudioTheme(ThemeChoice.LIGHT) { DailyNoteScreen(vm, date, {}) } }
    }

    @After fun closeDatabase() { if (::db.isInitialized) db.close() }

    @Test fun existingNoteStartsInPreviewAndChecklistTapPersistsOnlyItsSourceMarker() {
        val source = "- [ ] même tâche\n- [ ] même tâche\n\nGarder **ce texte**."
        screen(source)
        compose.waitUntil(10_000) { runBlocking { db.calendarDao().note(date.toString()) != null } }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("markdown-preview").assertExists(); true }.getOrDefault(false) }
        capture("life03b-note-preview-final")
        val preview = compose.activity.window.decorView.findViewWithTag<TextView>("daily-note-preview-native")
        val task = (preview.text as Spanned).getSpans(0, preview.text.length, ClickableSpan::class.java).first()
        val taskOffset = (preview.text as Spanned).getSpanStart(task)
        val taskLine = preview.layout.getLineForOffset(taskOffset)
        val x = preview.layout.getPrimaryHorizontal(taskOffset) + 2f
        val y = (preview.layout.getLineTop(taskLine) + preview.layout.getLineBottom(taskLine)) / 2f
        compose.onNodeWithTag("markdown-preview").performTouchInput { click(Offset(x, y)) }
        compose.waitUntil(10_000) { runBlocking { db.calendarDao().note(date.toString())?.markdown != source } }
        compose.waitForIdle()
        capture("life03b-checklist-progress-final")
        assertEquals("- [x] même tâche\n- [ ] même tâche\n\nGarder **ce texte**.", runBlocking { db.calendarDao().note(date.toString())!!.markdown })
    }

    @Test fun editTabAndExplicitSaveCreateNoteWithoutClosingEditor() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val repo = CalendarRepository(db)
        val vm = CalendarViewModel(repo, repo, SettingsStore(context), DemoRepository(db))
        compose.setContent { LifeStudioTheme(ThemeChoice.DARK) { DailyNoteScreen(vm, date, {}) } }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("daily-note-editor").assertExists(); true }.getOrDefault(false) }
        capture("life03b-note-editor-dark-final")
        compose.onNodeWithTag("daily-note-editor").performTextInput("# Recette\nTexte")
        compose.onNodeWithTag("daily-note-editor").assertTextContains("# Recette\nTexte")
        compose.onNodeWithTag("daily-note-save").assertIsEnabled()
        compose.waitForIdle()
        capture("life03b-note-editor-dark-typed")
        compose.onNodeWithTag("daily-note-save").performClick()
        compose.waitUntil(10_000) { runBlocking { db.calendarDao().note(date.toString())?.markdown == "# Recette\nTexte" } }
        assertEquals("# Recette\nTexte", runBlocking { db.calendarDao().note(date.toString())!!.markdown })
    }

    @Test fun toolbarKeepsCursorInsideFormattingMarkersWhenTyping() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val repo = CalendarRepository(db)
        val vm = CalendarViewModel(repo, repo, SettingsStore(context), DemoRepository(db))
        compose.setContent { LifeStudioTheme(ThemeChoice.DARK) { DailyNoteScreen(vm, date, {}) } }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("daily-note-editor").assertExists(); true }.getOrDefault(false) }
        val editor = compose.onNodeWithTag("daily-note-editor")
        editor.performTextInput("mot")
        compose.onNodeWithContentDescription("BOLD").performClick()
        editor.performTextInput("ajout")
        editor.assertTextContains("mot**ajout**")
        capture("life03b1-editor-dark-cursor")
    }

    @Test fun composeEnterContinuesNumberedListAtCursor() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val repo = CalendarRepository(db)
        val vm = CalendarViewModel(repo, repo, SettingsStore(context), DemoRepository(db))
        compose.setContent { LifeStudioTheme(ThemeChoice.LIGHT) { DailyNoteScreen(vm, date, {}) } }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("daily-note-editor").assertExists(); true }.getOrDefault(false) }
        val editor = compose.onNodeWithTag("daily-note-editor")
        editor.performTextInput("1. Premier")
        editor.performTextInput("\n")
        editor.assertTextContains("1. Premier\n2. ")
    }

    @Test fun editorRetainsNativeLongPressSelectionAndPasteActions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val repo = CalendarRepository(db)
        val vm = CalendarViewModel(repo, repo, SettingsStore(context), DemoRepository(db))
        compose.setContent { LifeStudioTheme(ThemeChoice.LIGHT) { DailyNoteScreen(vm, date, {}) } }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("daily-note-editor").assertExists(); true }.getOrDefault(false) }
        val editor = compose.onNodeWithTag("daily-note-editor")
        editor.performTextInput("Copier coller")
        val semantics = editor.fetchSemanticsNode().config.toString()
        assertTrue(semantics.contains("OnLongClick"))
        assertTrue(semantics.contains("SetSelection"))
        assertTrue(semantics.contains("PasteText"))
        editor.performTouchInput { longClick(Offset(50f, 20f)) }
        compose.waitForIdle()
    }

    @Test fun previewShowsOrderedListsAndSeparatedParagraphs() {
        val markdown = "# Une section\n\nPremier paragraphe\n\n\nDeuxième paragraphe\n\n1. Premier\n2. Deuxième\n\n- [x] Terminée\n- [ ] À faire"
        screen(markdown)
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("markdown-preview").assertExists(); true }.getOrDefault(false) }
        compose.waitForIdle()
        val preview = compose.activity.window.decorView.findViewWithTag<TextView>("daily-note-preview-native")
        capture("life03b1-preview-structure-light")
        val rendered = preview.text.toString()
        assertTrue("Rendered text: $rendered", rendered.contains("Premier paragraphe"))
        assertTrue("Rendered text: $rendered", rendered.contains("1."))
        assertTrue("Rendered text: $rendered", rendered.contains("2."))
        assertTrue("Rendered text: $rendered", rendered.contains("Terminée"))
        assertTrue("Rendered text: $rendered", rendered.contains("\n\n"))
        assertTrue("No checked-task strike span: $rendered", (preview.text as Spanned).getSpans(0, preview.text.length, StrikethroughSpan::class.java).isNotEmpty())
    }

    @Test fun dailyCalendarRetainsDateAndFabReviewActionWithoutReviewHeaderIconAt360Dp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val target = LocalDate.of(2026, 12, 9)
        runBlocking { db.calendarDao().upsertNote(DailyNoteEntity(target.toString(), "# Note")) }
        runBlocking { db.calendarDao().upsertDailyReview(DailyReviewEntity(target.toString())) }
        val repo = CalendarRepository(db)
        val vm = CalendarViewModel(repo, repo, SettingsStore(context), DemoRepository(db))
        vm.selectDate(target)
        vm.chooseTab(CalendarTab.DAY)
        compose.setContent {
            Box(Modifier.width(360.dp).fillMaxHeight()) {
                LifeStudioTheme(ThemeChoice.LIGHT) { CalendarScreen(vm, UserPreferences(theme = ThemeChoice.LIGHT), {}) }
            }
        }
        compose.waitUntil(10_000) { vm.notes.value.any { it.date == target.toString() } && vm.dailyReviews.value.any { it.date == target.toString() } }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithContentDescription("Note du jour").assertExists(); true }.getOrDefault(false) }
        compose.onNodeWithText("Mercredi 9 décembre 2026").assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithContentDescription("Modifier le bilan").fetchSemanticsNodes().size)
        capture("life03b1-calendar-day-note-no-review-icon-360")
        compose.onNodeWithContentDescription("Actions").performClick()
        compose.onNodeWithText("Modifier le bilan").assertIsDisplayed()
    }

    @Test fun monthlyNoteIconIsSeparatedFromCenteredDateAndOpensNoteAt360Dp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val target = LocalDate.now()
        runBlocking { db.calendarDao().upsertNote(DailyNoteEntity(target.toString(), "# Note du jour")) }
        val repo = CalendarRepository(db)
        val vm = CalendarViewModel(repo, repo, SettingsStore(context), DemoRepository(db))
        vm.selectDate(target)
        vm.chooseTab(CalendarTab.MONTH)
        val destinations = mutableListOf<String>()
        compose.setContent {
            Box(Modifier.width(360.dp).fillMaxHeight()) {
                LifeStudioTheme(ThemeChoice.LIGHT) { CalendarScreen(vm, UserPreferences(theme = ThemeChoice.LIGHT), destinations::add) }
            }
        }
        compose.waitUntil(10_000) { vm.notes.value.any { it.date == target.toString() } }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithContentDescription("Ouvrir la note").assertExists(); true }.getOrDefault(false) }
        compose.onNodeWithText("Décembre 2026").assertIsDisplayed()
        capture("life03b1-calendar-month-note-360")
        compose.onNodeWithContentDescription("Ouvrir la note").performClick()
        compose.waitUntil(2_000) { destinations.lastOrNull() == "notes" }
    }
}
