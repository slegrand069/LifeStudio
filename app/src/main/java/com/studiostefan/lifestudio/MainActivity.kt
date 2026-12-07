package com.studiostefan.lifestudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.studiostefan.lifestudio.core.data.AppDatabase
import com.studiostefan.lifestudio.core.data.CalendarRepository
import com.studiostefan.lifestudio.core.data.DemoRepository
import com.studiostefan.lifestudio.core.data.SettingsStore
import com.studiostefan.lifestudio.core.data.UserPreferences
import com.studiostefan.lifestudio.core.designsystem.LifeStudioTheme
import com.studiostefan.lifestudio.core.navigation.LifeStudioNavigation
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel

class LifeStudioApplication : android.app.Application() {
    lateinit var settings: SettingsStore
        private set
    lateinit var liveDb: AppDatabase
        private set
    lateinit var demoDb: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        liveDb = AppDatabase.create(this, "lifestudio.db")
        demoDb = AppDatabase.create(this, "lifestudio-demo.db")
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as LifeStudioApplication
        val model = CalendarViewModel(
            CalendarRepository(app.liveDb),
            CalendarRepository(app.demoDb),
            app.settings,
            DemoRepository(app.demoDb)
        )
        setContent {
            val settings by app.settings.preferences.collectAsState(initial = UserPreferences())
            LifeStudioTheme(settings.theme) {
                Surface { LifeStudioNavigation(model, settings) }
            }
        }
    }
}