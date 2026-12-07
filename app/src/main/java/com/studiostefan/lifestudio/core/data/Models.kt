package com.studiostefan.lifestudio.core.data

import androidx.room.*
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

@Entity(tableName="category_families") data class CategoryFamilyEntity(@PrimaryKey val id:String,val name:String,val priority:Int)
@Entity(tableName="categories", foreignKeys=[ForeignKey(entity=CategoryFamilyEntity::class,parentColumns=["id"],childColumns=["familyId"],onDelete=ForeignKey.RESTRICT)], indices=[Index("familyId")]) data class CategoryEntity(@PrimaryKey val id:String,val familyId:String,val name:String,val priority:Int,val showWeekly:Boolean=true,val showMonthly:Boolean=true)
@Entity(tableName="category_values", foreignKeys=[ForeignKey(entity=CategoryEntity::class,parentColumns=["id"],childColumns=["categoryId"],onDelete=ForeignKey.RESTRICT)], indices=[Index("categoryId")]) data class CategoryValueEntity(@PrimaryKey val id:String,val categoryId:String,val emoji:String,val meaning:String,val priority:Int)
@Entity(tableName="events", indices=[Index("startDate"),Index("endDate"),Index("valueId")], foreignKeys=[ForeignKey(entity=CategoryValueEntity::class,parentColumns=["id"],childColumns=["valueId"],onDelete=ForeignKey.RESTRICT)]) data class EventEntity(@PrimaryKey val id:String,val valueId:String,val title:String,val startDate:String,val endDate:String,val startTime:String?=null,val endTime:String?=null,val description:String="",val taskState:String?=null,val source:String="PERSONAL")
@Entity(tableName="daily_notes") data class DailyNoteEntity(@PrimaryKey val date:String,val markdown:String)

@Dao interface CalendarDao {
 @Query("SELECT * FROM events WHERE startDate <= :date AND endDate >= :date ORDER BY startTime IS NOT NULL, startTime, title") fun eventsOn(date:String): Flow<List<EventEntity>>
 @Query("SELECT * FROM events WHERE startDate <= :end AND endDate >= :start ORDER BY startDate, startTime, title") fun eventsBetween(start:String,end:String): Flow<List<EventEntity>>
 @Query("SELECT * FROM category_values") fun values(): Flow<List<CategoryValueEntity>>
 @Query("SELECT * FROM categories") fun categories(): Flow<List<CategoryEntity>>
 @Query("SELECT * FROM daily_notes WHERE date=:date LIMIT 1") suspend fun note(date:String): DailyNoteEntity?
 @Query("SELECT EXISTS(SELECT 1 FROM daily_notes WHERE date=:date)") suspend fun hasNote(date:String):Boolean
 @Query("SELECT * FROM daily_notes") fun allNotes():Flow<List<DailyNoteEntity>>
 @Query("UPDATE events SET taskState=:state WHERE id=:id") suspend fun setTaskState(id:String,state:String?)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun insertFamily(value:CategoryFamilyEntity)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun insertCategory(value:CategoryEntity)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun insertValue(value:CategoryValueEntity)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun insertEvent(value:EventEntity)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun insertNote(value:DailyNoteEntity)
 @Query("SELECT COUNT(*) FROM events") suspend fun eventCount():Int
}

@Database(entities=[CategoryFamilyEntity::class,CategoryEntity::class,CategoryValueEntity::class,EventEntity::class,DailyNoteEntity::class],version=1,exportSchema=true)
abstract class AppDatabase:RoomDatabase(){abstract fun calendarDao():CalendarDao
 companion object { fun create(context:android.content.Context,name:String)=Room.databaseBuilder(context,AppDatabase::class.java,name).addCallback(object:RoomDatabase.Callback(){}).build() }
}

class CalendarRepository(private val db:AppDatabase) {
 fun eventsOn(date:LocalDate)=db.calendarDao().eventsOn(date.toString())
 fun eventsBetween(start:LocalDate,end:LocalDate)=db.calendarDao().eventsBetween(start.toString(),end.toString())
 fun categories()=db.calendarDao().categories()
 fun values()=db.calendarDao().values()
 fun notes()=db.calendarDao().allNotes()
 suspend fun hasNote(date:LocalDate)=db.calendarDao().hasNote(date.toString())
 suspend fun setTaskState(id:String,state:String?)=db.calendarDao().setTaskState(id,state)
}
class DemoRepository(private val db:AppDatabase) {
 suspend fun seedIfEmpty(){ val dao=db.calendarDao(); if(dao.eventCount()>0)return
  dao.insertFamily(CategoryFamilyEntity("life","Vie",0)); dao.insertFamily(CategoryFamilyEntity("work","Travail",1)); dao.insertFamily(CategoryFamilyEntity("health","Santé",2))
  val cats=listOf(CategoryEntity("activity","life","Activité",0),CategoryEntity("mood","life","Humeur",1),CategoryEntity("workcat","work","Professionnel",2),CategoryEntity("healthcat","health","Santé",3),CategoryEntity("hidden","life","Masquée",4,false,false))
  cats.forEach{dao.insertCategory(it)}
  val values=listOf(CategoryValueEntity("music","activity","🎵","Musique",0),CategoryValueEntity("tea","activity","🍵","Thé",1),CategoryValueEntity("movie","activity","🎬","Cinéma",2),CategoryValueEntity("work","workcat","💻","Travail",0),CategoryValueEntity("sport","healthcat","🏃","Sport",0),CategoryValueEntity("joy","mood","😊","Bonne journée",0),CategoryValueEntity("book","activity","📚","Lecture",3),CategoryValueEntity("meal","activity","🍽️","Repas",4),CategoryValueEntity("walk","activity","🚶","Promenade",5),CategoryValueEntity("hiddenval","hidden","🧪","Masqué",0))
  values.forEach{dao.insertValue(it)}
  fun e(id:String,v:String,t:String,d:String,start:String?=null,end:String?=null,s:String?=null)=EventEntity(id,v,t,d,end?:d,start,null,"",s,"DEMO")
  listOf(
   e("e1","music","Musique","2026-12-07",s="DONE"),e("e2","tea","Dégustation de thé","2026-12-07"),e("e3","movie","Cinéma","2026-12-07","19:30",s="TODO"),e("e4","work","Réunion de projet","2026-12-08","09:00","2026-12-08","DONE"),e("e5","sport","Natation","2026-12-09","18:00",s="CANCELLED"),e("e6","book","Lecture","2026-12-10"),e("e7","meal","Déjeuner férié","2026-12-25"),e("e8","walk","Séjour — jour 1","2026-12-12",end="2026-12-14"),e("e9","hiddenval","Événement masqué","2026-12-11"),e("e10","music","Rendez-vous","2026-12-31","10:00")
  ).forEach{dao.insertEvent(it)}
  dao.insertEvent(EventEntity("eRange","movie","Rendez-vous santé","2026-12-18","2026-12-18","09:00","10:30","",null,"DEMO"))
  listOf("2026-12-05","2026-12-07","2026-12-12").forEach{dao.insertNote(DailyNoteEntity(it,"Démo : note fictive."))}
  for(i in 0..7){ val d="2026-12-16"; dao.insertEvent(e("busy$i",values[i%values.size].id,"Entrée chargée $i",d,s=if(i%3==0)"TODO" else null)) }
  dao.insertEvent(e("adjacent","music","Fin de mois","2027-01-02"))
 }
}