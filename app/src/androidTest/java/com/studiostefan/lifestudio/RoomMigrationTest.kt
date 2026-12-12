package com.studiostefan.lifestudio

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.AppDatabase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomMigrationTest {
    @Test fun v1DataSurvivesTheAdditiveV2Migration() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "life02a-migration.db"
        context.deleteDatabase(name)
        val old = context.openOrCreateDatabase(name, 0, null)
        old.execSQL("CREATE TABLE category_families (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, priority INTEGER NOT NULL)")
        old.execSQL("CREATE TABLE categories (id TEXT NOT NULL PRIMARY KEY, familyId TEXT NOT NULL, name TEXT NOT NULL, priority INTEGER NOT NULL, showWeekly INTEGER NOT NULL, showMonthly INTEGER NOT NULL, FOREIGN KEY(familyId) REFERENCES category_families(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        old.execSQL("CREATE INDEX index_categories_familyId ON categories(familyId)")
        old.execSQL("CREATE TABLE category_values (id TEXT NOT NULL PRIMARY KEY, categoryId TEXT NOT NULL, emoji TEXT NOT NULL, meaning TEXT NOT NULL, priority INTEGER NOT NULL, FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        old.execSQL("CREATE INDEX index_category_values_categoryId ON category_values(categoryId)")
        old.execSQL("CREATE TABLE events (id TEXT NOT NULL PRIMARY KEY, valueId TEXT NOT NULL, title TEXT NOT NULL, startDate TEXT NOT NULL, endDate TEXT NOT NULL, startTime TEXT, endTime TEXT, description TEXT NOT NULL, taskState TEXT, source TEXT NOT NULL, FOREIGN KEY(valueId) REFERENCES category_values(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        old.execSQL("CREATE INDEX index_events_startDate ON events(startDate)")
        old.execSQL("CREATE INDEX index_events_endDate ON events(endDate)")
        old.execSQL("CREATE INDEX index_events_valueId ON events(valueId)")
        old.execSQL("CREATE TABLE daily_notes (date TEXT NOT NULL PRIMARY KEY, markdown TEXT NOT NULL)")
        old.execSQL("INSERT INTO category_families VALUES('family','Vie',0)")
        old.execSQL("INSERT INTO categories VALUES('category','family','Vélo',0,1,1)")
        old.execSQL("INSERT INTO category_values VALUES('value','category','🚴','Vélo',0)")
        old.execSQL("INSERT INTO events VALUES('event','value','Sortie vélo','2026-12-07','2026-12-07',NULL,NULL,'note','TODO','PERSONAL')")
        old.execSQL("INSERT INTO daily_notes VALUES('2026-12-07','note existante')")
        old.version = 1
        old.close()

        val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8,AppDatabase.MIGRATION_8_9)
            .allowMainThreadQueries()
            .build()
        val event = migrated.openHelper.readableDatabase.query("SELECT title,createdAt,updatedAt,numericValue,numericUnit,measurementType,durationMinutes FROM events WHERE id='event'")
        assertTrue(event.moveToFirst())
        assertEquals("Sortie vélo", event.getString(0))
        assertTrue(event.getString(1).isNotBlank())
        assertTrue(event.getString(2).isNotBlank())
        assertTrue(event.isNull(3))
        assertTrue(event.isNull(4))
        assertTrue(event.isNull(5))
        assertTrue(event.isNull(6))
        event.close()
        val newFields = migrated.openHelper.readableDatabase.query("SELECT monthlyDisplayPriority FROM categories WHERE id='category'")
        assertTrue(newFields.moveToFirst())
        assertEquals("NORMAL", newFields.getString(0))
        newFields.close()
        val added = migrated.openHelper.readableDatabase.query("SELECT monthlyPriority,locationText FROM events WHERE id='event'")
        assertTrue(added.moveToFirst())
        assertTrue(added.isNull(0))
        assertTrue(added.isNull(1))
        added.close()
        val reviewColumns = migrated.openHelper.readableDatabase.query("SELECT reviewDate,reviewItemId FROM events WHERE id='event'")
        assertTrue(reviewColumns.moveToFirst())
        assertTrue(reviewColumns.isNull(0))
        assertTrue(reviewColumns.isNull(1))
        reviewColumns.close()
        val reviewTables = migrated.openHelper.readableDatabase.query("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name IN ('daily_reviews','daily_review_config')")
        assertTrue(reviewTables.moveToFirst())
        assertEquals(2, reviewTables.getInt(0))
        reviewTables.close()
        val note = migrated.openHelper.readableDatabase.query("SELECT markdown FROM daily_notes WHERE date='2026-12-07'")
        assertTrue(note.moveToFirst())
        assertEquals("note existante", note.getString(0))
        note.close()
        val noteMetadata = migrated.openHelper.readableDatabase.query("SELECT createdAt,updatedAt FROM daily_notes WHERE date='2026-12-07'")
        assertTrue(noteMetadata.moveToFirst())
        assertTrue(noteMetadata.getString(0).isNotBlank())
        assertTrue(noteMetadata.getString(1).isNotBlank())
        noteMetadata.close()
        val imageTable = migrated.openHelper.readableDatabase.query("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='note_images'")
        assertTrue(imageTable.moveToFirst())
        assertEquals(1, imageTable.getInt(0))
        imageTable.close()
        val automaticTables=migrated.openHelper.readableDatabase.query("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name IN ('automatic_locations','daily_weather')")
        assertTrue(automaticTables.moveToFirst());assertEquals(2,automaticTables.getInt(0));automaticTables.close()
        migrated.close()
        context.deleteDatabase(name)
    }
}
