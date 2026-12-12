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
data class AutomaticDataPreferences(val sunEnabled:Boolean=false,val moonEnabled:Boolean=false,val weatherEnabled:Boolean=false,val screenTimeEnabled:Boolean=false){val astronomyEnabled:Boolean get()=sunEnabled||moonEnabled}
data class DailyReminderSettings(val enabled:Boolean=false,val hour:Int=21,val minute:Int=30,val weekdays:Set<Int> = (1..7).toSet())
data class BackupConfiguration(
 val automaticEnabled:Boolean=false,val frequency:String="DAILY",val hour:Int=22,val minute:Int=0,
 val weekday:Int=1,val retention:Int=7,val manualTreeUri:String?=null,val automaticTreeUri:String?=null,
 val lastAttemptAt:String?=null,val lastSuccessAt:String?=null,val lastSuccessType:String?=null,val lastArchiveBytes:Long?=null,
 val lastFailure:String?=null,val lastFingerprint:String?=null
)
class SettingsStore(private val context:Context){
 private object Keys { val theme=stringPreferencesKey("theme");val tab=stringPreferencesKey("last_tab");val demo=booleanPreferencesKey("demo_mode");val emojiRecent=stringSetPreferencesKey("emoji_recent");val reminderEnabled=booleanPreferencesKey("daily_review_reminder_enabled");val reminderHour=intPreferencesKey("daily_review_reminder_hour");val reminderMinute=intPreferencesKey("daily_review_reminder_minute");val reminderDays=stringSetPreferencesKey("daily_review_reminder_days");val autoAstronomy=booleanPreferencesKey("automatic_astronomy_enabled");val autoSun=booleanPreferencesKey("automatic_sun_enabled");val autoMoon=booleanPreferencesKey("automatic_moon_enabled");val autoWeather=booleanPreferencesKey("automatic_weather_enabled");val autoScreen=booleanPreferencesKey("automatic_screen_time_enabled") }
 val preferences:Flow<UserPreferences> = context.settingsDataStore.data.map { UserPreferences(runCatching{ThemeChoice.valueOf(it[Keys.theme]?:"SYSTEM")}.getOrDefault(ThemeChoice.SYSTEM),runCatching{CalendarTab.valueOf(it[Keys.tab]?:"DAY")}.getOrDefault(CalendarTab.DAY),it[Keys.demo]?:false) }
 val emojiRecents:Flow<List<String>> = context.settingsDataStore.data.map{it[Keys.emojiRecent].orEmpty().toList()}
 val automaticData:Flow<AutomaticDataPreferences> = context.settingsDataStore.data.map { p ->
  val legacyAstronomy=p[Keys.autoAstronomy]?:false
  AutomaticDataPreferences(p[Keys.autoSun]?:legacyAstronomy,p[Keys.autoMoon]?:legacyAstronomy,p[Keys.autoWeather]?:false,p[Keys.autoScreen]?:false)
 }
 val dailyReminder:Flow<DailyReminderSettings> = context.settingsDataStore.data.map { prefs ->
  DailyReminderSettings(prefs[Keys.reminderEnabled]?:false,(prefs[Keys.reminderHour]?:21).coerceIn(0,23),(prefs[Keys.reminderMinute]?:30).coerceIn(0,59),prefs[Keys.reminderDays]?.mapNotNull{it.toIntOrNull()?.takeIf{day->day in 1..7}}?.toSet()?:((1..7).toSet()))
 }
 val backupConfiguration:Flow<BackupConfiguration> = context.settingsDataStore.data.map { p -> BackupConfiguration(
  p[booleanPreferencesKey("backup_auto_enabled")]?:false,
  (p[stringPreferencesKey("backup_frequency")]?:"DAILY").takeIf{it in setOf("DAILY","WEEKLY")}?:"DAILY",
  (p[intPreferencesKey("backup_hour")]?:22).coerceIn(0,23),(p[intPreferencesKey("backup_minute")]?:0).coerceIn(0,59),
  (p[intPreferencesKey("backup_weekday")]?:1).coerceIn(1,7),(p[intPreferencesKey("backup_retention")]?:7).coerceIn(1,30),
  p[stringPreferencesKey("backup_manual_tree_uri")],p[stringPreferencesKey("backup_auto_tree_uri")],p[stringPreferencesKey("backup_last_attempt_at")],
  p[stringPreferencesKey("backup_last_success_at")],p[stringPreferencesKey("backup_last_success_type")],p[longPreferencesKey("backup_last_bytes")],
  p[stringPreferencesKey("backup_last_failure")],p[stringPreferencesKey("backup_last_fingerprint")]
 ) }
 suspend fun recordEmoji(value:String){context.settingsDataStore.edit{p->p[Keys.emojiRecent]=((listOf(value)+p[Keys.emojiRecent].orEmpty().toList()).distinct().take(30)).toSet()}}
 suspend fun setTheme(v:ThemeChoice){context.settingsDataStore.edit{it[Keys.theme]=v.name}}
 suspend fun setAutomaticData(v:AutomaticDataPreferences){context.settingsDataStore.edit{p->p[Keys.autoSun]=v.sunEnabled;p[Keys.autoMoon]=v.moonEnabled;p[Keys.autoAstronomy]=v.astronomyEnabled;p[Keys.autoWeather]=v.weatherEnabled;p[Keys.autoScreen]=v.screenTimeEnabled}}
 suspend fun setTab(v:CalendarTab){context.settingsDataStore.edit{it[Keys.tab]=v.name}}
 suspend fun setDemo(v:Boolean){context.settingsDataStore.edit{it[Keys.demo]=v}}
 suspend fun setDailyReminder(v:DailyReminderSettings){require(v.hour in 0..23&&v.minute in 0..59&&v.weekdays.all{it in 1..7});context.settingsDataStore.edit{p->p[Keys.reminderEnabled]=v.enabled;p[Keys.reminderHour]=v.hour;p[Keys.reminderMinute]=v.minute;p[Keys.reminderDays]=v.weekdays.map(Int::toString).toSet()}}
 suspend fun setBackupConfiguration(v:BackupConfiguration){require(v.frequency in setOf("DAILY","WEEKLY")&&v.hour in 0..23&&v.minute in 0..59&&v.weekday in 1..7&&v.retention in 1..30);context.settingsDataStore.edit{p->p[booleanPreferencesKey("backup_auto_enabled")]=v.automaticEnabled;p[stringPreferencesKey("backup_frequency")]=v.frequency;p[intPreferencesKey("backup_hour")]=v.hour;p[intPreferencesKey("backup_minute")]=v.minute;p[intPreferencesKey("backup_weekday")]=v.weekday;p[intPreferencesKey("backup_retention")]=v.retention;putOrRemove(p,stringPreferencesKey("backup_manual_tree_uri"),v.manualTreeUri);putOrRemove(p,stringPreferencesKey("backup_auto_tree_uri"),v.automaticTreeUri);putOrRemove(p,stringPreferencesKey("backup_last_attempt_at"),v.lastAttemptAt);putOrRemove(p,stringPreferencesKey("backup_last_success_at"),v.lastSuccessAt);putOrRemove(p,stringPreferencesKey("backup_last_success_type"),v.lastSuccessType);if(v.lastArchiveBytes==null)p.remove(longPreferencesKey("backup_last_bytes"))else p[longPreferencesKey("backup_last_bytes")]=v.lastArchiveBytes;putOrRemove(p,stringPreferencesKey("backup_last_failure"),v.lastFailure);putOrRemove(p,stringPreferencesKey("backup_last_fingerprint"),v.lastFingerprint)}}
 private fun <T> putOrRemove(p:MutablePreferences,key:Preferences.Key<T>,value:T?){if(value==null)p.remove(key)else p[key]=value}

 /** Portable snapshot of current preferences; demo selection and SAF grants are device-local. */
 suspend fun exportPortable():Map<String,String> = context.settingsDataStore.data.first().asMap().entries
  .filter { it.key.name != "demo_mode" && !it.key.name.endsWith("_tree_uri") && !it.key.name.endsWith("_folder_uri") && !it.key.name.startsWith("backup_last_") }
  .associate { (key,value) -> key.name to when(value) {
   is Boolean -> "B:$value"
   is Int -> "I:$value"
   is String -> "S:$value"
   is Set<*> -> "SS:" + value.filterIsInstance<String>().sorted().joinToString("\u001f") { java.util.Base64.getEncoder().encodeToString(it.toByteArray(Charsets.UTF_8)) }
   else -> error("Type de préférence non exportable: ${key.name}")
  } }

 /** One DataStore edit makes preference replacement atomic while preserving local database mode and URI grants. */
 suspend fun restorePortable(values:Map<String,String>) { context.settingsDataStore.edit { prefs ->
  val local = prefs.asMap().filterKeys { it.name == "demo_mode" || it.name.endsWith("_tree_uri") || it.name.endsWith("_folder_uri") }
  prefs.clear(); local.forEach { (key,value) -> when(value) { is Boolean -> prefs[booleanPreferencesKey(key.name)]=value; is Int -> prefs[intPreferencesKey(key.name)]=value; is Long -> prefs[longPreferencesKey(key.name)]=value; is String -> prefs[stringPreferencesKey(key.name)]=value; is Set<*> -> prefs[stringSetPreferencesKey(key.name)]=value.filterIsInstance<String>().toSet() } }
  values.forEach { (name,encoded) -> require(name.matches(Regex("[a-zA-Z0-9_]+")) && name != "demo_mode" && !name.endsWith("_tree_uri") && !name.endsWith("_folder_uri"))
   val type=encoded.substringBefore(':');val raw=encoded.substringAfter(':',"")
   when(type){"B"->prefs[booleanPreferencesKey(name)]=raw.toBooleanStrict();"I"->prefs[intPreferencesKey(name)]=raw.toInt();"S"->prefs[stringPreferencesKey(name)]=raw;"SS"->prefs[stringSetPreferencesKey(name)]=raw.takeIf{it.isNotEmpty()}?.split('\u001f')?.map{String(java.util.Base64.getDecoder().decode(it),Charsets.UTF_8)}?.toSet().orEmpty();else->error("Type de préférence inconnu: $type")}
  }
 } }
}
