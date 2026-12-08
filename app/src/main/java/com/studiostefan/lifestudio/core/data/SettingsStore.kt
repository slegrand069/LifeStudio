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
class SettingsStore(private val context:Context){
 private object Keys { val theme=stringPreferencesKey("theme");val tab=stringPreferencesKey("last_tab");val demo=booleanPreferencesKey("demo_mode");val emojiRecent=stringSetPreferencesKey("emoji_recent") }
 val preferences:Flow<UserPreferences> = context.settingsDataStore.data.map { UserPreferences(runCatching{ThemeChoice.valueOf(it[Keys.theme]?:"SYSTEM")}.getOrDefault(ThemeChoice.SYSTEM),runCatching{CalendarTab.valueOf(it[Keys.tab]?:"DAY")}.getOrDefault(CalendarTab.DAY),it[Keys.demo]?:false) }
 val emojiRecents:Flow<List<String>> = context.settingsDataStore.data.map{it[Keys.emojiRecent].orEmpty().toList()}
 suspend fun recordEmoji(value:String){context.settingsDataStore.edit{p->p[Keys.emojiRecent]=((listOf(value)+p[Keys.emojiRecent].orEmpty().toList()).distinct().take(30)).toSet()}}
 suspend fun setTheme(v:ThemeChoice){context.settingsDataStore.edit{it[Keys.theme]=v.name}}
 suspend fun setTab(v:CalendarTab){context.settingsDataStore.edit{it[Keys.tab]=v.name}}
 suspend fun setDemo(v:Boolean){context.settingsDataStore.edit{it[Keys.demo]=v}}
}