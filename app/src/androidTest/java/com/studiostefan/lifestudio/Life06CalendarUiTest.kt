package com.studiostefan.lifestudio

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.core.designsystem.LifeStudioTheme
import com.studiostefan.lifestudio.feature.automatic.AutomaticDataRepository
import com.studiostefan.lifestudio.feature.automatic.AutomaticDataSettingsScreen
import com.studiostefan.lifestudio.feature.calendar.CalendarScreen
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Life06CalendarUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun automaticDayBannersAndScreenTimeRenderWithoutChangingPersonalDataAndCaptureCalendars() = runBlocking {
        val context = compose.activity.applicationContext
        val app = compose.activity.application as LifeStudioApplication
        val settings = SettingsStore(app)
        val oldDataPreferences = settings.automaticData.first()
        val oldUserPreferences = settings.preferences.first()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val viewModelStore = ViewModelStore()
        val date = LocalDate.now()
        val location = AutomaticLocationEntity("life06-test-location", "Paris", "Île-de-France", "France", 48.8566, 2.3522, "Europe/Paris", date.toString())
        val dao = db.calendarDao()
        // This isolated database is deliberately independent of the installed personal and demo databases.
        val family = CategoryFamilyEntity("life06-family", "Test", 0)
        val category = CategoryEntity("life06-category", family.id, "Temps d’écran", 0, seedKey = "test.screen", normalizedName = "temps d’écran")
        val categoryValue = CategoryValueEntity("life06-value", category.id, "📱", "Temps d’écran", 0)
        try {
            dao.insertFamily(family)
            dao.insertCategory(category)
            dao.insertValue(categoryValue)
            dao.insertEvent(EventEntity("life06-screen-time", categoryValue.id, "Temps d’écran", date.toString(), date.toString(), source = AutomaticDataRepository.SCREEN_TIME_SOURCE, updatedAt = Instant.now().toString(), measurementType = "DURATION", durationMinutes = 90))
            dao.insertAutomaticLocations(listOf(location))
            dao.upsertDailyWeather(DailyWeatherEntity(date.toString(), location.id, weatherCode = 3, temperatureMin = 3.5, temperatureMax = 8.0, windDirection = 45.0, windSpeedMax = 12.0, uvIndexMax = 2.0, sunshineSeconds = 21600.0))
            settings.setDemo(false)
            settings.setAutomaticData(AutomaticDataPreferences(sunEnabled = true, moonEnabled = true, weatherEnabled = true, screenTimeEnabled = true))

            val repository = CalendarRepository(db)
            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    CalendarViewModel(repository, repository, settings, DemoRepository(db), AutomaticDataRepository(db)) as T
            }
            val vm = ViewModelProvider(viewModelStore, factory)[CalendarViewModel::class.java]
            val uiPreferences = mutableStateOf(UserPreferences(theme = ThemeChoice.LIGHT, demoMode = false))
            compose.activity.runOnUiThread {
                compose.activity.setContent {
                    LifeStudioTheme(uiPreferences.value.theme) {
                        CalendarScreen(vm, uiPreferences.value) { }
                    }
                }
            }
            val dateLabel = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRANCE)).replaceFirstChar { it.uppercase(Locale.FRANCE) }
            compose.waitUntil(15_000) { vm.automaticPreferences.value.weatherEnabled && vm.automaticLocation.value != null && vm.automaticWeather.value != null }
            compose.waitForIdle()
            compose.onNodeWithText(dateLabel).assertIsDisplayed()
            compose.onNodeWithTag("life06-weather-banner").assertIsDisplayed()
            compose.onNodeWithText("☀️ 6h00").assertIsDisplayed()
            compose.onNodeWithText("Temps d’écran – 1h30").assertIsDisplayed()
            compose.onNodeWithText("🌬️ NE 12 km/h", substring = true).assertIsDisplayed()
            capture("life06-day-light.png")
            compose.onNodeWithTag("life06-moon-banner").performClick()
            compose.onNodeWithText("Illumination").assertIsDisplayed()
            capture("life06-moon-detail.png")
            compose.onNodeWithText("Fermer").performClick()
            compose.onNodeWithTag("life06-weather-banner").performClick()
            compose.onNodeWithText("Open-Meteo").performScrollTo().assertIsDisplayed()
            capture("life06-weather-detail.png")
            compose.onNodeWithText("Fermer").performClick()
            compose.onNodeWithText("Temps d’écran – 1h30").performClick()
            compose.onNodeWithText("Collecte automatique").assertIsDisplayed()
            capture("life06-screen-time-detail.png")
            compose.onNodeWithText("Fermer").performClick()

            compose.activity.runOnUiThread { uiPreferences.value = uiPreferences.value.copy(theme = ThemeChoice.DARK) }
            compose.waitForIdle()
            capture("life06-day-dark.png")
            compose.activity.runOnUiThread { uiPreferences.value = uiPreferences.value.copy(theme = ThemeChoice.LIGHT) }
            vm.chooseTab(CalendarTab.WEEK)
            compose.waitUntil(5_000) { vm.tab.value == CalendarTab.WEEK }
            compose.waitForIdle()
            compose.onNodeWithText("Semaine").assertIsDisplayed()
            capture("life06-week-light.png")
            vm.chooseTab(CalendarTab.MONTH)
            compose.waitUntil(5_000) { vm.tab.value == CalendarTab.MONTH }
            compose.waitForIdle()
            compose.onNodeWithText("Mois").assertIsDisplayed()
            capture("life06-month-light.png")

            compose.activity.runOnUiThread {
                compose.activity.setContent {
                    LifeStudioTheme(if (uiPreferences.value.theme == ThemeChoice.DARK) ThemeChoice.DARK else ThemeChoice.LIGHT) { AutomaticDataSettingsScreen(vm) { } }
                }
            }
            compose.waitForIdle()
            compose.onNodeWithText("Localisation de référence").assertIsDisplayed()
            capture("life06-settings-location.png")
            compose.onNodeWithText("Rechercher une ville").performTextInput("Paris")
            vm.automaticSearchResults.value = listOf(
                com.studiostefan.lifestudio.feature.automatic.CityResult("Paris", "Île-de-France", "France", 48.8566, 2.3522, "Europe/Paris")
            )
            compose.waitForIdle()
            compose.onNodeWithText("48,8566", substring = true).assertIsDisplayed()
            capture("life06-city-search.png")

            settings.setAutomaticData(AutomaticDataPreferences())
            compose.waitUntil(5_000) { !vm.automaticPreferences.value.sunEnabled && !vm.automaticPreferences.value.moonEnabled && !vm.automaticPreferences.value.weatherEnabled && !vm.automaticPreferences.value.screenTimeEnabled }
            vm.chooseTab(CalendarTab.DAY)
            compose.waitUntil(5_000) { vm.tab.value == CalendarTab.DAY }
            compose.activity.runOnUiThread {
                compose.activity.setContent { LifeStudioTheme(ThemeChoice.LIGHT) { CalendarScreen(vm, uiPreferences.value) { } } }
            }
            compose.waitForIdle()
            compose.onNodeWithTag("life06-weather-banner").assertDoesNotExist()
            capture("life06-day-no-automatic-data.png")
        } finally {
            settings.setAutomaticData(oldDataPreferences)
            com.studiostefan.lifestudio.feature.automatic.AutomaticDataScheduler.refresh(context, oldDataPreferences.weatherEnabled || oldDataPreferences.screenTimeEnabled)
            settings.setDemo(oldUserPreferences.demoMode)
            settings.setTheme(oldUserPreferences.theme)
            settings.setTab(oldUserPreferences.lastTab)
            compose.activity.runOnUiThread { compose.activity.setContent { } }
            compose.waitForIdle()
            viewModelStore.clear()
            db.close()
        }
    }

    private fun capture(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val metadata = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LifeStudio-LIFE06")
        }
        val uri = requireNotNull(context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, metadata))
        context.contentResolver.openOutputStream(uri).use { output -> requireNotNull(output).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        bitmap.recycle()
    }
}
