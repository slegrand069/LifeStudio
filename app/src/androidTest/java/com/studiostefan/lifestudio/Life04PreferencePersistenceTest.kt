package com.studiostefan.lifestudio

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.room.Room
import com.studiostefan.lifestudio.core.data.CalendarTab
import com.studiostefan.lifestudio.core.data.DailyReminderSettings
import com.studiostefan.lifestudio.core.data.SettingsStore
import com.studiostefan.lifestudio.core.data.ThemeChoice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class Life04PreferencePersistenceTest {
    @Test fun datastorePreferencesSurviveStoreRecreation() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<LifeStudioApplication>()
        val store = SettingsStore(app)
        val originalPreferences = store.preferences.first()
        val originalReminder = store.dailyReminder.first()
        val updatedReminder = DailyReminderSettings(true, 7, 42, setOf(1, 3, 5))
        try {
            store.setTheme(ThemeChoice.DARK)
            store.setTab(CalendarTab.MONTH)
            store.setDailyReminder(updatedReminder)
            val reopenedStore = SettingsStore(app)
            assertEquals(ThemeChoice.DARK, reopenedStore.preferences.first().theme)
            assertEquals(CalendarTab.MONTH, reopenedStore.preferences.first().lastTab)
            assertEquals(updatedReminder, reopenedStore.dailyReminder.first())
        } finally {
            store.setTheme(originalPreferences.theme)
            store.setTab(originalPreferences.lastTab)
            store.setDemo(originalPreferences.demoMode)
            store.setDailyReminder(originalReminder)
        }
    }

    @Test fun roomPersistsQuestionOrderAndCategoryVisibilityAndPriorityAfterReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "life04-prefs-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, com.studiostefan.lifestudio.core.data.AppDatabase::class.java, name).build()
        try {
            val dao = db.calendarDao()
            dao.insertFamily(com.studiostefan.lifestudio.core.data.CategoryFamilyEntity("life04-family", "Test", 1))
            dao.insertCategory(com.studiostefan.lifestudio.core.data.CategoryEntity("life04-category", "life04-family", "Test", 1, showWeekly = false, showMonthly = true, monthlyDisplayPriority = "LOW"))
            dao.insertValue(com.studiostefan.lifestudio.core.data.CategoryValueEntity("life04-value", "life04-category", "🧪", "Test", 0))
            dao.insertDailyReviewConfig(com.studiostefan.lifestudio.core.data.DailyReviewConfigEntity("life04-config", "life04-category", "QUESTION", 7, true))
            db.close()
            db = Room.databaseBuilder(context, com.studiostefan.lifestudio.core.data.AppDatabase::class.java, name).build()
            val reopened = db.calendarDao()
            val category = requireNotNull(reopened.category("life04-category"))
            assertEquals("LOW", category.monthlyDisplayPriority)
            assertEquals(false, category.showWeekly)
            assertEquals(true, category.showMonthly)
            assertEquals(7, reopened.allDailyReviewConfig().single().sortOrder)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
