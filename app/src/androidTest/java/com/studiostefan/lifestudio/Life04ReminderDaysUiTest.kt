package com.studiostefan.lifestudio

import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.core.data.ThemeChoice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Life04ReminderDaysUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun sevenDayTogglesStayIndependentAndAccessibleInBothThemes() = runBlocking {
        val settings = (compose.activity.application as LifeStudioApplication).settings
        val original = settings.preferences.first().theme
        val originalReminder = settings.dailyReminder.first()
        try {
            settings.setTheme(ThemeChoice.LIGHT)
            settings.setDailyReminder(originalReminder.copy(weekdays = (1..7).toSet()))
            compose.onNodeWithContentDescription("Paramètres").performClick()
            compose.onNodeWithText("Bilan quotidien").performClick()
            compose.onNodeWithText("Rappel").performClick()
            compose.onNodeWithText("Jours de rappel").assertIsDisplayed()
            (1..7).forEach { compose.onNodeWithTag("reminder-day-$it").assertIsDisplayed().assertIsSelected() }

            compose.onNodeWithTag("reminder-day-5").performClick().assertIsNotSelected()
            compose.onNodeWithTag("reminder-day-1").assertIsSelected()
            compose.onNodeWithTag("reminder-day-5").performClick().assertIsSelected()
            capture("life04a-reminder-days-light.png")

            settings.setTheme(ThemeChoice.DARK)
            compose.waitForIdle()
            (1..7).forEach { compose.onNodeWithTag("reminder-day-$it").assertIsDisplayed() }
            capture("life04a-reminder-days-dark.png")
        } finally {
            settings.setTheme(original)
            settings.setDailyReminder(originalReminder)
        }
    }

    private fun capture(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val screenshot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val metadata = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LifeStudio-LIFE04A")
        }
        val uri = requireNotNull(context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, metadata))
        context.contentResolver.openOutputStream(uri).use { output -> requireNotNull(output).use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        screenshot.recycle()
    }
}
