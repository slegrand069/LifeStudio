package com.studiostefan.lifestudio

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyReviewConfigurationTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: CalendarRepository

    @Before fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()
        repository = CalendarRepository(db)
        val dao = db.calendarDao()
        dao.insertFamily(CategoryFamilyEntity("family", "Référentiel", 0))
        requiredSeedKeys.forEachIndexed { index, key ->
            val id = "category-$index"
            dao.insertCategory(CategoryEntity(id, "family", key.substringAfter('.'), index, seedKey = key))
        }
    }

    @After fun tearDown() { db.close() }

    @Test fun initializesAllConfiguredCategoriesExactlyOnceFromExistingSeedKeys() = runBlocking {
        repository.ensureDailyReviewConfiguration()
        repository.ensureDailyReviewConfiguration()
        val config = db.calendarDao().allDailyReviewConfig()
        assertEquals(16, config.size)
        assertEquals(4, config.count { it.section == "QUESTION" })
        assertEquals(12, config.count { it.section == "ACTIVITY" })
        assertEquals(16, config.map { it.categoryId }.distinct().size)
    }

    companion object {
        private val requiredSeedKeys = listOf(
            "ressenti-et-humeur.qualite-de-la-journee", "ressenti-et-humeur.humeur", "ressenti-et-humeur.forme-physique", "sommeil.qualite-du-sommeil",
            "activites-physiques.marche", "activites-physiques.velo", "activites-physiques.natation", "travail-et-projets.travail", "travail-et-projets.teletravail",
            "culture-et-divertissement.piano", "culture-et-divertissement.lecture", "culture-et-divertissement.cinema", "alimentation.the", "alimentation.restaurant",
            "soins-personnels.coiffeur", "loisirs-creatifs.coloriage"
        )
    }
}
