package com.studiostefan.lifestudio

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyReviewRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: CalendarRepository

    @Before fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()
        repository = CalendarRepository(db)
        val dao = db.calendarDao()
        dao.insertFamily(CategoryFamilyEntity("family", "Vie", 0))
        dao.insertCategory(CategoryEntity("mood", "family", "Humeur", 0))
        dao.insertValue(CategoryValueEntity("mood-good", "mood", "😊", "Bonne", 0))
        dao.insertValue(CategoryValueEntity("mood-low", "mood", "😕", "Difficile", 1))
        dao.insertDailyReviewConfig(DailyReviewConfigEntity("question-mood", "mood", "QUESTION", 0))
        dao.insertEvent(EventEntity("manual", "mood-good", "Humeur notée au calendrier", "2026-12-09", "2026-12-09", source = "MANUAL"))
    }

    @After fun tearDown() { db.close() }

    @Test fun updatesOnlyOwnedResponsesAndRetainsManualEventsAcrossRepeatedSaves() = runBlocking {
        val date = LocalDate.of(2026, 12, 9)
        repository.saveDailyReview(date, mapOf("mood" to DailyReviewAnswerDraft("mood-low", true)))
        val first = repository.reviewEvents(date).single()
        repository.saveDailyReview(date, mapOf("mood" to DailyReviewAnswerDraft("mood-good", true)))
        val afterUpdate = repository.reviewEvents(date).single()
        assertEquals(first.id, afterUpdate.id)
        assertEquals("mood-good", afterUpdate.valueId)
        assertEquals("Humeur notée au calendrier", db.calendarDao().event("manual")?.title)
        assertEquals(2, db.calendarDao().allEvents().size)

        repository.saveDailyReview(date, emptyMap())
        assertTrue(repository.reviewEvents(date).isEmpty())
        assertNotNull(db.calendarDao().event("manual"))
        assertNotNull(repository.dailyReview(date))
    }

    @Test fun multiValueActivityCannotFallBackToItsFirstSemanticValue() = runBlocking {
        val dao = db.calendarDao()
        dao.insertCategory(CategoryEntity("activity", "family", "Activité", 1))
        dao.insertValue(CategoryValueEntity("activity-first", "activity", "🎹", "Piano", 0))
        dao.insertValue(CategoryValueEntity("activity-second", "activity", "🎧", "Écoute", 1))
        dao.insertDailyReviewConfig(DailyReviewConfigEntity("activity-config", "activity", "ACTIVITY", 0))
        val date = LocalDate.of(2026, 12, 9)

        val failure = runCatching { repository.saveDailyReview(date, mapOf("activity" to DailyReviewAnswerDraft(isSelected = true))) }.exceptionOrNull()
        assertTrue(failure?.message.orEmpty().contains("Choisis une réponse"))

        repository.saveDailyReview(date, mapOf("activity" to DailyReviewAnswerDraft("activity-second", true)))
        assertEquals("activity-second", repository.reviewEvents(date).single().valueId)
    }
}
