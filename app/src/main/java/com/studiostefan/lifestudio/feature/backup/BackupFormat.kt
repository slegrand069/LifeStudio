package com.studiostefan.lifestudio.feature.backup

import com.studiostefan.lifestudio.core.data.*
import kotlinx.serialization.Serializable

/** Versioned interchange DTOs. They deliberately do not mirror the SQLite schema or Room columns. */
@Serializable data class BackupManifest(
    val applicationId: String,
    val formatVersion: String = "1.0",
    val appVersion: String,
    val roomSchemaVersion: Int,
    val createdAt: String,
    val backupType: String,
    val files: Map<String, String>,
    val counts: BackupCounts
)
@Serializable data class BackupCounts(
    val events: Int, val recurringSeries: Int, val categories: Int,
    val dailyReviews: Int, val notes: Int, val images: Int
)

@Serializable data class BackupPreferences(
    /** Typed key/value snapshot of portable DataStore preferences; phone-scoped grants are excluded. */
    val values: Map<String, String>
)

@Serializable data class BackupData(
    val families: List<FamilyData>, val categories: List<CategoryData>, val categoryValues: List<ValueData>,
    val recentCategories: List<RecentData>, val events: List<EventData>,
    val recurrenceRules: List<RecurrenceData>, val occurrenceExceptions: List<ExceptionData>,
    val dailyNotes: List<NoteData>, val noteImages: List<ImageData>,
    val dailyReviews: List<ReviewData>, val reviewConfiguration: List<ReviewConfigData>,
    val automaticLocations: List<AutomaticLocationData> = emptyList(),
    val consolidatedWeather: List<WeatherData> = emptyList()
) {
    fun counts() = BackupCounts(events.size, recurrenceRules.size, categories.size, dailyReviews.size, dailyNotes.size, noteImages.size)
    fun toRoom() = RoomBackupSnapshot(
        families.map { CategoryFamilyEntity(it.id,it.name,it.order,it.systemCode,it.seedKey) },
        categories.map { CategoryEntity(it.id,it.familyId,it.name,it.order,it.showWeekly,it.showMonthly,it.systemCode,it.normalizedName,it.seedKey,it.enabled,it.measureType,it.measureUnit,it.measureRequired,it.monthlyDisplayPriority) },
        categoryValues.map { CategoryValueEntity(it.id,it.categoryId,it.emoji,it.meaning,it.order,it.systemCode,it.seedKey,it.enabled) },
        recentCategories.map { CategoryRecentEntity(it.categoryId,it.lastUsedAt) },
        events.map { EventEntity(it.id,it.valueId,it.title,it.startDate,it.endDate,it.startTime,it.endTime,it.description,it.taskState,it.source,it.numericValue,it.numericUnit,it.createdAt,it.updatedAt,it.measurementType,it.durationMinutes,it.monthlyPriority,it.locationText,it.reviewDate,it.reviewItemId) },
        recurrenceRules.map { RecurrenceRuleEntity(it.seriesId,it.frequency,it.interval,it.untilDate,it.anchorDate,it.firstOrdinal) },
        occurrenceExceptions.map { ExceptionData.toRoom(it) },
        dailyNotes.map { DailyNoteEntity(it.date,it.markdown,it.createdAt,it.updatedAt) },
        noteImages.map { NoteImageEntity(it.id,it.relativePath,it.mimeType,it.width,it.height,it.byteSize,it.importedAt,true) },
        dailyReviews.map { DailyReviewEntity(it.date,it.createdAt,it.updatedAt) },
        reviewConfiguration.map { DailyReviewConfigEntity(it.id,it.categoryId,it.section,it.order,it.enabled) },
        automaticLocations.map { AutomaticLocationEntity(it.id,it.name,it.region,it.country,it.latitude,it.longitude,it.timezone,it.effectiveFromDate,it.createdAt) },
        consolidatedWeather.map { DailyWeatherEntity(it.date,it.locationId,it.weatherCode,it.temperatureMin,it.temperatureMax,it.windDirection,it.windSpeedMax,it.windGustsMax,it.precipitationSum,it.precipitationProbabilityMax,it.uvIndexMax,it.sunshineSeconds,true,true,it.fetchedAt) }
    )
    companion object {
        fun fromRoom(s: RoomBackupSnapshot) = BackupData(
            s.families.map { FamilyData(it.id,it.name,it.priority,it.systemCode,it.seedKey) },
            s.categories.map { CategoryData(it.id,it.familyId,it.name,it.priority,it.showWeekly,it.showMonthly,it.systemCode,it.normalizedName,it.seedKey,it.isEnabled,it.measureType,it.measureUnit,it.measureRequired,it.monthlyDisplayPriority) },
            s.values.map { ValueData(it.id,it.categoryId,it.emoji,it.meaning,it.priority,it.systemCode,it.seedKey,it.isEnabled) },
            s.recents.map { RecentData(it.categoryId,it.lastUsedAt) },
            s.events.map { EventData(it.id,it.valueId,it.title,it.startDate,it.endDate,it.startTime,it.endTime,it.description,it.taskState,it.source,it.numericValue,it.numericUnit,it.createdAt,it.updatedAt,it.measurementType,it.durationMinutes,it.monthlyPriority,it.locationText,it.reviewDate,it.reviewItemId) },
            s.rules.map { RecurrenceData(it.seriesEventId,it.frequency,it.interval,it.untilDate,it.anchorDate,it.firstOrdinal) },
            s.exceptions.map { ExceptionData.fromRoom(it) },
            s.notes.map { NoteData(it.date,it.markdown,it.createdAt,it.updatedAt) },
            s.images.filter { it.isCommitted }.map { ImageData(it.id,it.relativePath,it.mimeType,it.width,it.height,it.byteSize,it.importedAt) },
            s.reviews.map { ReviewData(it.date,it.createdAt,it.updatedAt) },
            s.reviewConfiguration.map { ReviewConfigData(it.id,it.categoryId,it.section,it.sortOrder,it.enabled) },
            s.automaticLocations.map { AutomaticLocationData(it.id,it.name,it.region,it.country,it.latitude,it.longitude,it.timezone,it.effectiveFromDate,it.createdAt) },
            s.consolidatedWeather.map { WeatherData(it.date,it.locationId,it.weatherCode,it.temperatureMin,it.temperatureMax,it.windDirection,it.windSpeedMax,it.windGustsMax,it.precipitationSum,it.precipitationProbabilityMax,it.uvIndexMax,it.sunshineSeconds,it.fetchedAt) }
        )
    }
}

@Serializable data class FamilyData(val id:String,val name:String,val order:Int,val systemCode:String?=null,val seedKey:String?=null)
@Serializable data class CategoryData(val id:String,val familyId:String,val name:String,val order:Int,val showWeekly:Boolean,val showMonthly:Boolean,val systemCode:String?=null,val normalizedName:String,val seedKey:String?=null,val enabled:Boolean,val measureType:String?=null,val measureUnit:String?=null,val measureRequired:Boolean=false,val monthlyDisplayPriority:String="NORMAL")
@Serializable data class ValueData(val id:String,val categoryId:String,val emoji:String,val meaning:String,val order:Int,val systemCode:String?=null,val seedKey:String?=null,val enabled:Boolean=true)
@Serializable data class RecentData(val categoryId:String,val lastUsedAt:Long)
@Serializable data class EventData(val id:String,val valueId:String,val title:String,val startDate:String,val endDate:String,val startTime:String?=null,val endTime:String?=null,val description:String="",val taskState:String?=null,val source:String="PERSONAL",val numericValue:String?=null,val numericUnit:String?=null,val createdAt:String,val updatedAt:String,val measurementType:String?=null,val durationMinutes:Int?=null,val monthlyPriority:String?=null,val locationText:String?=null,val reviewDate:String?=null,val reviewItemId:String?=null)
@Serializable data class RecurrenceData(val seriesId:String,val frequency:String,val interval:Int,val untilDate:String?=null,val anchorDate:String,val firstOrdinal:Long=0)
@Serializable data class ExceptionData(val seriesId:String,val ordinal:Long,val kind:String,val overrideMask:Int,val valueId:String?=null,val title:String?=null,val startDate:String?=null,val endDate:String?=null,val startTime:String?=null,val endTime:String?=null,val description:String?=null,val taskState:String?=null,val numericValue:String?=null,val numericUnit:String?=null,val measurementType:String?=null,val durationMinutes:Int?=null,val updatedAt:String,val monthlyPriority:String?=null,val locationText:String?=null) {
    fun toEntity()=OccurrenceExceptionEntity(seriesId,ordinal,kind,overrideMask,valueId,title,startDate,endDate,startTime,endTime,description,taskState,numericValue,numericUnit,measurementType,durationMinutes,updatedAt,monthlyPriority,locationText)
    companion object { fun fromRoom(e:OccurrenceExceptionEntity)=ExceptionData(e.seriesEventId,e.occurrenceOrdinal,e.kind,e.overrideMask,e.valueId,e.title,e.startDate,e.endDate,e.startTime,e.endTime,e.description,e.taskState,e.numericValue,e.numericUnit,e.measurementType,e.durationMinutes,e.updatedAt,e.monthlyPriority,e.locationText); fun toRoom(e:ExceptionData)=e.toEntity() }
}
@Serializable data class NoteData(val date:String,val markdown:String,val createdAt:String,val updatedAt:String)
@Serializable data class ImageData(val id:String,val relativePath:String,val mimeType:String,val width:Int,val height:Int,val byteSize:Long,val importedAt:String)
@Serializable data class ReviewData(val date:String,val createdAt:String,val updatedAt:String)
@Serializable data class ReviewConfigData(val id:String,val categoryId:String,val section:String,val order:Int,val enabled:Boolean)
@Serializable data class AutomaticLocationData(val id:String,val name:String,val region:String?=null,val country:String?=null,val latitude:Double,val longitude:Double,val timezone:String,val effectiveFromDate:String,val createdAt:String)
@Serializable data class WeatherData(val date:String,val locationId:String,val weatherCode:Int?=null,val temperatureMin:Double?=null,val temperatureMax:Double?=null,val windDirection:Double?=null,val windSpeedMax:Double?=null,val windGustsMax:Double?=null,val precipitationSum:Double?=null,val precipitationProbabilityMax:Double?=null,val uvIndexMax:Double?=null,val sunshineSeconds:Double?=null,val fetchedAt:String)

data class RoomBackupSnapshot(
    val families:List<CategoryFamilyEntity>, val categories:List<CategoryEntity>, val values:List<CategoryValueEntity>,
    val recents:List<CategoryRecentEntity>, val events:List<EventEntity>, val rules:List<RecurrenceRuleEntity>,
    val exceptions:List<OccurrenceExceptionEntity>, val notes:List<DailyNoteEntity>, val images:List<NoteImageEntity>,
    val reviews:List<DailyReviewEntity>, val reviewConfiguration:List<DailyReviewConfigEntity>,
    val automaticLocations:List<AutomaticLocationEntity> = emptyList(), val consolidatedWeather:List<DailyWeatherEntity> = emptyList()
)
