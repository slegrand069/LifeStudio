package com.studiostefan.lifestudio

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.core.designsystem.LifeStudioTheme
import com.studiostefan.lifestudio.feature.calendar.CalendarScreen
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Life08AFabTest {
    @get:Rule val compose = createComposeRule()

    @Test fun menuRendersInBothThemes() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val store = ViewModelStore()
        val repository = CalendarRepository(db)
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CalendarViewModel(repository, repository, SettingsStore(context), DemoRepository(db)) as T
        }
        val vm = ViewModelProvider(store, factory)[CalendarViewModel::class.java]
        val theme = mutableStateOf(ThemeChoice.LIGHT)
        try {
            compose.setContent { LifeStudioTheme(theme.value) { CalendarScreen(vm, UserPreferences(theme = theme.value)) {} } }
            compose.onNodeWithContentDescription("Actions").performClick()
            compose.onNodeWithText("Créer un événement").assertIsDisplayed()
            compose.onNodeWithText("Bilan quotidien").assertIsDisplayed()
            compose.onNodeWithText("Nouvelle note").assertIsDisplayed()
            compose.waitForIdle()
            capture("fab-light.png")
            compose.runOnIdle { theme.value = ThemeChoice.DARK }
            compose.waitForIdle()
            compose.onNodeWithText("Créer un événement").assertIsDisplayed()
            capture("fab-dark.png")
            compose.onNodeWithContentDescription("Fermer").performClick()
        } finally {
            store.clear()
            db.close()
        }
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = requireNotNull(instrumentation.targetContext.getExternalFilesDir("life08a"))
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(directory, name).outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }
}
