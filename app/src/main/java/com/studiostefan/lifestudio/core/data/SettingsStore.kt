package com.studiostefan.lifestudio.core.data
import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate
private val Context.settingsDataStore by preferencesDataStore("lifestudio_settings")
enum class ThemeChoice { LIGHT,DARK,SYSTEM }
enum class CalendarTab { DAY,WEEK,MONTH }
data class UserPreferences(val theme:ThemeChoice=ThemeChoice.SYSTEM,val lastTab:CalendarTab=CalendarTab.DAY,val demoMode:Boolean=false)
data class DailyReminderSettings(val enabled:Boolean=false,val hour:Int=21,val minute:Int=30,val weekdays:Set<Int> = (1..7).toSet())
class SettingsStore(private val context:Context){
 private object Keys { val theme=stringPreferencesKey("theme");val tab=stringPreferencesKey("last_tab");val demo=booleanPreferencesKey("demo_mode");val emojiRecent=stringSetPreferencesKey("emoji_recent");val reminderEnabled=booleanPreferencesKey("daily_review_reminder_enabled");val reminderHour=intPreferencesKey("daily_review_reminder_hour");val reminderMinute=intPreferencesKey("daily_review_reminder_minute");val reminderDays=stringSetPreferencesKey("daily_review_reminder_days") }
 val preferences:Flow<UserPreferences> = context.settingsDataStore.data.map { UserPreferences(runCatching{ThemeChoice.valueOf(it[Keys.theme]?:"SYSTEM")}.getOrDefault(ThemeChoice.SYSTEM),runCatching{CalendarTab.valueOf(it[Keys.tab]?:"DAY")}.getOrDefault(CalendarTab.DAY),it[Keys.demo]?:false) }
 val emojiRecents:Flow<List<String>> = context.settingsDataStore.data.map{it[Keys.emojiRecent].orEmpty().toList()}
 val dailyReminder:Flow<DailyReminderSettings> = context.settingsDataStore.data.map { prefs ->
  DailyReminderSettings(prefs[Keys.reminderEnabled]?:false,(prefs[Keys.reminderHour]?:21).coerceIn(0,23),(prefs[Keys.reminderMinute]?:30).coerceIn(0,59),prefs[Keys.reminderDays]?.mapNotNull{it.toIntOrNull()?.takeIf{day->day in 1..7}}?.toSet()?:((1..7).toSet()))
 }
 suspend fun recordEmoji(value:String){context.settingsDataStore.edit{p->p[Keys.emojiRecent]=((listOf(value)+p[Keys.emojiRecent].orEmpty().toList()).distinct().take(30)).toSet()}}
 suspend fun setTheme(v:ThemeChoice){context.settingsDataStore.edit{it[Keys.theme]=v.name}}
 suspend fun setTab(v:CalendarTab){context.settingsDataStore.edit{it[Keys.tab]=v.name}}
 suspend fun setDemo(v:Boolean){context.settingsDataStore.edit{it[Keys.demo]=v}}
 suspend fun setDailyReminder(v:DailyReminderSettings){require(v.hour in 0..23&&v.minute in 0..59&&v.weekdays.all{it in 1..7});context.settingsDataStore.edit{p->p[Keys.reminderEnabled]=v.enabled;p[Keys.reminderHour]=v.hour;p[Keys.reminderMinute]=v.minute;p[Keys.reminderDays]=v.weekdays.map(Int::toString).toSet()}}
}
