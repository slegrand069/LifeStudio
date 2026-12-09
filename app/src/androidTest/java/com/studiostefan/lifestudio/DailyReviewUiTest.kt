package com.studiostefan.lifestudio

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.core.designsystem.LifeStudioTheme
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import com.studiostefan.lifestudio.feature.calendar.DailyReviewScreen
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyReviewUiTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var db: AppDatabase
    private lateinit var viewModel: CalendarViewModel
    private val date = LocalDate.of(2026, 12, 9)

    @Before fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.calendarDao()
        dao.insertFamily(CategoryFamilyEntity("review-ui-family", "Questionnaire test", 0))
        dao.insertCategory(CategoryEntity("review-ui-quality", "review-ui-family", "Qualité de la journée", 0))
        dao.insertValue(CategoryValueEntity("review-ui-good", "review-ui-quality", "😊", "Bonne", 0))
        dao.insertValue(CategoryValueEntity("review-ui-average", "review-ui-quality", "😐", "Moyenne", 1))
        dao.insertDailyReviewConfig(DailyReviewConfigEntity("review-ui-question", "review-ui-quality", "QUESTION", 0))
        dao.insertCategory(CategoryEntity("review-ui-activity", "review-ui-family", "Activité multi-valeur", 1))
        dao.insertValue(CategoryValueEntity("review-ui-activity-first", "review-ui-activity", "🎹", "Piano", 0))
        dao.insertValue(CategoryValueEntity("review-ui-activity-second", "review-ui-activity", "🎧", "Écoute", 1))
        dao.insertDailyReviewConfig(DailyReviewConfigEntity("review-ui-activity-config", "review-ui-activity", "ACTIVITY", 0))
        val repo = CalendarRepository(db)
        viewModel = CalendarViewModel(repo, repo, SettingsStore(context), DemoRepository(db))
        viewModel.beginDailyReview(date)
        compose.setContent {
            LifeStudioTheme(ThemeChoice.LIGHT) {
                DailyReviewScreen(viewModel, onBack = {}, onSettings = {}, onSaved = {})
            }
        }
    }

    @After fun tearDown() { if (::db.isInitialized) db.close() }

    @Test fun selectingAndSavingAReviewAnswerCreatesOneCalendarEvent() {
        compose.waitUntil(10_000) { viewModel.reviewLoading.value.not() }
        compose.onNodeWithTag("reviewOption-review-ui-quality-review-ui-good").performClick()
        compose.onNodeWithTag("dailyReviewSave").performClick()
        compose.waitUntil(10_000) {
            runBlocking { db.calendarDao().dailyReview("2026-12-09") != null }
        }
        val generated = runBlocking { db.calendarDao().reviewEvents("2026-12-09") }
        assertEquals(1, generated.size)
        assertEquals("REVIEW", generated.single().source)
        assertEquals("review-ui-quality", generated.single().reviewItemId)
        assertEquals("review-ui-good", generated.single().valueId)
    }

    @Test fun customMultiValueActivityRequiresAnExplicitSemanticChoice() {
        compose.waitUntil(10_000) { viewModel.reviewLoading.value.not() }
        compose.onNodeWithTag("reviewActivity-review-ui-activity").performClick()
        compose.onNodeWithTag("reviewOption-review-ui-activity-review-ui-activity-second").performClick()
        compose.onNodeWithTag("dailyReviewSave").performClick()
        compose.waitUntil(10_000) {
            runBlocking { db.calendarDao().reviewEvents("2026-12-09").isNotEmpty() }
        }
        val generated = runBlocking { db.calendarDao().reviewEvents("2026-12-09") }
        assertEquals(1, generated.size)
        assertEquals("review-ui-activity-second", generated.single().valueId)
    }
}
