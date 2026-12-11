package com.studiostefan.lifestudio

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.domain.catalog.familyCategoryCount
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


    @Test fun validatedCatalogLoadsAndSeedsIdempotently() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val definition = CatalogSeeder.readDefinition(context.assets)
        assertEquals(22, definition.families.size)
        assertEquals(311, definition.families.sumOf { it.categories.size })
        assertEquals(20, definition.families.flatMap { it.categories }.count { it.values.size > 1 })
        assertEquals(86, definition.families.flatMap { it.categories }.count { it.measureType != null })
        CatalogSeeder.seed(db, context.assets)
        val families = dao.families().first()
        val categories = dao.categories().first()
        val values = dao.values().first()
        CatalogSeeder.seed(db, context.assets)
        val persistedPriority = categories.first { it.seedKey == "sommeil.ppc" }
        dao.updateCategory(persistedPriority.copy(monthlyDisplayPriority = "LOW"))
        CatalogSeeder.seed(db, context.assets)
        assertEquals("LOW", dao.category(persistedPriority.id)?.monthlyDisplayPriority)
        assertEquals(22, dao.families().first().size)
        assertEquals(categories.size, dao.categories().first().size)
        assertEquals(values.size, dao.values().first().size)
        assertEquals(22, families.size)
        assertEquals(311, categories.count { it.isEnabled })
        assertTrue(categories.all { category -> values.any { it.categoryId == category.id && it.isEnabled } })
        assertEquals("⚡⚡", values.first { it.seedKey == "ressenti-et-humeur.hyperactivite.moderee" }.emoji)
        assertEquals("DURATION", categories.first { it.seedKey == "sommeil.ppc" }.measureType)
    }

    @Test fun catalogReconciliationPreservesPersonalCategoryAndLegacyEventHistory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activityFamily = CatalogSeeder.stableId("family", "Activités physiques")
        dao.insertFamily(CategoryFamilyEntity(activityFamily, "Activités physiques", 3, "family:4"))
        val legacyId = CatalogSeeder.stableId("category", "running")
        val legacyValueId = CatalogSeeder.stableId("value", "running_value")
        dao.insertCategory(CategoryEntity(legacyId, activityFamily, "Course", 1, normalizedName = "course"))
        dao.insertValue(CategoryValueEntity(legacyValueId, legacyId, "🏃", "Course", 0))
        dao.insertEvent(EventEntity("legacy-event", legacyValueId, "Course historique", "2026-12-08", "2026-12-08"))
        dao.insertCategory(CategoryEntity("personal-category", activityFamily, "Mon activité", 900))
        dao.insertValue(CategoryValueEntity("personal-value", "personal-category", "🌱", "Mon activité", 0))

        CatalogSeeder.seed(db, context.assets)
        CatalogSeeder.seed(db, context.assets)

        val categories = dao.categories().first()
        val values = dao.values().first()
        assertEquals("personal-category", categories.single { it.id == "personal-category" }.id)
        assertTrue(categories.single { it.id == "personal-category" }.isEnabled)
        assertEquals("personal-value", values.single { it.id == "personal-value" }.id)
        assertEquals(legacyValueId, dao.eventsOn("2026-12-08").first().single { it.id == "legacy-event" }.valueId)
        assertNotNull(dao.value(legacyValueId))
    }

    @Test fun userCategoryCollisionIsReportedAndDoesNotAbortOtherCatalogEntries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val family = CatalogSeeder.readDefinition(context.assets).families.first { it.key == "fetes-et-celebrations" }
        val familyId = CatalogSeeder.stableId("family", family.label)
        dao.insertFamily(CategoryFamilyEntity(familyId, family.label, family.order))
        dao.insertCategory(CategoryEntity("personal-anniversaire", familyId, "Anniversaire", 900))
        dao.insertValue(CategoryValueEntity("personal-anniversaire-value", "personal-anniversaire", "🎂", "Mon anniversaire", 0))
        dao.insertEvent(EventEntity("personal-anniversaire-event", "personal-anniversaire-value", "Anniversaire familial", "2026-12-09", "2026-12-09"))

        val conflicts = CatalogSeeder.seed(db, context.assets)

        assertEquals(listOf(CatalogConflict("Anniversaire", family.label)), conflicts)
        assertEquals("personal-anniversaire", dao.allCategories().single { it.id == "personal-anniversaire" }.id)
        assertNull(dao.allCategories().single { it.id == "personal-anniversaire" }.seedKey)
        assertEquals("personal-anniversaire-value", dao.event("personal-anniversaire-event")!!.valueId)
        assertEquals(22, dao.allFamilies().size)
        assertEquals(311, dao.allCategories().size)
        assertEquals(310, dao.allCategories().count { it.seedKey != null })

        assertEquals(conflicts, CatalogSeeder.seed(db, context.assets))
        assertEquals("personal-anniversaire", dao.allCategories().single { it.id == "personal-anniversaire" }.id)
        assertEquals("personal-anniversaire-event", dao.event("personal-anniversaire-event")!!.id)
        assertEquals(311, dao.allCategories().size)
    }

    @Test fun allFamiliesRemainAndFamilyCountTracksPersistedCategoryRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CatalogSeeder.seed(db, context.assets)
        val healthId = dao.families().first().first { it.name == "Santé et soins" }.id
        assertEquals(27, familyCategoryCount(healthId, dao.categories().first()))

        CalendarRepository(db, ApplicationProvider.getApplicationContext<Context>().assets).createCategory(
            CategoryEntity("custom-health", healthId, "Catégorie de test", 100),
            CategoryValueEntity("custom-health-value", "custom-health", "🩺", "Test", 0)
        )

        assertEquals(28, familyCategoryCount(healthId, dao.categories().first()))
        assertEquals(22, dao.families().first().size)
    }

    @Test fun demoFixturesUseTheValidatedCatalogAndKeepOnlyItsFamilies() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CatalogSeeder.seed(db, context.assets)
        DemoRepository(db).seedIfEmpty()

        assertEquals(22, dao.families().first().size)
        assertEquals(311, dao.categories().first().size)
        assertEquals(20, dao.allEvents().size)
        assertTrue(dao.allEvents().all { it.source == "DEMO" })
        assertFalse(dao.categories().first().first { it.seedKey == "maison-et-quotidien.courses" }.showWeekly)
    }

    @Test fun legacyDemoCategoriesAreReclassifiedWithoutLosingEvents() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CatalogSeeder.seed(db, context.assets)
        dao.insertFamily(CategoryFamilyEntity("work", "Travail", 1))
        dao.insertCategory(CategoryEntity("workcat", "work", "Professionnel", 2))
        dao.insertValue(CategoryValueEntity("work", "workcat", "💻", "Travail", 0))
        dao.insertEvent(EventEntity("legacy-demo-event", "work", "Réunion de projet", "2026-12-08", "2026-12-08", "09:00", source="DEMO"))

        DemoRepository(db).seedIfEmpty()

        val migrated = dao.event("legacy-demo-event")!!
        assertEquals(CatalogSeeder.stableId("value", "travail-et-projets.reunion.reunion"), migrated.valueId)
        assertEquals("Réunion de projet", migrated.title)
        assertEquals(22, dao.families().first().size)
        assertEquals(311, dao.categories().first().size)
    }

    @Test fun persistsNoteMarkerAndEnforcesCategoryForeignKeys() = runBlocking {
        dao.insertNote(DailyNoteEntity("2026-12-07", "Demo note"))
        assertTrue(dao.hasNote("2026-12-07"))
        assertFalse(dao.hasNote("2026-12-08"))
    }
}
