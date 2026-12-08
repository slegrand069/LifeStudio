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
data class CategoryEntity(@PrimaryKey val id:String,val familyId:String,val name:String,val priority:Int,val showWeekly:Boolean=true,val showMonthly:Boolean=true,val systemCode:String?=null,val normalizedName:String=CanonicalNames.of(name),val seedKey:String?=null,@ColumnInfo(defaultValue="1") val isEnabled:Boolean=true,val measureType:String?=null,val measureUnit:String?=null,@ColumnInfo(defaultValue="0") val measureRequired:Boolean=false)
@Entity(tableName="category_values",foreignKeys=[ForeignKey(entity=CategoryEntity::class,parentColumns=["id"],childColumns=["categoryId"],onDelete=ForeignKey.RESTRICT)],indices=[Index("categoryId"),Index(value=["systemCode"],unique=true)])
data class CategoryValueEntity(@PrimaryKey val id:String,val categoryId:String,val emoji:String,val meaning:String,val priority:Int,val systemCode:String?=null,val seedKey:String?=null,@ColumnInfo(defaultValue="1") val isEnabled:Boolean=true)
@Entity(tableName="category_recents",foreignKeys=[ForeignKey(entity=CategoryEntity::class,parentColumns=["id"],childColumns=["categoryId"],onDelete=ForeignKey.CASCADE)],indices=[Index("lastUsedAt")])
data class CategoryRecentEntity(@PrimaryKey val categoryId:String,val lastUsedAt:Long)
@Entity(tableName="events",indices=[Index("startDate"),Index("endDate"),Index("valueId")],foreignKeys=[ForeignKey(entity=CategoryValueEntity::class,parentColumns=["id"],childColumns=["valueId"],onDelete=ForeignKey.RESTRICT)])
data class EventEntity(@PrimaryKey val id:String,val valueId:String,val title:String,val startDate:String,val endDate:String,val startTime:String?=null,val endTime:String?=null,val description:String="",val taskState:String?=null,val source:String="PERSONAL",val numericValue:String?=null,val numericUnit:String?=null,val createdAt:String=Instant.now().toString(),val updatedAt:String=Instant.now().toString(),val measurementType:String?=null,val durationMinutes:Int?=null){
 init { require(durationMinutes == null || durationMinutes >= 0); require(durationMinutes == null || numericValue == null); require(measurementType != "DURATION" || numericValue == null) }
}
@Entity(tableName="daily_notes") data class DailyNoteEntity(@PrimaryKey val date:String,val markdown:String)

@Dao interface CalendarDao {
 @Query("SELECT * FROM events WHERE startDate <= :date AND endDate >= :date ORDER BY startTime IS NOT NULL,startTime,title") fun eventsOn(date:String):Flow<List<EventEntity>>
 @Query("SELECT * FROM events WHERE startDate <= :end AND endDate >= :start ORDER BY startDate,startTime,title") fun eventsBetween(start:String,end:String):Flow<List<EventEntity>>
 @Query("SELECT * FROM category_values ORDER BY priority,meaning") fun values():Flow<List<CategoryValueEntity>>
 @Query("SELECT * FROM categories ORDER BY priority,name") fun categories():Flow<List<CategoryEntity>>
 @Query("SELECT * FROM category_families ORDER BY priority,name") fun families():Flow<List<CategoryFamilyEntity>>
 @Query("SELECT * FROM category_families") suspend fun allFamilies():List<CategoryFamilyEntity>
 @Query("SELECT * FROM categories") suspend fun allCategories():List<CategoryEntity>
 @Query("SELECT * FROM category_values") suspend fun allValues():List<CategoryValueEntity>
 @Query("SELECT * FROM category_recents ORDER BY lastUsedAt DESC LIMIT 12") fun recents():Flow<List<CategoryRecentEntity>>
 @Query("SELECT * FROM events WHERE id=:id LIMIT 1") suspend fun event(id:String):EventEntity?
 @Query("SELECT * FROM daily_notes WHERE date=:date LIMIT 1") suspend fun note(date:String):DailyNoteEntity?
 @Query("SELECT EXISTS(SELECT 1 FROM daily_notes WHERE date=:date)") suspend fun hasNote(date:String):Boolean
 @Query("SELECT * FROM daily_notes") fun allNotes():Flow<List<DailyNoteEntity>>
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
 @Update suspend fun updateEvent(value:EventEntity):Int
 @Delete suspend fun deleteEvent(value:EventEntity)
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertNote(value:DailyNoteEntity)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsertRecent(value:CategoryRecentEntity)
 @Query("SELECT COUNT(*) FROM events") suspend fun eventCount():Int
 @Query("SELECT COUNT(*) FROM categories WHERE familyId=:familyId AND normalizedName=:normalized") suspend fun categoryNameCount(familyId:String,normalized:String):Int
 @Query("SELECT * FROM category_values WHERE id=:id LIMIT 1") suspend fun value(id:String):CategoryValueEntity?
 @Query("SELECT * FROM events") suspend fun allEvents():List<EventEntity>
 @Query("DELETE FROM category_families WHERE id=:id") suspend fun deleteFamily(id:String)
 @Transaction suspend fun insertCategoryWithValue(c:CategoryEntity,v:CategoryValueEntity){require(insertCategory(c)!=-1L){"Une catégorie de ce nom existe déjà dans cette famille."};require(insertValue(v)!=-1L){"La valeur de catégorie existe déjà."}}
}

@Database(entities=[CategoryFamilyEntity::class,CategoryEntity::class,CategoryValueEntity::class,CategoryRecentEntity::class,EventEntity::class,DailyNoteEntity::class],version=3,exportSchema=true)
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
  fun create(context:Context,name:String)=Room.databaseBuilder(context,AppDatabase::class.java,name).addMigrations(MIGRATION_1_2,MIGRATION_2_3).build()
 }
}
class CalendarRepository(private val db:AppDatabase,private val assets:AssetManager?=null){
 private val dao get()=db.calendarDao()
 suspend fun seedCatalog():List<CatalogConflict>{ val manager=requireNotNull(assets){"AssetManager requis pour initialiser le référentiel."}; return CatalogSeeder.seed(db,manager) }
 fun eventsOn(date:LocalDate)=dao.eventsOn(date.toString())
 fun eventsBetween(start:LocalDate,end:LocalDate)=dao.eventsBetween(start.toString(),end.toString())
 fun categories()=dao.categories();fun values()=dao.values();fun families()=dao.families();fun recents()=dao.recents();fun notes()=dao.allNotes()
 suspend fun hasNote(date:LocalDate)=dao.hasNote(date.toString())
 suspend fun setTaskState(id:String,state:String?)=dao.setTaskState(id,state)
 suspend fun saveEvent(e:EventEntity,creating:Boolean){if(creating)dao.insertEvent(e)else require(dao.updateEvent(e)==1){"Événement introuvable pour la modification."};dao.value(e.valueId)?.let{dao.upsertRecent(CategoryRecentEntity(it.categoryId,System.currentTimeMillis()))}}
 suspend fun deleteEvent(id:String){dao.event(id)?.let{dao.deleteEvent(it)}}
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
