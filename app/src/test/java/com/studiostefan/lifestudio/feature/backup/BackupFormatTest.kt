package com.studiostefan.lifestudio.feature.backup

import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupFormatTest {
    private val json=Json{encodeDefaults=true;ignoreUnknownKeys=false;explicitNulls=true}

    @Test fun interchangePayloadPreservesIdsRelationsAndFullEmojiSequences() {
        val source=BackupData(
            families=listOf(FamilyData("family-1","StudioStefan",22,"STUDIOSTEFAN","studio")),
            categories=listOf(CategoryData("cat-1","family-1","PPC",4,true,true,"PPC","ppc","ppc",true,"DURATION","min",false,"NORMAL")),
            categoryValues=listOf(ValueData("value-1","cat-1","⚡⚡","Utilisation partielle",1,"PPC_PARTIAL","partial",true)),
            recentCategories=listOf(RecentData("cat-1",123)),
            events=listOf(EventData("event-1","value-1","Séance","2026-12-11","2026-12-11",null,null,"",null,"MANUAL",null,null,"created","updated","DURATION",270,null,"StudioStefan",null,null)),
            recurrenceRules=emptyList(),occurrenceExceptions=emptyList(),dailyNotes=emptyList(),noteImages=emptyList(),dailyReviews=emptyList(),
            reviewConfiguration=listOf(ReviewConfigData("review-1","cat-1","ACTIVITY",2,true))
        )
        val restored=json.decodeFromString<BackupData>(json.encodeToString(source))
        assertEquals(source,restored)
        assertEquals("⚡⚡",restored.categoryValues.single().emoji)
        assertEquals("cat-1",restored.reviewConfiguration.single().categoryId)
    }

    @Test fun manifestVersionAndCountersArePortableJsonFields() {
        val manifest=BackupManifest("com.studiostefan.lifestudio","1.0","0.6.0",8,"2026-12-11T12:00:00Z","MANUAL",mapOf("data.json" to "a".repeat(64)),BackupCounts(0,0,0,0,0,0))
        assertEquals(manifest,json.decodeFromString<BackupManifest>(json.encodeToString(manifest)))
    }

    @Test fun life07ArchivePayloadWithoutAutomaticFieldsRemainsCompatible() {
        val older = """{"families":[],"categories":[],"categoryValues":[],"recentCategories":[],"events":[],"recurrenceRules":[],"occurrenceExceptions":[],"dailyNotes":[],"noteImages":[],"dailyReviews":[],"reviewConfiguration":[]}"""
        val decoded=json.decodeFromString<BackupData>(older)
        assertEquals(emptyList<AutomaticLocationData>(),decoded.automaticLocations)
        assertEquals(emptyList<WeatherData>(),decoded.consolidatedWeather)
        assertEquals(decoded,json.decodeFromString<BackupData>(json.encodeToString(decoded)))
    }
}
