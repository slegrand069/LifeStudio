package com.studiostefan.lifestudio.core.data

import android.content.Context
import android.content.res.AssetManager
import androidx.room.*
import androidx.room.migration.Migration
import java.time.LocalDate
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Entity(tableName="category_families", indices=[Index(value=["systemCode"],unique=true)])
data class CategoryFamilyEntity(@PrimaryKey val id:String,val name:String,val priority:Int,val systemCode:String?=null,val seedKey:String?=null)
@Entity(tableName="categories",foreignKeys=[ForeignKey(entity=CategoryFamilyEntity::class,parentColumns=["id"],childColumns=["familyId"],onDelete=ForeignKey.RESTRICT)],indices=[Index("familyId"),Index(value=["familyId","normalizedName"],unique=true),Index(value=["systemCode"],unique=true)])
data class CategoryEntity(@PrimaryKey val id:String,val familyId:String,val name:String,val priority:Int,val showWeekly:Boolean=true,val showMonthly:Boolean=true,val systemCode:String?=null,val normalizedName:String=CanonicalNames.of(name),val seedKey:String?=null,@ColumnInfo(defaultValue="1") val isEnabled:Boolean=true,val measureType:String?=null,val measureUnit:String?=null,@ColumnInfo(defaultValue="0") val measureRequired:Boolean=false,@ColumnInfo(defaultValue="'NORMAL'") val monthlyDisplayPriority:String="NORMAL") {
 init { require(monthlyDisplayPriority in setOf("HIGH","NORMAL","LOW")) }
}
@Entity(tableName="category_values",foreignKeys=[ForeignKey(entity=CategoryEntity::class,parentColumns=["id"],childColumns=["categoryId"],onDelete=ForeignKey.RESTRICT)],indices=[Index("categoryId"),Index(value=["systemCode"],unique=true)])
data class CategoryValueEntity(@PrimaryKey val id:String,val categoryId:String,val emoji:String,val meaning:String,val priority:Int,val systemCode:String?=null,val seedKey:String?=null,@ColumnInfo(defaultValue="1") val isEnabled:Boolean=true)
@Entity(tableName="category_recents",foreignKeys=[ForeignKey(entity=CategoryEntity::class,parentColumns=["id"],childColumns=["categoryId"],onDelete=ForeignKey.CASCADE)],indices=[Index("lastUsedAt")])
data class CategoryRecentEntity(@PrimaryKey val categoryId:String,val lastUsedAt:Long)
data class RecurrenceRef(val seriesId:String,val ordinal:Long,val customized:Boolean,val frequency:String,val interval:Int,val untilDate:String?,val anchorDate:String,val firstOrdinal:Long,val isSeries:Boolean=false)

@Entity(tableName="events",indices=[Index("startDate"),Index("endDate"),Index("valueId"),Index(value=["reviewDate","reviewItemId"],unique=true)],foreignKeys=[ForeignKey(entity=CategoryValueEntity::class,parentColumns=["id"],childColumns=["valueId"],onDelete=ForeignKey.RESTRICT)])
data class EventEntity(@PrimaryKey val id:String,val valueId:String,val title:String,val startDate:String,val endDate:String,val startTime:String?=null,val endTime:String?=null,val description:String="",val taskState:String?=null,val source:String="PERSONAL",val numericValue:String?=null,val numericUnit:String?=null,val createdAt:String=Instant.now().toString(),val updatedAt:String=Instant.now().toString(),val measurementType:String?=null,val durationMinutes:Int?=null,val monthlyPriority:String?=null,val locationText:String?=null,val reviewDate:String?=null,val reviewItemId:String?=null){
 @field:Ignore var recurrence:RecurrenceRef?=null
 init { require(durationMinutes == null || durationMinutes >= 0); require(durationMinutes == null || numericValue == null); require(measurementType != "DURATION" || numericValue == null); require(monthlyPriority == null || monthlyPriority in setOf("HIGH","NORMAL","LOW")) }
}
@Entity(tableName="recurrence_rules",foreignKeys=[ForeignKey(entity=EventEntity::class,parentColumns=["id"],childColumns=["seriesEventId"],onDelete=ForeignKey.CASCADE)])
data class RecurrenceRuleEntity(@PrimaryKey val seriesEventId:String,val frequency:String,val interval:Int,val untilDate:String?=null,val anchorDate:String,val firstOrdinal:Long=0)

@Entity(tableName="occurrence_exceptions",primaryKeys=["seriesEventId","occurrenceOrdinal"],foreignKeys=[ForeignKey(entity=RecurrenceRuleEntity::class,parentColumns=["seriesEventId"],childColumns=["seriesEventId"],onDelete=ForeignKey.CASCADE)],indices=[Index("seriesEventId")])
data class OccurrenceExceptionEntity(
 val seriesEventId:String,val occurrenceOrdinal:Long,val kind:String,val overrideMask:Int=0,
 val valueId:String?=null,val title:String?=null,val startDate:String?=null,val endDate:String?=null,
 val startTime:String?=null,val endTime:String?=null,val description:String?=null,val taskState:String?=null,
 val numericValue:String?=null,val numericUnit:String?=null,val measurementType:String?=null,val durationMinutes:Int?=null,
 val updatedAt:String=Instant.now().toString(),
 val monthlyPriority:String?=null,val locationText:String?=null
)

@Entity(tableName="daily_notes") data class DailyNoteEntity(@PrimaryKey val date:String,val markdown:String,@ColumnInfo(defaultValue="''") val createdAt:String=Instant.now().toString(),@ColumnInfo(defaultValue="''") val updatedAt:String=Instant.now().toString())
@Entity(tableName="note_images", indices=[Index(value=["relativePath"], unique=true)])
data class NoteImageEntity(
 @PrimaryKey val id:String,
 val relativePath:String,
 val mimeType:String,
 val width:Int,
 val height:Int,
 val byteSize:Long,
 val importedAt:String=Instant.now().toString(),
 @ColumnInfo(defaultValue="0") val isCommitted:Boolean=false
)
@Entity(tableName="daily_reviews") data class DailyReviewEntity(@PrimaryKey val date:String,val createdAt:String=Instant.now().toString(),val updatedAt:String=Instant.now().toString())
@Entity(tableName="daily_review_config",foreignKeys=[ForeignKey(entity=CategoryEntity::class,parentColumns=["id"],childColumns=["categoryId"],onDelete=ForeignKey.RESTRICT)],indices=[Index(value=["categoryId"],unique=true),Index(value=["section","sortOrder"])])
data class DailyReviewConfigEntity(@PrimaryKey val id:String,val categoryId:String,val section:String,val sortOrder:Int,val enabled:Boolean=true)

@Entity(tableName="automatic_locations", indices=[Index(value=["effectiveFromDate"],unique=true)])
data class AutomaticLocationEntity(@PrimaryKey val id:String,val name:String,val region:String?=null,val country:String?=null,val latitude:Double,val longitude:Double,val timezone:String,val effectiveFromDate:String,val createdAt:String=Instant.now().toString())
@Entity(tableName="daily_weather",primaryKeys=["date","locationId"],foreignKeys=[ForeignKey(entity=AutomaticLocationEntity::class,parentColumns=["id"],childColumns=["locationId"],onDelete=ForeignKey.CASCADE)],indices=[Index("locationId"),Index("date")])
data class DailyWeatherEntity(val date:String,val locationId:String,val weatherCode:Int?=null,val temperatureMin:Double?=null,val temperatureMax:Double?=null,val windDirection:Double?=null,val windSpeedMax:Double?=null,val windGustsMax:Double?=null,val precipitationSum:Double?=null,val precipitationProbabilityMax:Double?=null,val uvIndexMax:Double?=null,val sunshineSeconds:Double?=null,val isHistorical:Boolean=false,val isConsolidated:Boolean=false,val fetchedAt:String=Instant.now().toString())

@Dao interface CalendarDao {
 @Query("SELECT * FROM events WHERE startDate <= :date AND endDate >= :date ORDER BY startTime IS NOT NULL,startTime,title") fun eventsOn(date:String):Flow<List<EventEntity>>
 @Query("SELECT * FROM events WHERE startDate <= :end AND endDate >= :start ORDER BY startDate,startTime,title") fun eventsBetween(start:String,end:String):Flow<List<EventEntity>>
 @Query("SELECT * FROM category_values ORDER BY priority,meaning") fun values():Flow<List<CategoryValueEntity>>
 @Query("SELECT * FROM categories ORDER BY priority,name") fun categories():Flow<List<CategoryEntity>>
 @Query("SELECT * FROM category_families ORDER BY priority,name") fun families():Flow<List<CategoryFamilyEntity>>
 @Query("SELECT * FROM category_families") suspend fun allFamilies():List<CategoryFamilyEntity>
 @Query("SELECT * FROM category_recents") suspend fun allRecents():List<CategoryRecentEntity>
 @Query("SELECT * FROM categories") suspend fun allCategories():List<CategoryEntity>
 @Query("SELECT * FROM categories WHERE id=:id LIMIT 1") suspend fun category(id:String):CategoryEntity?
 @Query("SELECT * FROM category_values") suspend fun allValues():List<CategoryValueEntity>
 @Query("SELECT * FROM category_recents ORDER BY lastUsedAt DESC LIMIT 12") fun recents():Flow<List<CategoryRecentEntity>>
 @Query("SELECT * FROM events WHERE id=:id LIMIT 1") suspend fun event(id:String):EventEntity?
 @Query("SELECT * FROM daily_notes WHERE date=:date LIMIT 1") suspend fun note(date:String):DailyNoteEntity?
 @Query("SELECT * FROM daily_reviews WHERE date=:date LIMIT 1") suspend fun dailyReview(date:String):DailyReviewEntity?
 @Query("SELECT * FROM daily_reviews ORDER BY date") fun dailyReviews():Flow<List<DailyReviewEntity>>
 @Query("SELECT * FROM automatic_locations ORDER BY effectiveFromDate") fun automaticLocations():Flow<List<AutomaticLocationEntity>>
 @Query("SELECT * FROM automatic_locations ORDER BY effectiveFromDate") suspend fun allAutomaticLocations():List<AutomaticLocationEntity>
 @Query("SELECT * FROM automatic_locations WHERE effectiveFromDate<=:date ORDER BY effectiveFromDate DESC LIMIT 1") suspend fun locationForDate(date:String):AutomaticLocationEntity?
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertAutomaticLocation(value:AutomaticLocationEntity)
 @Query("UPDATE automatic_locations SET name=:name,region=:region,country=:country,latitude=:latitude,longitude=:longitude,timezone=:timezone WHERE effectiveFromDate=:effectiveFromDate") suspend fun updateLocationForEffectiveDate(effectiveFromDate:String,name:String,region:String?,country:String?,latitude:Double,longitude:Double,timezone:String):Int
 @Query("UPDATE automatic_locations SET effectiveFromDate=:newDate WHERE id=:id") suspend fun moveLocationEffectiveDate(id:String,newDate:String):Int
 @Upsert suspend fun upsertDailyWeather(value:DailyWeatherEntity)
 @Query("SELECT * FROM daily_weather WHERE date=:date ORDER BY isConsolidated DESC,fetchedAt DESC LIMIT 1") suspend fun weatherForDate(date:String):DailyWeatherEntity?
 @Query("SELECT * FROM daily_weather WHERE date=:date ORDER BY isConsolidated DESC,fetchedAt DESC LIMIT 1") fun observeWeatherForDate(date:String):Flow<DailyWeatherEntity?>
 @Query("SELECT * FROM daily_weather WHERE date=:date AND locationId=:locationId LIMIT 1") suspend fun weatherForDateAndLocation(date:String,locationId:String):DailyWeatherEntity?
 @Query("SELECT * FROM daily_weather WHERE date=:date AND locationId=:locationId LIMIT 1") fun observeWeatherForDateAndLocation(date:String,locationId:String):Flow<DailyWeatherEntity?>
 @Query("SELECT * FROM daily_weather WHERE date<=:date AND date>=:fromDate ORDER BY date") suspend fun weatherBetween(fromDate:String,date:String):List<DailyWeatherEntity>
 @Query("SELECT * FROM daily_weather WHERE isConsolidated=1 ORDER BY date") suspend fun consolidatedWeather():List<DailyWeatherEntity>
 @Query("SELECT * FROM daily_weather WHERE locationId=:locationId AND date>=:fromDate AND isConsolidated=0") suspend fun forecastWeatherForLocation(locationId:String,fromDate:String):List<DailyWeatherEntity>
 @Query("DELETE FROM daily_weather WHERE date=:date AND locationId=:locationId AND isConsolidated=0") suspend fun deleteForecastWeather(date:String,locationId:String)
 @Query("DELETE FROM daily_weather") suspend fun deleteAllWeather()
 @Query("DELETE FROM automatic_locations") suspend fun deleteAllAutomaticLocations()
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertAutomaticLocations(values:List<AutomaticLocationEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertDailyWeather(values:List<DailyWeatherEntity>)
 @Query("SELECT * FROM events WHERE source='AUTOMATIC_SCREEN_TIME' AND startDate=:date LIMIT 1") suspend fun screenTimeEvent(date:String):EventEntity?
 @Query("SELECT * FROM events WHERE source='AUTOMATIC_SCREEN_TIME' AND startDate<=:endDate AND startDate>=:startDate ORDER BY startDate") suspend fun screenTimeEvents(startDate:String,endDate:String):List<EventEntity>
 @Query("SELECT * FROM events WHERE source='AUTOMATIC_SCREEN_TIME'") suspend fun allScreenTimeEvents():List<EventEntity>
 @Query("SELECT * FROM events WHERE source='AUTOMATIC_SCREEN_TIME' ORDER BY updatedAt DESC LIMIT 1") fun observeLatestScreenTimeEvent():Flow<EventEntity?>
 @Query("SELECT * FROM daily_review_config ORDER BY section,sortOrder") fun dailyReviewConfig():Flow<List<DailyReviewConfigEntity>>
 @Query("SELECT * FROM daily_review_config ORDER BY section,sortOrder") suspend fun allDailyReviewConfig():List<DailyReviewConfigEntity>
 @Query("SELECT * FROM events WHERE reviewDate=:date") suspend fun reviewEvents(date:String):List<EventEntity>
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertDailyReview(value:DailyReviewEntity)
 @Update suspend fun updateDailyReview(value:DailyReviewEntity):Int
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertDailyReviewConfig(value:DailyReviewConfigEntity):Long
 @Update suspend fun updateDailyReviewConfig(value:DailyReviewConfigEntity):Int
 @Query("DELETE FROM daily_review_config WHERE id=:id") suspend fun deleteDailyReviewConfig(id:String)
 @Query("SELECT COUNT(*) FROM daily_reviews WHERE date=:date") suspend fun dailyReviewCount(date:String):Int
 @Upsert suspend fun upsertDailyReview(value:DailyReviewEntity)
 @Upsert suspend fun upsertDailyReviewConfig(value:DailyReviewConfigEntity)
 @Query("SELECT EXISTS(SELECT 1 FROM daily_notes WHERE date=:date)") suspend fun hasNote(date:String):Boolean
 @Query("SELECT * FROM daily_notes") fun allNotes():Flow<List<DailyNoteEntity>>
 @Query("SELECT * FROM daily_notes") suspend fun allNotesSnapshot():List<DailyNoteEntity>
 @Query("SELECT * FROM note_images") suspend fun noteImages():List<NoteImageEntity>
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertNoteImages(values:List<NoteImageEntity>)
 @Query("DELETE FROM note_images WHERE id=:id") suspend fun deleteNoteImage(id:String)
 @Query("DELETE FROM note_images") suspend fun deleteAllNoteImages()
 @Query("UPDATE note_images SET isCommitted=1 WHERE id IN (:ids)") suspend fun commitNoteImages(ids:List<String>)
 @Upsert suspend fun upsertNote(value:DailyNoteEntity)
 @Query("DELETE FROM daily_notes WHERE date=:date") suspend fun deleteNote(date:String)
 @Query("UPDATE events SET taskState=:state,updatedAt=:updatedAt WHERE id=:id") suspend fun setTaskState(id:String,state:String?,updatedAt:String=Instant.now().toString())
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertFamily(value:CategoryFamilyEntity)
 @Update suspend fun updateFamily(value:CategoryFamilyEntity):Int
 @Update suspend fun updateCategory(value:CategoryEntity):Int
 @Update suspend fun updateValue(value:CategoryValueEntity):Int
 @Query("SELECT COUNT(*) FROM events WHERE valueId=:valueId") suspend fun eventCountForValue(valueId:String):Int
 @Query("DELETE FROM category_values WHERE id=:id") suspend fun deleteValue(id:String)
 @Query("DELETE FROM categories WHERE id=:id") suspend fun deleteCategory(id:String)
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertCategory(value:CategoryEntity):Long
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertValue(value:CategoryValueEntity):Long
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertEvent(value:EventEntity)
 @Upsert suspend fun upsertEvent(value:EventEntity)
 @Update suspend fun updateEvent(value:EventEntity):Int
 @Delete suspend fun deleteEvent(value:EventEntity)
 @Query("DELETE FROM events WHERE reviewDate=:date AND reviewItemId=:itemId") suspend fun deleteReviewEvent(date:String,itemId:String)
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertNote(value:DailyNoteEntity)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsertRecent(value:CategoryRecentEntity)
 @Query("SELECT COUNT(*) FROM events") suspend fun eventCount():Int
 @Query("SELECT COUNT(*) FROM categories WHERE familyId=:familyId AND normalizedName=:normalized") suspend fun categoryNameCount(familyId:String,normalized:String):Int
 @Query("SELECT * FROM category_values WHERE id=:id LIMIT 1") suspend fun value(id:String):CategoryValueEntity?
 @Query("SELECT * FROM events") suspend fun allEvents():List<EventEntity>
 @Query("SELECT * FROM events") fun observeAllEvents():Flow<List<EventEntity>>
 @Query("SELECT * FROM recurrence_rules") fun observeRecurrenceRules():Flow<List<RecurrenceRuleEntity>>
 @Query("SELECT * FROM occurrence_exceptions") fun observeOccurrenceExceptions():Flow<List<OccurrenceExceptionEntity>>
 @Query("SELECT * FROM occurrence_exceptions WHERE seriesEventId=:seriesId") suspend fun exceptionsForSeries(seriesId:String):List<OccurrenceExceptionEntity>
 @Query("SELECT * FROM recurrence_rules") suspend fun allRecurrenceRules():List<RecurrenceRuleEntity>
 @Query("SELECT * FROM occurrence_exceptions") suspend fun allOccurrenceExceptions():List<OccurrenceExceptionEntity>
 @Query("SELECT * FROM daily_reviews") suspend fun allDailyReviews():List<DailyReviewEntity>
 @Query("SELECT * FROM recurrence_rules WHERE seriesEventId=:seriesId LIMIT 1") suspend fun recurrenceRule(seriesId:String):RecurrenceRuleEntity?
 @Upsert suspend fun upsertRecurrenceRule(value:RecurrenceRuleEntity)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsertOccurrenceException(value:OccurrenceExceptionEntity)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertFamilies(values:List<CategoryFamilyEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertCategories(values:List<CategoryEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertValues(values:List<CategoryValueEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertRecents(values:List<CategoryRecentEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertEvents(values:List<EventEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertRules(values:List<RecurrenceRuleEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertExceptions(values:List<OccurrenceExceptionEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertNotes(values:List<DailyNoteEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertImages(values:List<NoteImageEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertReviews(values:List<DailyReviewEntity>)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertReviewConfigs(values:List<DailyReviewConfigEntity>)
 @Query("DELETE FROM occurrence_exceptions") suspend fun deleteAllExceptions()
 @Query("DELETE FROM recurrence_rules") suspend fun deleteAllRules()
 @Query("DELETE FROM events") suspend fun deleteAllEvents()
 @Query("DELETE FROM daily_review_config") suspend fun deleteAllReviewConfigs()
 @Query("DELETE FROM daily_reviews") suspend fun deleteAllReviews()
 @Query("DELETE FROM daily_notes") suspend fun deleteAllNotes()
 @Query("DELETE FROM note_images") suspend fun deleteAllImages()
 @Query("DELETE FROM category_recents") suspend fun deleteAllRecents()
 @Query("DELETE FROM category_values") suspend fun deleteAllValues()
 @Query("DELETE FROM categories") suspend fun deleteAllCategories()
 @Query("DELETE FROM category_families") suspend fun deleteAllFamilies()
 @Query("DELETE FROM occurrence_exceptions WHERE seriesEventId=:seriesId AND occurrenceOrdinal=:ordinal") suspend fun deleteOccurrenceException(seriesId:String,ordinal:Long)
 @Query("DELETE FROM occurrence_exceptions WHERE seriesEventId=:seriesId AND occurrenceOrdinal>=:ordinal") suspend fun deleteExceptionsFrom(seriesId:String,ordinal:Long)
 @Query("DELETE FROM occurrence_exceptions WHERE seriesEventId=:seriesId") suspend fun deleteExceptionsForSeries(seriesId:String)
 @Query("DELETE FROM category_families WHERE id=:id") suspend fun deleteFamily(id:String)
 @Transaction suspend fun insertCategoryWithValue(c:CategoryEntity,v:CategoryValueEntity){require(insertCategory(c)!=-1L){"Une catégorie de ce nom existe déjà dans cette famille."};require(insertValue(v)!=-1L){"La valeur de catégorie existe déjà."}}
}

@Database(entities=[CategoryFamilyEntity::class,CategoryEntity::class,CategoryValueEntity::class,CategoryRecentEntity::class,EventEntity::class,RecurrenceRuleEntity::class,OccurrenceExceptionEntity::class,DailyNoteEntity::class,NoteImageEntity::class,DailyReviewEntity::class,DailyReviewConfigEntity::class,AutomaticLocationEntity::class,DailyWeatherEntity::class],version=9,exportSchema=true)
abstract class AppDatabase:RoomDatabase(){
 abstract fun calendarDao():CalendarDao
 companion object {
  val MIGRATION_1_2=object:Migration(1,2){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
   db.execSQL("ALTER TABLE category_families ADD COLUMN systemCode TEXT")
   db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_category_families_systemCode ON category_families(systemCode)")
   db.execSQL("ALTER TABLE categories ADD COLUMN systemCode TEXT")
   db.execSQL("ALTER TABLE categories ADD COLUMN normalizedName TEXT NOT NULL DEFAULT ''")
   db.execSQL("UPDATE categories SET normalizedName=lower(trim(name)) WHERE normalizedName=''")
   db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_familyId_normalizedName ON categories(familyId,normalizedName)")
   db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_systemCode ON categories(systemCode)")
   db.execSQL("ALTER TABLE category_values ADD COLUMN systemCode TEXT")
   db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_category_values_systemCode ON category_values(systemCode)")
   db.execSQL("CREATE TABLE IF NOT EXISTS category_recents (categoryId TEXT NOT NULL PRIMARY KEY,lastUsedAt INTEGER NOT NULL,FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
   db.execSQL("CREATE INDEX IF NOT EXISTS index_category_recents_lastUsedAt ON category_recents(lastUsedAt)")
   db.execSQL("ALTER TABLE events ADD COLUMN numericValue TEXT");db.execSQL("ALTER TABLE events ADD COLUMN numericUnit TEXT")
   db.execSQL("ALTER TABLE events ADD COLUMN createdAt TEXT NOT NULL DEFAULT ''");db.execSQL("ALTER TABLE events ADD COLUMN updatedAt TEXT NOT NULL DEFAULT ''")
   val now=Instant.now().toString().replace("'","''");db.execSQL("UPDATE events SET createdAt='$now',updatedAt='$now' WHERE createdAt='' OR updatedAt=''")
  }}
  val MIGRATION_2_3=object:Migration(2,3){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
   db.execSQL("ALTER TABLE category_families ADD COLUMN seedKey TEXT")
   db.execSQL("ALTER TABLE categories ADD COLUMN seedKey TEXT")
   db.execSQL("ALTER TABLE categories ADD COLUMN isEnabled INTEGER NOT NULL DEFAULT 1")
   db.execSQL("ALTER TABLE categories ADD COLUMN measureType TEXT")
   db.execSQL("ALTER TABLE categories ADD COLUMN measureUnit TEXT")
   db.execSQL("ALTER TABLE categories ADD COLUMN measureRequired INTEGER NOT NULL DEFAULT 0")
   db.execSQL("ALTER TABLE category_values ADD COLUMN seedKey TEXT")
   db.execSQL("ALTER TABLE category_values ADD COLUMN isEnabled INTEGER NOT NULL DEFAULT 1")
   db.execSQL("ALTER TABLE events ADD COLUMN measurementType TEXT")
   db.execSQL("ALTER TABLE events ADD COLUMN durationMinutes INTEGER")
  }}
  val MIGRATION_3_4=object:Migration(3,4){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
   db.execSQL("CREATE TABLE IF NOT EXISTS recurrence_rules (seriesEventId TEXT NOT NULL PRIMARY KEY,frequency TEXT NOT NULL,`interval` INTEGER NOT NULL,untilDate TEXT,anchorDate TEXT NOT NULL,firstOrdinal INTEGER NOT NULL,FOREIGN KEY(seriesEventId) REFERENCES events(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
   db.execSQL("CREATE TABLE IF NOT EXISTS occurrence_exceptions (seriesEventId TEXT NOT NULL,occurrenceOrdinal INTEGER NOT NULL,kind TEXT NOT NULL,overrideMask INTEGER NOT NULL, valueId TEXT,title TEXT,startDate TEXT,endDate TEXT,startTime TEXT,endTime TEXT,description TEXT,taskState TEXT,numericValue TEXT,numericUnit TEXT,measurementType TEXT,durationMinutes INTEGER,updatedAt TEXT NOT NULL,PRIMARY KEY(seriesEventId,occurrenceOrdinal),FOREIGN KEY(seriesEventId) REFERENCES recurrence_rules(seriesEventId) ON UPDATE NO ACTION ON DELETE CASCADE)")
   db.execSQL("CREATE INDEX IF NOT EXISTS index_occurrence_exceptions_seriesEventId ON occurrence_exceptions(seriesEventId)")
  }}
  val MIGRATION_4_5=object:Migration(4,5){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
   db.execSQL("ALTER TABLE categories ADD COLUMN monthlyDisplayPriority TEXT NOT NULL DEFAULT 'NORMAL'")
   db.execSQL("ALTER TABLE events ADD COLUMN monthlyPriority TEXT")
   db.execSQL("ALTER TABLE events ADD COLUMN locationText TEXT")
   db.execSQL("ALTER TABLE occurrence_exceptions ADD COLUMN monthlyPriority TEXT")
   db.execSQL("ALTER TABLE occurrence_exceptions ADD COLUMN locationText TEXT")
  }}
  val MIGRATION_5_6=object:Migration(5,6){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
   db.execSQL("ALTER TABLE events ADD COLUMN reviewDate TEXT")
   db.execSQL("ALTER TABLE events ADD COLUMN reviewItemId TEXT")
   db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_events_reviewDate_reviewItemId ON events(reviewDate,reviewItemId)")
   db.execSQL("CREATE TABLE IF NOT EXISTS daily_reviews (date TEXT NOT NULL PRIMARY KEY,createdAt TEXT NOT NULL,updatedAt TEXT NOT NULL)")
   db.execSQL("CREATE TABLE IF NOT EXISTS daily_review_config (id TEXT NOT NULL PRIMARY KEY,categoryId TEXT NOT NULL,section TEXT NOT NULL,sortOrder INTEGER NOT NULL,enabled INTEGER NOT NULL,FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
   db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_daily_review_config_categoryId ON daily_review_config(categoryId)")
   db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_review_config_section_sortOrder ON daily_review_config(section,sortOrder)")
  }}
  val MIGRATION_6_7=object:Migration(6,7){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
   db.execSQL("ALTER TABLE daily_notes ADD COLUMN createdAt TEXT NOT NULL DEFAULT ''")
   db.execSQL("ALTER TABLE daily_notes ADD COLUMN updatedAt TEXT NOT NULL DEFAULT ''")
   val now=Instant.now().toString().replace("'","''")
   db.execSQL("UPDATE daily_notes SET createdAt='$now',updatedAt='$now' WHERE createdAt='' OR updatedAt=''")
  }}
  val MIGRATION_7_8=object:Migration(7,8){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
   db.execSQL("CREATE TABLE IF NOT EXISTS note_images (id TEXT NOT NULL PRIMARY KEY, relativePath TEXT NOT NULL, mimeType TEXT NOT NULL, width INTEGER NOT NULL, height INTEGER NOT NULL, byteSize INTEGER NOT NULL, importedAt TEXT NOT NULL, isCommitted INTEGER NOT NULL DEFAULT 0)")
   db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_note_images_relativePath ON note_images(relativePath)")
  }}
  val MIGRATION_8_9=object:Migration(8,9){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
   db.execSQL("CREATE TABLE IF NOT EXISTS automatic_locations (id TEXT NOT NULL PRIMARY KEY,name TEXT NOT NULL,region TEXT,country TEXT,latitude REAL NOT NULL,longitude REAL NOT NULL,timezone TEXT NOT NULL,effectiveFromDate TEXT NOT NULL,createdAt TEXT NOT NULL)")
   db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_automatic_locations_effectiveFromDate ON automatic_locations(effectiveFromDate)")
   db.execSQL("CREATE TABLE IF NOT EXISTS daily_weather (date TEXT NOT NULL,locationId TEXT NOT NULL,weatherCode INTEGER,temperatureMin REAL,temperatureMax REAL,windDirection REAL,windSpeedMax REAL,windGustsMax REAL,precipitationSum REAL,precipitationProbabilityMax REAL,uvIndexMax REAL,sunshineSeconds REAL,isHistorical INTEGER NOT NULL,isConsolidated INTEGER NOT NULL,fetchedAt TEXT NOT NULL,PRIMARY KEY(date,locationId),FOREIGN KEY(locationId) REFERENCES automatic_locations(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
   db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_weather_locationId ON daily_weather(locationId)")
   db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_weather_date ON daily_weather(date)")
  }}
  fun create(context:Context,name:String)=Room.databaseBuilder(context,AppDatabase::class.java,name).addMigrations(MIGRATION_1_2,MIGRATION_2_3,MIGRATION_3_4,MIGRATION_4_5,MIGRATION_5_6,MIGRATION_6_7,MIGRATION_7_8,MIGRATION_8_9).build()
 }
}
class CalendarRepository(private val db:AppDatabase,private val assets:AssetManager?=null){
 private val dao get()=db.calendarDao()
 suspend fun seedCatalog():List<CatalogConflict>{ val manager=requireNotNull(assets){"AssetManager requis pour initialiser le référentiel."}; return CatalogSeeder.seed(db,manager) }
 fun eventsOn(date:LocalDate)=eventsBetween(date,date)
 fun eventsBetween(start:LocalDate,end:LocalDate)=kotlinx.coroutines.flow.combine(dao.observeAllEvents(),dao.observeRecurrenceRules(),dao.observeOccurrenceExceptions()){events,rules,exceptions->RecurringEventProjector.project(events,rules,exceptions,start,end)}
 fun categories()=dao.categories();fun values()=dao.values();fun families()=dao.families();fun recents()=dao.recents();fun notes()=dao.allNotes()
 suspend fun note(date:LocalDate)=dao.note(date.toString())
 suspend fun saveNote(date:LocalDate,markdown:String,imageIds:List<String> = emptyList()){require(markdown.isNotBlank());db.withTransaction{val key=date.toString();val old=dao.note(key);val now=Instant.now().toString();dao.upsertNote(DailyNoteEntity(key,markdown,old?.createdAt?:now,now));if(imageIds.isNotEmpty())dao.commitNoteImages(imageIds)}}
 suspend fun deleteNote(date:LocalDate)=dao.deleteNote(date.toString())
 suspend fun noteImages()=dao.noteImages()
 suspend fun noteMarkdowns()=dao.allNotesSnapshot().map{it.markdown}
 suspend fun registerNoteImages(images:List<NoteImageEntity>) { if(images.isNotEmpty()) db.withTransaction { dao.insertNoteImages(images) } }
 suspend fun removeNoteImage(id:String)=dao.deleteNoteImage(id)
 suspend fun removeNoteImages(ids:List<String>) { if(ids.isNotEmpty()) db.withTransaction { ids.forEach{dao.deleteNoteImage(it)} } }
 suspend fun removeNoteImageMetadata(ids:List<String>)=removeNoteImages(ids)
 fun dailyReviews()=dao.dailyReviews()
 fun dailyReviewConfig()=dao.dailyReviewConfig()
 suspend fun dailyReview(date:LocalDate)=dao.dailyReview(date.toString())
 suspend fun reviewEvents(date:LocalDate)=dao.reviewEvents(date.toString())
 suspend fun ensureDailyReviewConfiguration(){
  val defaults=listOf(
   "QUESTION|ressenti-et-humeur.qualite-de-la-journee","QUESTION|ressenti-et-humeur.humeur","QUESTION|ressenti-et-humeur.forme-physique","QUESTION|sommeil.qualite-du-sommeil",
   "ACTIVITY|activites-physiques.marche","ACTIVITY|activites-physiques.velo","ACTIVITY|activites-physiques.natation","ACTIVITY|travail-et-projets.travail","ACTIVITY|travail-et-projets.teletravail","ACTIVITY|culture-et-divertissement.piano","ACTIVITY|culture-et-divertissement.lecture","ACTIVITY|culture-et-divertissement.cinema","ACTIVITY|alimentation.the","ACTIVITY|alimentation.restaurant","ACTIVITY|soins-personnels.coiffeur","ACTIVITY|loisirs-creatifs.coloriage"
  )
  db.withTransaction {
   if(dao.allDailyReviewConfig().isNotEmpty()) return@withTransaction
   val cats=dao.allCategories().associateBy{it.seedKey}
   defaults.forEachIndexed{index,entry->
    val (section,key)=entry.split('|',limit=2)
    cats[key]?.let{category->dao.insertDailyReviewConfig(DailyReviewConfigEntity("review:$key",category.id,section,index,true))}
   }
  }
 }
 suspend fun saveDailyReview(date:LocalDate,answers:Map<String,DailyReviewAnswerDraft>){
  val key=date.toString();val now=Instant.now().toString()
  db.withTransaction {
   val oldReview=dao.dailyReview(key)
   dao.upsertDailyReview(DailyReviewEntity(key,oldReview?.createdAt?:now,now))
   val configured=dao.allDailyReviewConfig().filter{it.enabled}.associateBy{it.categoryId}
   val generated=dao.reviewEvents(key).associateBy{it.reviewItemId}
   configured.forEach{(categoryId,config)->
    val answer=answers[categoryId]
    if(answer==null || !answer.isAnswered){dao.deleteReviewEvent(key,categoryId)}
    else {
     val category=requireNotNull(dao.category(categoryId)){"La catégorie du bilan n’existe plus."}
     val existing=generated[categoryId]
     val selected=answer.selectedValueId?.let{dao.value(it)}
     val categoryValues=dao.allValues().filter{it.categoryId==categoryId&&it.isEnabled}
     require(categoryValues.size<=1 || selected?.categoryId==categoryId) { "Choisis une réponse pour « ${category.name} » avant de renseigner sa mesure." }
     val value=selected?.takeIf{it.categoryId==categoryId}?:categoryValues.singleOrNull()?:categoryValues.firstOrNull()?:error("Aucune valeur active pour ${category.name}.")
     require(answer.numericValue==null || answer.numericValue.toBigDecimalOrNull()!=null){"La mesure de ${category.name} n’est pas valide."}
     require(answer.durationMinutes==null || answer.durationMinutes>=0){"La durée de ${category.name} n’est pas valide."}
     require(if(category.measureType=="DURATION") answer.numericValue==null else answer.durationMinutes==null){"Le type de mesure de ${category.name} est invalide."}
     if(category.measureType=="INTEGER" && answer.numericValue!=null) require(answer.numericValue.toBigDecimal().stripTrailingZeros().scale()<=0){"La mesure de ${category.name} doit être entière."}
     dao.upsertEvent(EventEntity(
      id=existing?.id?:java.util.UUID.randomUUID().toString(),valueId=value.id,title=category.name,startDate=key,endDate=key,
      source="REVIEW",numericValue=answer.numericValue,numericUnit=category.measureUnit.takeIf{answer.numericValue!=null},createdAt=existing?.createdAt?:now,updatedAt=now,
      measurementType=category.measureType.takeIf{answer.numericValue!=null || answer.durationMinutes!=null},durationMinutes=answer.durationMinutes,monthlyPriority=null,reviewDate=key,reviewItemId=categoryId
     ))
    }
   }
  }
 }
 suspend fun setDailyReviewConfigEnabled(id:String,enabled:Boolean){val item=dao.allDailyReviewConfig().firstOrNull{it.id==id}?:return;dao.updateDailyReviewConfig(item.copy(enabled=enabled))}
 suspend fun reorderDailyReviewConfig(section:String,orderedIds:List<String>){db.withTransaction{orderedIds.forEachIndexed{index,id->dao.allDailyReviewConfig().firstOrNull{it.id==id&&it.section==section}?.let{dao.updateDailyReviewConfig(it.copy(sortOrder=index))}}}}
 suspend fun addDailyReviewCategory(categoryId:String,section:String){require(section in setOf("QUESTION","ACTIVITY"));requireNotNull(dao.category(categoryId));val configs=dao.allDailyReviewConfig();require(configs.none{it.categoryId==categoryId}){"Cette catégorie est déjà configurée."};val order=(configs.filter{it.section==section}.maxOfOrNull{it.sortOrder}?:-1)+1;dao.insertDailyReviewConfig(DailyReviewConfigEntity("review-custom:$categoryId",categoryId,section,order,true))}
 suspend fun removeDailyReviewCategory(id:String){setDailyReviewConfigEnabled(id,false)}
 suspend fun updateCategoryMonthlyPriority(categoryId:String,priority:String){require(priority in setOf("HIGH","NORMAL","LOW"));db.withTransaction{val category=requireNotNull(dao.category(categoryId));require(dao.updateCategory(category.copy(monthlyDisplayPriority=priority))==1)}}
 suspend fun hasNote(date:LocalDate)=dao.hasNote(date.toString())
 suspend fun setTaskState(event:EventEntity,state:String?){
  val ref=event.recurrence
  if(ref==null)dao.setTaskState(event.id,state) else db.withTransaction{
   val old=dao.exceptionsForSeries(ref.seriesId).firstOrNull{it.occurrenceOrdinal==ref.ordinal}
   val mask=(old?.overrideMask?:0) or OccurrenceOverride.TASK_STATE
   dao.upsertOccurrenceException((old ?: OccurrenceExceptionEntity(ref.seriesId,ref.ordinal,"OVERRIDE")).copy(kind="OVERRIDE",overrideMask=mask,taskState=state,updatedAt=Instant.now().toString()))
  }
 }
 suspend fun saveEvent(e:EventEntity,creating:Boolean){db.withTransaction{if(creating)dao.insertEvent(e)else require(dao.updateEvent(e)==1){"Événement introuvable pour la modification."};dao.value(e.valueId)?.let{dao.upsertRecent(CategoryRecentEntity(it.categoryId,System.currentTimeMillis()))}}}
 suspend fun saveSeries(e:EventEntity,rule:RecurrenceRuleEntity,creating:Boolean){db.withTransaction{if(creating)dao.insertEvent(e)else require(dao.updateEvent(e)==1){"Série introuvable pour la modification."};dao.upsertRecurrenceRule(rule);dao.value(e.valueId)?.let{dao.upsertRecent(CategoryRecentEntity(it.categoryId,System.currentTimeMillis()))}}}
 suspend fun recurrenceRule(seriesId:String)=dao.recurrenceRule(seriesId)
 suspend fun saveOccurrence(event:EventEntity,seriesId:String,ordinal:Long){db.withTransaction{val template=requireNotNull(dao.event(seriesId));val rule=requireNotNull(dao.recurrenceRule(seriesId));val base=RecurringEventProjector.baseOccurrence(template,rule,ordinal);var mask=0
   if(event.valueId!=base.valueId)mask=mask or OccurrenceOverride.VALUE_ID
   if(event.title!=base.title)mask=mask or OccurrenceOverride.TITLE
   if(event.startDate!=base.startDate)mask=mask or OccurrenceOverride.START_DATE
   if(event.endDate!=base.endDate)mask=mask or OccurrenceOverride.END_DATE
   if(event.startTime!=base.startTime)mask=mask or OccurrenceOverride.START_TIME
   if(event.endTime!=base.endTime)mask=mask or OccurrenceOverride.END_TIME
   if(event.description!=base.description)mask=mask or OccurrenceOverride.DESCRIPTION
   if(event.taskState!=base.taskState)mask=mask or OccurrenceOverride.TASK_STATE
   if(event.numericValue!=base.numericValue)mask=mask or OccurrenceOverride.NUMERIC_VALUE
   if(event.numericUnit!=base.numericUnit)mask=mask or OccurrenceOverride.NUMERIC_UNIT
   if(event.measurementType!=base.measurementType)mask=mask or OccurrenceOverride.MEASUREMENT_TYPE
   if(event.durationMinutes!=base.durationMinutes)mask=mask or OccurrenceOverride.DURATION_MINUTES
   if(event.monthlyPriority!=base.monthlyPriority)mask=mask or OccurrenceOverride.MONTHLY_PRIORITY
   if(event.locationText.orEmpty()!=base.locationText.orEmpty())mask=mask or OccurrenceOverride.LOCATION
   if(mask==0)dao.deleteOccurrenceException(seriesId,ordinal) else dao.upsertOccurrenceException(OccurrenceExceptionEntity(seriesId,ordinal,"OVERRIDE",mask,event.valueId,event.title,event.startDate,event.endDate,event.startTime,event.endTime,event.description,event.taskState,event.numericValue,event.numericUnit,event.measurementType,event.durationMinutes,monthlyPriority=event.monthlyPriority,locationText=event.locationText))
   dao.value(event.valueId)?.let{dao.upsertRecent(CategoryRecentEntity(it.categoryId,System.currentTimeMillis()))}
  }}
 suspend fun deleteEvent(id:String){dao.event(id)?.let{dao.deleteEvent(it)}}
 suspend fun deleteOccurrence(seriesId:String,ordinal:Long){db.withTransaction{dao.upsertOccurrenceException(OccurrenceExceptionEntity(seriesId,ordinal,"CANCELLED"))}}
 suspend fun deleteSeriesFrom(seriesId:String,ordinal:Long){db.withTransaction{val rule=requireNotNull(dao.recurrenceRule(seriesId));val definition=com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition(LocalDate.parse(rule.anchorDate),com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency.valueOf(rule.frequency),rule.interval,rule.untilDate?.let(LocalDate::parse),rule.firstOrdinal);require(ordinal>=rule.firstOrdinal);if(ordinal==rule.firstOrdinal){dao.event(seriesId)?.let{dao.deleteEvent(it)}}else{dao.upsertRecurrenceRule(rule.copy(untilDate=definition.dateAt(ordinal-1).toString()));dao.deleteExceptionsFrom(seriesId,ordinal)}}}
 suspend fun deleteSeries(seriesId:String){deleteEvent(seriesId)} suspend fun editSeriesFromOccurrence(event:EventEntity,seriesId:String,ordinal:Long,scope:com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope,frequency:String,interval:Int,untilDate:String?,changedFields:Int=Int.MAX_VALUE){
  db.withTransaction {
   val root=requireNotNull(dao.event(seriesId)){"La série d’origine est introuvable."}
   val oldRule=requireNotNull(dao.recurrenceRule(seriesId)){"La règle de récurrence est introuvable."}
   val oldDefinition=com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition(LocalDate.parse(oldRule.anchorDate),com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency.valueOf(oldRule.frequency),oldRule.interval,oldRule.untilDate?.let(LocalDate::parse),oldRule.firstOrdinal)
   require(ordinal>=oldRule.firstOrdinal){"L’occurrence n’appartient plus à la série active."}
   val selectedBase=RecurringEventProjector.baseOccurrence(root,oldRule,ordinal)
   val duration=java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(event.startDate),LocalDate.parse(event.endDate)).coerceAtLeast(0)
   val ruleChanged=frequency!=oldRule.frequency || interval!=oldRule.interval || untilDate!=oldRule.untilDate
   val dateChanged=event.startDate!=selectedBase.startDate
   val reanchor=ruleChanged || dateChanged
   val requestedFrequency=com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency.valueOf(frequency)
   require(interval>0){"L’intervalle doit être supérieur à zéro."}
   when(scope){
    com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.THIS_OCCURRENCE -> saveOccurrenceInTransaction(event,seriesId,ordinal,changedFields)
    com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.ENTIRE_SERIES -> {
     val anchor=if(dateChanged)LocalDate.parse(oldRule.anchorDate).plusDays(java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(selectedBase.startDate),LocalDate.parse(event.startDate))) else LocalDate.parse(oldRule.anchorDate)
     val first=oldRule.firstOrdinal
     val newRule=RecurrenceRuleEntity(seriesId,requestedFrequency.name,interval,untilDate,anchor.toString(),first)
     val newDefinition=com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition(anchor,requestedFrequency,interval,untilDate?.let(LocalDate::parse),first)
     dao.exceptionsForSeries(seriesId).forEach{exception->require(untilDate==null || !newDefinition.dateAt(exception.occurrenceOrdinal).isAfter(LocalDate.parse(untilDate))){"La nouvelle fin de série rendrait invisible une exception. Prolonge la série ou traite ces exceptions avant de continuer."}}
     val newStart=if(reanchor)anchor else LocalDate.parse(root.startDate)
     val updated=root.copy(valueId=event.valueId,title=event.title,startDate=newStart.toString(),endDate=newStart.plusDays(duration).toString(),startTime=event.startTime,endTime=event.endTime,description=event.description,taskState=event.taskState?.let{"TODO"},numericValue=event.numericValue,numericUnit=event.numericUnit,measurementType=event.measurementType,durationMinutes=event.durationMinutes,monthlyPriority=event.monthlyPriority,locationText=event.locationText,updatedAt=Instant.now().toString())
     dao.updateEvent(updated);dao.upsertRecurrenceRule(newRule);dao.value(event.valueId)?.let{dao.upsertRecent(CategoryRecentEntity(it.categoryId,System.currentTimeMillis()))}
    }
    com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope.THIS_AND_FOLLOWING -> {
     val newId=java.util.UUID.randomUUID().toString()
     val newAnchor=if(reanchor)LocalDate.parse(event.startDate) else LocalDate.parse(oldRule.anchorDate)
     val newFirst=if(reanchor)0L else ordinal
     val newStart=if(reanchor)newAnchor else oldDefinition.dateAt(ordinal)
     val newRule=RecurrenceRuleEntity(newId,requestedFrequency.name,interval,untilDate,newAnchor.toString(),newFirst)
     val newDefinition=com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition(newAnchor,requestedFrequency,interval,untilDate?.let(LocalDate::parse),newFirst)
     val oldExceptions=dao.exceptionsForSeries(seriesId).filter{it.occurrenceOrdinal>=ordinal}
     oldExceptions.forEach{exception->require(untilDate==null || !newDefinition.dateAt(exception.occurrenceOrdinal).isAfter(LocalDate.parse(untilDate))){"La nouvelle fin rendrait invisible une exception future. Prolonge la série ou traite ces exceptions avant de continuer."}}
     val newRoot=event.copy(id=newId,startDate=newStart.toString(),endDate=newStart.plusDays(duration).toString(),taskState=event.taskState?.let{"TODO"},createdAt=Instant.now().toString(),updatedAt=Instant.now().toString())
     dao.insertEvent(newRoot);dao.upsertRecurrenceRule(newRule)
     oldExceptions.forEach{exception -> val nextOrdinal=if(reanchor)exception.occurrenceOrdinal-ordinal else exception.occurrenceOrdinal;dao.upsertOccurrenceException(exception.copy(seriesEventId=newId,occurrenceOrdinal=nextOrdinal))}
     if(ordinal==oldRule.firstOrdinal)dao.deleteEvent(root) else dao.upsertRecurrenceRule(oldRule.copy(untilDate=oldDefinition.dateAt(ordinal-1).toString()))
     dao.deleteExceptionsFrom(seriesId,ordinal)
     dao.value(event.valueId)?.let{dao.upsertRecent(CategoryRecentEntity(it.categoryId,System.currentTimeMillis()))}
    }
   }
  }
 }
 private suspend fun saveOccurrenceInTransaction(event:EventEntity,seriesId:String,ordinal:Long,changedFields:Int){
  val template=requireNotNull(dao.event(seriesId));val rule=requireNotNull(dao.recurrenceRule(seriesId));val base=RecurringEventProjector.baseOccurrence(template,rule,ordinal)
  val previous=dao.exceptionsForSeries(seriesId).firstOrNull{it.occurrenceOrdinal==ordinal}
  val previousMask=previous?.overrideMask?:0
  var mask=previousMask
  @Suppress("UNCHECKED_CAST")
  fun <T> merge(bit:Int,newValue:T,baseValue:T,previousValue:T?):T {
   if(changedFields and bit==0){if(previousMask and bit!=0)return previousValue as T;return baseValue}
   if(newValue!=baseValue){mask=mask or bit;return newValue}
   mask=mask and bit.inv();return baseValue
  }
  val valueId=merge(OccurrenceOverride.VALUE_ID,event.valueId,base.valueId,previous?.valueId)
  val title=merge(OccurrenceOverride.TITLE,event.title,base.title,previous?.title)
  val startDate=merge(OccurrenceOverride.START_DATE,event.startDate,base.startDate,previous?.startDate)
  val endDate=merge(OccurrenceOverride.END_DATE,event.endDate,base.endDate,previous?.endDate)
  val startTime=merge(OccurrenceOverride.START_TIME,event.startTime,base.startTime,previous?.startTime)
  val endTime=merge(OccurrenceOverride.END_TIME,event.endTime,base.endTime,previous?.endTime)
  val description=merge(OccurrenceOverride.DESCRIPTION,event.description,base.description,previous?.description)
  val taskState=merge(OccurrenceOverride.TASK_STATE,event.taskState,base.taskState,previous?.taskState)
  val numericValue=merge(OccurrenceOverride.NUMERIC_VALUE,event.numericValue,base.numericValue,previous?.numericValue)
  val numericUnit=merge(OccurrenceOverride.NUMERIC_UNIT,event.numericUnit,base.numericUnit,previous?.numericUnit)
  val measurementType=merge(OccurrenceOverride.MEASUREMENT_TYPE,event.measurementType,base.measurementType,previous?.measurementType)
  val durationMinutes=merge(OccurrenceOverride.DURATION_MINUTES,event.durationMinutes,base.durationMinutes,previous?.durationMinutes)
  val monthlyPriority=merge(OccurrenceOverride.MONTHLY_PRIORITY,event.monthlyPriority,base.monthlyPriority,previous?.monthlyPriority)
  val locationText=merge(OccurrenceOverride.LOCATION,event.locationText?.takeIf{it.isNotBlank()},base.locationText?.takeIf{it.isNotBlank()},previous?.locationText)
  if(mask==0)dao.deleteOccurrenceException(seriesId,ordinal) else dao.upsertOccurrenceException(OccurrenceExceptionEntity(seriesId,ordinal,"OVERRIDE",mask,valueId,title,startDate,endDate,startTime,endTime,description,taskState,numericValue,numericUnit,measurementType,durationMinutes,monthlyPriority=monthlyPriority,locationText=locationText))
  dao.value(valueId)?.let{dao.upsertRecent(CategoryRecentEntity(it.categoryId,System.currentTimeMillis()))}
 }
 suspend fun event(id:String)=dao.event(id)
 suspend fun createCategory(c:CategoryEntity,v:CategoryValueEntity){require(dao.categoryNameCount(c.familyId,c.normalizedName)==0){"Une catégorie de ce nom existe déjà dans cette famille."};dao.insertCategoryWithValue(c,v)}
}
class DemoRepository(private val db:AppDatabase){
 suspend fun seedIfEmpty(){val dao=db.calendarDao();val allValues=dao.allValues();val seededValues=allValues.filter{it.seedKey!=null}.associateBy{it.seedKey!!}
  val legacyValueMap=mapOf("music" to "apprentissage.theorie-musicale.theorie-musicale","tea" to "alimentation.the.the","movie" to "culture-et-divertissement.cinema.cinema","work" to "travail-et-projets.reunion.reunion","sport" to "activites-physiques.natation.natation","joy" to "ressenti-et-humeur.humeur.joyeuse","book" to "culture-et-divertissement.lecture.lecture","meal" to "vie-sociale.repas-entre-amis.repas-entre-amis","walk" to "activites-physiques.marche.marche","hiddenval" to "maison-et-quotidien.courses.courses")
  val oldCategoryIds=setOf("activity","mood","workcat","healthcat","hidden")
  db.withTransaction {
   // Reclassify only the deterministic demo fixtures from LIFE01, preserving event IDs and content.
   legacyValueMap.forEach{(oldId,key)->
    val target=seededValues[key] ?: error("Valeur de démonstration absente du référentiel : $key")
    dao.allEvents().filter{it.valueId==oldId}.forEach{dao.updateEvent(it.copy(valueId=target.id))}
   }
   oldCategoryIds.forEach{categoryId->dao.allValues().filter{it.categoryId==categoryId}.forEach{dao.deleteValue(it.id)};dao.deleteCategory(categoryId)}
   dao.allFamilies().filter{it.id in setOf("life","work","health")}.forEach{family->if(dao.allCategories().none{it.familyId==family.id})dao.deleteFamily(family.id)}
   val hiddenCategoryId=CatalogSeeder.stableId("category","maison-et-quotidien.courses")
   dao.allCategories().firstOrNull{it.id==hiddenCategoryId}?.let{dao.updateCategory(it.copy(showWeekly=false,showMonthly=false))}
   if(dao.eventCount()>0)return@withTransaction
   fun value(key:String)=seededValues[key]?.id ?: error("Valeur de démonstration absente du référentiel : $key")
   fun e(id:String,v:String,t:String,d:String,start:String?=null,end:String?=null,s:String?=null)=EventEntity(id,value(v),t,d,end?:d,start,null,"",s,"DEMO")
   listOf(e("e1","apprentissage.theorie-musicale.theorie-musicale","Musique","2026-12-07",s="DONE"),e("e2","alimentation.the.the","Dégustation de thé","2026-12-07"),e("e3","culture-et-divertissement.cinema.cinema","Cinéma","2026-12-07","19:30",s="TODO"),e("e4","travail-et-projets.reunion.reunion","Réunion de projet","2026-12-08","09:00","2026-12-08","DONE"),e("e5","activites-physiques.natation.natation","Natation","2026-12-09","18:00",s="CANCELLED"),e("e6","culture-et-divertissement.lecture.lecture","Lecture","2026-12-10"),e("e7","vie-sociale.repas-entre-amis.repas-entre-amis","Déjeuner férié","2026-12-25"),e("e8","activites-physiques.marche.marche","Séjour — jour 1","2026-12-12",end="2026-12-14"),e("e9","maison-et-quotidien.courses.courses","Événement masqué","2026-12-11"),e("e10","apprentissage.theorie-musicale.theorie-musicale","Rendez-vous","2026-12-31","10:00")).forEach{dao.insertEvent(it)}
   dao.insertEvent(EventEntity("eRange",value("culture-et-divertissement.cinema.cinema"),"Rendez-vous santé","2026-12-18","2026-12-18","09:00","10:30","",null,"DEMO"))
   listOf("2026-12-05","2026-12-07","2026-12-12").forEach{dao.insertNote(DailyNoteEntity(it,"Démo : note fictive."))}
   val busyValues=listOf("apprentissage.theorie-musicale.theorie-musicale","alimentation.the.the","culture-et-divertissement.cinema.cinema","travail-et-projets.reunion.reunion","activites-physiques.natation.natation","ressenti-et-humeur.humeur.joyeuse","culture-et-divertissement.lecture.lecture","vie-sociale.repas-entre-amis.repas-entre-amis")
   for(i in 0..7){dao.insertEvent(e("busy$i",busyValues[i],"Entrée chargée $i","2026-12-16",s=if(i%3==0)"TODO" else null))}
   dao.insertEvent(e("adjacent","apprentissage.theorie-musicale.theorie-musicale","Fin de mois","2027-01-02"))
  }
 }
}
