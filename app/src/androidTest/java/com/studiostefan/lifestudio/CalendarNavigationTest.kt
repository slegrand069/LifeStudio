package com.studiostefan.lifestudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class CalendarNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun tabsAndFunctionalSettingsDestinationAreAvailable() {
        compose.onNodeWithText("LifeStudio").assertIsDisplayed()
        compose.onNodeWithText("Jour").assertIsDisplayed()
        compose.onNodeWithText("Semaine").assertIsDisplayed()
        compose.onNodeWithText("Mois").assertIsDisplayed()
        compose.onNodeWithText("Semaine").performClick()
        compose.onNodeWithText("12").assertIsDisplayed()
        compose.onNodeWithContentDescription("Paramètres").performClick()
        compose.onNodeWithText("Automatique selon Android").assertIsDisplayed()
        compose.onNodeWithText("Données de démonstration").assertIsDisplayed()
    }
}
