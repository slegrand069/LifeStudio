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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import com.studiostefan.lifestudio.feature.backup.BackupArchiveEngine
import com.studiostefan.lifestudio.feature.backup.BackupRestoreCoordinator
import com.studiostefan.lifestudio.feature.backup.AutomaticBackupScheduler
import com.studiostefan.lifestudio.feature.notes.NoteImageStorage

class LifeStudioApplication : android.app.Application() {
    var restoreRecoveryError by mutableStateOf<String?>(null)
        private set
    fun recordRestoreRecoveryError(message:String){restoreRecoveryError=message}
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
        runBlocking(Dispatchers.IO) { runCatching { recoverPendingRestore() }.onFailure { restoreRecoveryError = it.message ?: "Récupération interrompue." } }
    }

    suspend fun recoverPendingRestore() {
        val engine=BackupArchiveEngine(this,liveDb,settings,NoteImageStorage(this,false))
        BackupRestoreCoordinator(this,liveDb,settings,NoteImageStorage(this,false),engine).recoverInterrupted()
        DailyReviewReminderScheduler.refresh(this)
        AutomaticBackupScheduler.refresh(this,settings.backupConfiguration.first())
        restoreRecoveryError=null
    }
}

class MainActivity : ComponentActivity() {
    private val openReviewRequest = androidx.compose.runtime.mutableIntStateOf(0)
    private var calendarModel:CalendarViewModel?=null
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_DAILY_REVIEW, false)) openReviewRequest.intValue++
    }

    override fun onResume() { super.onResume(); calendarModel?.onAppResumed(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra(EXTRA_OPEN_DAILY_REVIEW, false)) openReviewRequest.intValue++
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        val app = application as LifeStudioApplication
        lifecycleScope.launch { DailyReviewReminderScheduler.refresh(this@MainActivity) }
        lifecycleScope.launch { com.studiostefan.lifestudio.feature.backup.AutomaticBackupScheduler.refresh(this@MainActivity, app.settings.backupConfiguration.first()) }
        lifecycleScope.launch { com.studiostefan.lifestudio.feature.automatic.AutomaticDataScheduler.refresh(this@MainActivity,app.settings.automaticData.first().let{it.weatherEnabled||it.screenTimeEnabled}) }
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                CalendarViewModel(CalendarRepository(app.liveDb, app.assets), CalendarRepository(app.demoDb, app.assets), app.settings, DemoRepository(app.demoDb),com.studiostefan.lifestudio.feature.automatic.AutomaticDataRepository(app.liveDb)) as T
        }
        val model = ViewModelProvider(this, factory)[CalendarViewModel::class.java]
        calendarModel=model
        model.initializeCatalogs()
        lifecycleScope.launch {
            if(!app.settings.preferences.first().demoMode){
                withContext(Dispatchers.IO){com.studiostefan.lifestudio.feature.automatic.AutomaticDataRepository(app.liveDb).refresh(this@MainActivity,false)}
            }
        }
        setContent {
            val settings by app.settings.preferences.collectAsState(initial = UserPreferences())
            LifeStudioTheme(settings.theme) {
                Surface {
                    val recoveryError=app.restoreRecoveryError
                    if(recoveryError==null) LifeStudioNavigation(model, settings, openReviewRequest.intValue)
                    else androidx.compose.material3.AlertDialog(
                        onDismissRequest={},title={androidx.compose.material3.Text("Récupération nécessaire")},
                        text={androidx.compose.material3.Text("LifeStudio a détecté une restauration interrompue et n’a pas encore pu rétablir les données : $recoveryError")},
                        confirmButton={androidx.compose.material3.Button(onClick={lifecycleScope.launch{runCatching{withContext(Dispatchers.IO){app.recoverPendingRestore()}}.onFailure{app.recordRestoreRecoveryError(it.message?:"La récupération a échoué.")}}}){androidx.compose.material3.Text("Réessayer")}}
                    )
                }
            }
        }
    }

    companion object { const val EXTRA_OPEN_DAILY_REVIEW = "open_daily_review" }
}
