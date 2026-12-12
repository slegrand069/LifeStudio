package com.studiostefan.lifestudio.feature.automatic

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.*
import java.time.Instant
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking

@RunWith(AndroidJUnit4::class)
class AutomaticLocationHistoryTest {
    private lateinit var db:AppDatabase
    private lateinit var repository:AutomaticDataRepository
    private val now="2026-12-12T12:00:00Z"

    @Before fun setup() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        db=Room.inMemoryDatabaseBuilder(context,AppDatabase::class.java).allowMainThreadQueries().build()
        repository=AutomaticDataRepository(db)
    }

    @After fun close(){db.close()}

    @Test fun changingAndReturningToCitiesKeepsEffectiveDateHistoryAndConsolidatedWeather()=runBlocking {
        val dao=db.calendarDao()
        val lyon=AutomaticLocationEntity("lyon-1","Lyon",latitude=45.764,longitude=4.8357,timezone="Europe/Paris",effectiveFromDate="2026-12-08",createdAt=now)
        val venice=AutomaticLocationEntity("venice","Venise",latitude=45.4408,longitude=12.3155,timezone="Europe/Rome",effectiveFromDate="2026-12-10",createdAt=now)
        dao.insertAutomaticLocations(listOf(lyon,venice))
        val consolidated=DailyWeatherEntity("2026-12-11",venice.id,weatherCode=61,temperatureMin=7.0,temperatureMax=12.0,isHistorical=true,isConsolidated=true,fetchedAt=now)
        dao.insertDailyWeather(listOf(consolidated))

        assertEquals(lyon.id,repository.locationForDate(LocalDate.parse("2026-12-09"))!!.id)
        assertEquals(venice.id,repository.locationForDate(LocalDate.parse("2026-12-11"))!!.id)
        assertEquals(consolidated,repository.getWeather(LocalDate.parse("2026-12-11")))
        val neverOpened=LocalDate.parse("2026-12-12")
        assertEquals(venice.id,repository.locationForDate(neverOpened)!!.id)
        val veniceAstronomy=AstronomyCalculator.calculate(LocalDate.parse("2026-12-11"),repository.locationForDate(LocalDate.parse("2026-12-11"))!!)
        val lyonAstronomy=AstronomyCalculator.calculate(LocalDate.parse("2026-12-11"),lyon)
        assertNotEquals(lyonAstronomy.sunrise,veniceAstronomy.sunrise)

        repository.saveLocation(CityResult("Lyon",null,"France",45.764,4.8357,"Europe/Paris"),LocalDate.parse("2026-12-14"))
        assertEquals(venice.id,repository.locationForDate(LocalDate.parse("2026-12-12"))!!.id)
        assertEquals("Lyon",repository.locationForDate(LocalDate.parse("2026-12-14"))!!.name)
        assertEquals(consolidated,dao.weatherForDateAndLocation("2026-12-11",venice.id))
        assertEquals(3,dao.allAutomaticLocations().size)
    }

    @Test fun changingTheFirstCityOnItsSetupDayKeepsItForEarlierDatesAndPreservesHistory()=runBlocking {
        val dao=db.calendarDao()
        val active=AutomaticLocationEntity("active","Lyon",latitude=45.764,longitude=4.8357,timezone="Europe/Paris",effectiveFromDate="2026-12-12",createdAt=now)
        dao.insertAutomaticLocations(listOf(active))
        val firstCityPast=DailyWeatherEntity("2026-12-11",active.id,weatherCode=3,isHistorical=true,isConsolidated=true,fetchedAt=now)
        val forecast=DailyWeatherEntity("2026-12-12",active.id,weatherCode=3,isHistorical=false,isConsolidated=false,fetchedAt=now)
        dao.insertDailyWeather(listOf(firstCityPast,forecast))

        val updated=repository.saveLocation(CityResult("Venise",null,"Italie",45.4408,12.3155,"Europe/Rome"),LocalDate.parse("2026-12-12"))

        assertNotEquals(active.id,updated.id)
        assertEquals("Venise",repository.locationForDate(LocalDate.parse("2026-12-12"))!!.name)
        assertEquals(active.id,repository.locationForDate(LocalDate.parse("2026-12-11"))!!.id)
        assertEquals(active.id,dao.allAutomaticLocations().single{it.id==active.id}.id)
        assertEquals("2026-12-11",dao.allAutomaticLocations().single{it.id==active.id}.effectiveFromDate)
        assertEquals(firstCityPast,dao.weatherForDateAndLocation("2026-12-11",active.id))
        assertNull(dao.weatherForDateAndLocation("2026-12-12",updated.id))
    }
}
