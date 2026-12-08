package com.studiostefan.lifestudio

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecurringEventRepositoryTest {
    @Test fun occurrenceTaskAndMovePersistAcrossDatabaseReopen() { runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "life02b-recurrence-test.db"
        context.deleteDatabase(name)
        var database = AppDatabase.create(context, name)
        var repository = CalendarRepository(database)
        val dao = database.calendarDao()
        dao.insertFamily(CategoryFamilyEntity("family", "Famille", 0))
        dao.insertCategory(CategoryEntity("category", "family", "Catégorie", 0))
        dao.insertValue(CategoryValueEntity("value", "category", "📅", "Événement", 0))
        val root = EventEntity("series", "value", "Voyage", "2026-01-10", "2026-01-12", taskState = "TODO")
        repository.saveSeries(root, RecurrenceRuleEntity("series", "MONTHLY", 1, null, "2026-01-10"), true)
        val february = repository.eventsBetween(LocalDate.parse("2026-02-11"), LocalDate.parse("2026-02-11")).first().single()
        assertEquals("series@1", february.id)
        repository.setTaskState(february, "DONE")
        repository.editSeriesFromOccurrence(february.copy(startDate="2026-02-20", endDate="2026-02-22"), "series", 1,
            RecurrenceEditScope.THIS_OCCURRENCE, "MONTHLY", 1, null, OccurrenceOverride.START_DATE or OccurrenceOverride.END_DATE)
        database.close()

        database = AppDatabase.create(context, name)
        repository = CalendarRepository(database)
        val moved = repository.eventsBetween(LocalDate.parse("2026-02-21"), LocalDate.parse("2026-02-21")).first().single()
        assertEquals("series@1", moved.id)
        assertEquals("2026-02-20", moved.startDate)
        assertEquals("2026-02-22", moved.endDate)
        assertEquals("DONE", moved.taskState)
        assertEquals(1, database.calendarDao().exceptionsForSeries("series").size)
        assertTrue(database.calendarDao().allEvents().any { it.id == "series" })
        database.close()
        context.deleteDatabase(name)
    }
    }

    @Test fun splitAndWholeSeriesUpdateRetainCompatibleExceptions() { runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "life02b-series-split-test.db"
        context.deleteDatabase(name)
        val database = AppDatabase.create(context, name)
        val repository = CalendarRepository(database)
        val dao = database.calendarDao()
        dao.insertFamily(CategoryFamilyEntity("family", "Famille", 0))
        dao.insertCategory(CategoryEntity("category", "family", "Catégorie", 0))
        dao.insertValue(CategoryValueEntity("value", "category", "📅", "Événement", 0))
        val root = EventEntity("series", "value", "Original", "2026-01-01", "2026-01-01")
        val rule = RecurrenceRuleEntity("series", "WEEKLY", 1, null, "2026-01-01")
        repository.saveSeries(root, rule, true)
        val customized = RecurringEventProjector.baseOccurrence(root, rule, 2).copy(title="Personnalisé")
        repository.editSeriesFromOccurrence(customized, "series", 2, RecurrenceEditScope.THIS_OCCURRENCE, "WEEKLY", 1, null, OccurrenceOverride.TITLE)
        val selected = RecurringEventProjector.baseOccurrence(root, rule, 1).copy(title="À partir de cette occurrence")
        repository.editSeriesFromOccurrence(selected, "series", 1, RecurrenceEditScope.THIS_AND_FOLLOWING, "WEEKLY", 1, null)
        val splitId = dao.allEvents().single { it.id != "series" }.id
        assertEquals("2026-01-01", dao.recurrenceRule("series")!!.untilDate)
        assertEquals(1L, dao.recurrenceRule(splitId)!!.firstOrdinal)
        val january = repository.eventsBetween(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-15")).first()
        assertEquals("Original", january.single { it.startDate == "2026-01-01" }.title)
        assertEquals("À partir de cette occurrence", january.single { it.startDate == "2026-01-08" }.title)
        assertEquals("Personnalisé", january.single { it.startDate == "2026-01-15" }.title)
        assertEquals("exception avant mise à jour", 1, dao.exceptionsForSeries(splitId).size)
        val selectedFuture = january.single { it.recurrence?.seriesId == splitId && it.recurrence?.ordinal == 2L }
        repository.editSeriesFromOccurrence(selectedFuture.copy(title="Toute la série"), splitId, 2, RecurrenceEditScope.ENTIRE_SERIES, "WEEKLY", 1, null)
        assertEquals("Personnalisé", dao.exceptionsForSeries(splitId).single().title)
        val afterWholeEdit = repository.eventsBetween(LocalDate.parse("2026-01-15"), LocalDate.parse("2026-01-15")).first().single()
        assertEquals("Personnalisé", afterWholeEdit.title)
        repository.deleteSeriesFrom(splitId, 2)
        assertTrue(repository.eventsBetween(LocalDate.parse("2026-01-15"), LocalDate.parse("2026-01-15")).first().isEmpty())
        repository.deleteSeries("series")
        repository.deleteSeries(splitId)
        assertTrue(dao.allEvents().isEmpty())
        assertTrue(dao.exceptionsForSeries("series").isEmpty())
        assertTrue(dao.exceptionsForSeries(splitId).isEmpty())
        database.close()
        context.deleteDatabase(name)
    } }}
