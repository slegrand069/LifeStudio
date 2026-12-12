package com.studiostefan.lifestudio.feature.automatic

import com.studiostefan.lifestudio.core.data.AutomaticLocationEntity
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomaticDataTest {
    @Test fun astronomyUsesLocalCivilDayAndCalculatesSunAndMoonOffline() {
        val location = AutomaticLocationEntity(
            id = "paris", name = "Paris", latitude = 48.8566, longitude = 2.3522,
            timezone = "Europe/Paris", effectiveFromDate = "2024-01-01"
        )
        val day = AstronomyCalculator.calculate(LocalDate.parse("2024-06-21"), location)
        assertNotNull(day.sunrise)
        assertNotNull(day.sunset)
        assertTrue(day.sunrise!!.atZone(ZoneId.of(location.timezone)).hour in 5..6)
        assertTrue(day.sunset!!.atZone(ZoneId.of(location.timezone)).hour in 21..22)
        assertEquals(LocalDate.parse("2024-06-21"), day.sunrise!!.atZone(ZoneId.of(location.timezone)).toLocalDate())
    }

    @Test fun phaseClassificationExposesAllEightRequiredEmojis() {
        assertEquals(listOf("🌑", "🌒", "🌓", "🌔", "🌕", "🌖", "🌗", "🌘"), AstronomicalDay.PHASE_EMOJIS)
        // The Moon was full on 23 April 2024; local noon in Paris remains in the full-moon sector.
        val paris = AutomaticLocationEntity("paris", "Paris", latitude = 48.8566, longitude = 2.3522, timezone = "Europe/Paris", effectiveFromDate = "2024-01-01")
        val full = AstronomyCalculator.calculate(LocalDate.parse("2024-04-23"), paris)
        assertEquals(4, full.phaseIndex)
        assertTrue(full.illuminationPercent in 95..100)
    }

    @Test fun weatherParsingKeepsUnavailableHistoricalFieldsNull() {
        val json = """{"daily":{"time":["2026-12-11"],"weather_code":[61],"temperature_2m_min":[-1.25],"temperature_2m_max":[4.0],"wind_direction_10m_dominant":[45],"wind_speed_10m_max":[12.5],"wind_gusts_10m_max":[null],"precipitation_sum":[2.1],"sunshine_duration":[3600]}}"""
        val data = OpenMeteoClient.decodeDaily(json, "loc-1", historical = true, consolidated = true).single()
        assertEquals(61, data.weatherCode)
        assertEquals(-1.25, data.temperatureMin!!, 0.0)
        assertEquals(45.0, data.windDirection!!, 0.0)
        assertNull(data.windGustsMax)
        assertNull(data.precipitationProbabilityMax)
        assertNull(data.uvIndexMax)
        assertTrue(data.isHistorical)
        assertTrue(data.isConsolidated)
    }

    @Test fun weatherPresentationMapsWmoAndUnknownValues() {
        assertEquals("🌧️" to "Pluie", WeatherPresentation.condition(63))
        assertEquals("🌡️" to "Météo", WeatherPresentation.condition(999))
        assertEquals("2", WeatherPresentation.number(2.0, 0))
        assertEquals("3,5", WeatherPresentation.number(3.5))
        assertEquals("6h00", WeatherPresentation.duration(21600.0))
        assertEquals("5h30", WeatherPresentation.duration(19800.0))
        assertNull(WeatherPresentation.duration(null))
        assertEquals("SO", WeatherPresentation.windDirection(225.0))
        assertEquals("N", WeatherPresentation.windDirection(359.0))
    }

    @Test fun screenSessionsAreSplitAtLocalMidnightAndRealZeroIsDistinctFromMissing() {
        val zone = ZoneId.of("Europe/Paris")
        val firstDay = LocalDate.parse("2026-12-10")
        val start = firstDay.atTime(23, 30).atZone(zone).toInstant().toEpochMilli()
        val stop = firstDay.plusDays(1).atTime(0, 30).atZone(zone).toInstant().toEpochMilli()
        val split = ScreenTimeCalculator.calculate(
            listOf(start to android.app.usage.UsageEvents.Event.SCREEN_INTERACTIVE, stop to android.app.usage.UsageEvents.Event.SCREEN_NON_INTERACTIVE),
            firstDay, firstDay.plusDays(1), zone, stop
        )
        assertEquals(listOf(30, 30), split.map { it.minutes })

        val off = firstDay.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val knownZero = ScreenTimeCalculator.calculate(
            listOf(off to android.app.usage.UsageEvents.Event.SCREEN_NON_INTERACTIVE), firstDay, firstDay, zone, off
        )
        assertEquals(listOf(0), knownZero.map { it.minutes })
        assertTrue(ScreenTimeCalculator.calculate(emptyList(), firstDay, firstDay, zone, off).isEmpty())
    }
}
