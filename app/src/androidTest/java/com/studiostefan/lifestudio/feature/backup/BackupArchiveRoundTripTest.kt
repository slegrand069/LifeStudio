package com.studiostefan.lifestudio.feature.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.feature.notes.NoteImageStorage
import com.studiostefan.lifestudio.feature.automatic.AstronomyCalculator
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupArchiveRoundTripTest {
    private lateinit var context: Context
    private lateinit var personal: AppDatabase
    private lateinit var demo: AppDatabase
    private lateinit var settings: SettingsStore
    private lateinit var storage: NoteImageStorage
    private lateinit var engine: BackupArchiveEngine
    private lateinit var imageFile: File
    private var oldPreferences: Map<String,String> = emptyMap()

    @Before fun setup() = runBlocking {
        context=ApplicationProvider.getApplicationContext()
        personal=Room.inMemoryDatabaseBuilder(context,AppDatabase::class.java).allowMainThreadQueries().build()
        demo=Room.inMemoryDatabaseBuilder(context,AppDatabase::class.java).allowMainThreadQueries().build()
        settings=SettingsStore(context)
        oldPreferences=settings.exportPortable()
        storage=NoteImageStorage(context,false)
        engine=BackupArchiveEngine(context,personal,settings,storage)
        seedPersonal()
        demo.calendarDao().insertFamilies(listOf(CategoryFamilyEntity("demo-family","Demo",0)))
    }

    private suspend fun seedPersonal() {
        val dao=personal.calendarDao();val now=Instant.parse("2026-12-11T12:00:00Z").toString();val date="2026-12-11"
        dao.insertFamilies(listOf(CategoryFamilyEntity("family-test","Famille test",0,"FAMILY_TEST","family-test")))
        dao.insertCategories(listOf(CategoryEntity("category-test","family-test","Catégorie test",3,true,true,"CATEGORY_TEST","categorie test","category-test",true,"DURATION","min",false,"HIGH")))
        dao.insertValues(listOf(CategoryValueEntity("value-test","category-test","🎹","Piano",1,"VALUE_TEST","piano",true)))
        dao.insertRecents(listOf(CategoryRecentEntity("category-test",1234)))
        dao.insertEvents(listOf(EventEntity("event-test","value-test","Événement lié",date,date,"09:00","10:00","description", "TODO","MANUAL","18.5","km",now,now,"DECIMAL",null,"LOW","Studio","$date","category-test")))
        dao.insertEvents(listOf(EventEntity("screen-time-test","value-test","Temps d’écran","2026-12-11","2026-12-11",source="AUTOMATIC_SCREEN_TIME",numericUnit="min",createdAt=now,updatedAt=now,measurementType="DURATION",durationMinutes=95)))
        dao.insertAutomaticLocations(listOf(
            AutomaticLocationEntity("loc-lyon","Lyon","Auvergne-Rhône-Alpes","France",45.7640,4.8357,"Europe/Paris","2026-12-08",now),
            AutomaticLocationEntity("loc-venice","Venise","Vénétie","Italie",45.4408,12.3155,"Europe/Rome","2026-12-10",now),
            AutomaticLocationEntity("loc-lyon-return","Lyon","Auvergne-Rhône-Alpes","France",45.7640,4.8357,"Europe/Paris","2026-12-12",now)
        ))
        dao.insertDailyWeather(listOf(
            DailyWeatherEntity("2026-12-09","loc-lyon",weatherCode=3,temperatureMin=2.0,temperatureMax=8.0,sunshineSeconds=1800.0,isHistorical=true,isConsolidated=true,fetchedAt=now),
            DailyWeatherEntity("2026-12-11","loc-venice",weatherCode=61,temperatureMin=7.0,temperatureMax=12.0,precipitationSum=4.5,sunshineSeconds=900.0,isHistorical=true,isConsolidated=true,fetchedAt=now)
        ))
        dao.insertRules(listOf(RecurrenceRuleEntity("event-test","DAILY",2,"2026-12-31",date,0)))
        dao.insertExceptions(listOf(OccurrenceExceptionEntity("event-test",1,"OVERRIDE",1 shl 1,title="Occurrence personnalisée",updatedAt=now,locationText="Lieu personnalisé")))
        val id=UUID.randomUUID().toString();val path="images/$id.png"
        storage.storageDirectory().mkdirs();imageFile=File(storage.storageDirectory(),"$id.png");imageFile.writeBytes(byteArrayOf(1,2,3,4,5,6,7,8))
        dao.insertNotes(listOf(DailyNoteEntity(date,"Texte\n\n![Photo]($path)",now,now)))
        dao.insertImages(listOf(NoteImageEntity(id,path,"image/png",2,1,imageFile.length(),now,true)))
        dao.insertReviews(listOf(DailyReviewEntity(date,now,now)))
        dao.insertReviewConfigs(listOf(DailyReviewConfigEntity("review-test","category-test","ACTIVITY",4,true)))
    }

    @After fun cleanup() = runBlocking {
        runCatching { settings.restorePortable(oldPreferences) }
        runCatching { imageFile.delete() }
        runCatching { personal.close() };runCatching { demo.close() }
    }

    @Test fun archiveRoundTripPreservesAllPersonalRowsPreferencesAndImageBytesAndExcludesDemo() = runBlocking {
        settings.setAutomaticData(AutomaticDataPreferences(sunEnabled=true,moonEnabled=true,weatherEnabled=true,screenTimeEnabled=true))
        val before=personal.exportSnapshot()
        val beforePrefs=settings.exportPortable()
        val veniceDay=LocalDate.parse("2026-12-11")
        val astronomyBefore=AstronomyCalculator.calculate(veniceDay,before.automaticLocations.single{it.id=="loc-venice"})
        val artifact=engine.create("MANUAL")
        try {
            val retained=context.getExternalFilesDir("life06-audit")!!.apply{mkdirs()}.resolve("LifeStudio_LIFE06_roundtrip_fixture.zip")
            artifact.file.copyTo(retained,true)
            val prepared=engine.validateFile(artifact.file)
            try {
                assertEquals(1,prepared.manifest.formatVersion.substringBefore('.').toInt())
                assertEquals(2,prepared.data.events.size)
                assertEquals("AUTOMATIC_SCREEN_TIME",prepared.data.events.single{it.id=="screen-time-test"}.source)
                assertEquals(95,prepared.data.events.single{it.id=="screen-time-test"}.durationMinutes)
                assertEquals(listOf("2026-12-08","2026-12-10","2026-12-12"),prepared.data.automaticLocations.map{it.effectiveFromDate}.sorted())
                assertEquals(2,prepared.data.consolidatedWeather.size)
                assertEquals("loc-venice",prepared.data.consolidatedWeather.single{it.date=="2026-12-11"}.locationId)
                assertEquals("B:true",prepared.preferences.values["automatic_weather_enabled"])
                assertEquals("B:true",prepared.preferences.values["automatic_screen_time_enabled"])
                assertEquals(1,prepared.data.recurrenceRules.size)
                assertEquals(1,prepared.data.occurrenceExceptions.size)
                assertEquals(1,prepared.data.dailyReviews.size)
                assertEquals(1,prepared.data.dailyNotes.size)
                assertEquals(1,prepared.data.noteImages.size)
                assertFalse(prepared.data.families.any { it.id=="demo-family" })
                assertArrayEquals(imageFile.readBytes(),prepared.imageFiles.getValue(prepared.data.noteImages.single().relativePath.let { "images/${File(it).name}" }).readBytes())
                personal.replaceWith(prepared.data.toRoom())
                settings.restorePortable(prepared.preferences.values)
                assertEquals(before,personal.exportSnapshot())
                assertEquals(beforePrefs,settings.exportPortable())
                assertEquals("Occurrence personnalisée",personal.exportSnapshot().exceptions.single().title)
                val restored=personal.exportSnapshot()
                assertEquals(95,restored.events.single{it.id=="screen-time-test"}.durationMinutes)
                assertEquals("loc-venice",restored.consolidatedWeather.single{it.date=="2026-12-11"}.locationId)
                assertEquals(astronomyBefore,AstronomyCalculator.calculate(veniceDay,restored.automaticLocations.single{it.id=="loc-venice"}))
            } finally { prepared.close() }
        } finally { artifact.file.delete() }
    }

    @Test fun rejectsTamperedArchiveBeforeDatabaseChanges() = runBlocking {
        val before=personal.exportSnapshot();val artifact=engine.create("MANUAL")
        try {
            val corrupt=File(context.cacheDir,"tampered-${UUID.randomUUID()}.zip")
            java.util.zip.ZipInputStream(artifact.file.inputStream()).use { input ->
                java.util.zip.ZipOutputStream(corrupt.outputStream()).use { output ->
                    while(true){val entry=input.nextEntry?:break;val bytes=input.readBytes();output.putNextEntry(java.util.zip.ZipEntry(entry.name));output.write(if(entry.name=="data.json")bytes+byteArrayOf(0) else bytes);output.closeEntry()}
                }
            }
            try { engine.validateFile(corrupt).close();fail("Expected checksum verification to reject tampering") }
            catch(_:IllegalArgumentException) { assertEquals(before,personal.exportSnapshot()) }
            finally { corrupt.delete() }
        } finally { artifact.file.delete() }
    }

    @Test fun completeRestoreCanBeUndoneWithoutChangingTheDemoDatabase() = runBlocking {
        val original=personal.exportSnapshot()
        val originalPreferences=settings.exportPortable()
        val demoBefore=demo.exportSnapshot()
        val artifact=engine.create("MANUAL")
        try {
            val event=personal.calendarDao().allEvents().single()
            personal.calendarDao().updateEvent(event.copy(title="Changement après sauvegarde"))
            settings.setTheme(ThemeChoice.DARK)
            val changed=personal.exportSnapshot()
            val changedPreferences=settings.exportPortable()
            val coordinator=BackupRestoreCoordinator(context,personal,settings,storage,engine)
            val prepared=engine.validateFile(artifact.file)
            try {
                coordinator.restore(prepared)
                assertEquals(original,personal.exportSnapshot())
                assertEquals(originalPreferences,settings.exportPortable())
                assertTrue(coordinator.canUndo())
                assertArrayEquals(imageFile.readBytes(),File(storage.storageDirectory(),imageFile.name).readBytes())
                assertEquals(demoBefore,demo.exportSnapshot())
                coordinator.undo()
                assertEquals(changed,personal.exportSnapshot())
                assertEquals(changedPreferences,settings.exportPortable())
                assertFalse(coordinator.canUndo())
                assertEquals(demoBefore,demo.exportSnapshot())
            } finally { prepared.close() }
        } finally { artifact.file.delete() }
    }
}
