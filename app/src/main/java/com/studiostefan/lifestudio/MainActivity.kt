package com.studiostefan.lifestudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.studiostefan.lifestudio.core.data.AppDatabase
import com.studiostefan.lifestudio.core.data.CalendarRepository
import com.studiostefan.lifestudio.core.data.DemoRepository
import com.studiostefan.lifestudio.core.data.SettingsStore
import com.studiostefan.lifestudio.core.data.DailyReviewReminderScheduler
import com.studiostefan.lifestudio.core.data.UserPreferences
import com.studiostefan.lifestudio.core.designsystem.LifeStudioTheme
import com.studiostefan.lifestudio.core.navigation.LifeStudioNavigation
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import kotlinx.coroutines.launch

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
    private val openReviewRequest = androidx.compose.runtime.mutableIntStateOf(0)
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_DAILY_REVIEW, false)) openReviewRequest.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra(EXTRA_OPEN_DAILY_REVIEW, false)) openReviewRequest.intValue++
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        val app = application as LifeStudioApplication
        lifecycleScope.launch { DailyReviewReminderScheduler.refresh(this@MainActivity) }
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                CalendarViewModel(CalendarRepository(app.liveDb, app.assets), CalendarRepository(app.demoDb, app.assets), app.settings, DemoRepository(app.demoDb)) as T
        }
        val model = ViewModelProvider(this, factory)[CalendarViewModel::class.java]
        model.initializeCatalogs()
        setContent {
            val settings by app.settings.preferences.collectAsState(initial = UserPreferences())
            LifeStudioTheme(settings.theme) {
                Surface { LifeStudioNavigation(model, settings, openReviewRequest.intValue) }
            }
        }
    }

    companion object { const val EXTRA_OPEN_DAILY_REVIEW = "open_daily_review" }
}
