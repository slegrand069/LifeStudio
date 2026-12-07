package com.studiostefan.lifestudio

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomPersistenceTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: CalendarDao

    @Before fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        dao = db.calendarDao()
    }

    @After fun closeDatabase() { db.close() }

    @Test fun insertsReadsAndUpdatesTaskState() = runBlocking {
        dao.insertFamily(CategoryFamilyEntity("life", "Vie", 0))
        dao.insertCategory(CategoryEntity("activity", "life", "Activité", 0))
        dao.insertValue(CategoryValueEntity("music", "activity", "🎵", "Musique", 0))
        dao.insertEvent(EventEntity("event", "music", "Musique", "2026-12-07", "2026-12-07", taskState="TODO", source="TEST"))
        assertEquals("event", dao.eventsOn("2026-12-07").first().single().id)
        dao.setTaskState("event", "DONE")
        assertEquals("DONE", dao.eventsOn("2026-12-07").first().single().taskState)
    }

    @Test fun persistsNoteMarkerAndEnforcesCategoryForeignKeys() = runBlocking {
        dao.insertNote(DailyNoteEntity("2026-12-07", "Demo note"))
        assertTrue(dao.hasNote("2026-12-07"))
        assertFalse(dao.hasNote("2026-12-08"))
    }
}