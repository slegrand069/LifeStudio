package com.studiostefan.lifestudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.pressBack
import org.junit.Rule
import org.junit.Test

class DurationFieldsUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun durationCanBeEnteredAsTwoFieldsInLightTheme() = durationFieldsWorkIn("Clair")

    @Test fun durationCanBeEnteredAsTwoFieldsInDarkTheme() = durationFieldsWorkIn("Sombre")

    private fun durationFieldsWorkIn(theme: String) {
        compose.onNodeWithContentDescription("Paramètres").performClick()
        compose.onNodeWithText(theme).performClick()
        pressBack()

        compose.onNodeWithContentDescription("Actions").performClick()
        compose.onNodeWithText("Créer un événement").performClick()
        compose.onNodeWithText("Catégorie").performClick()
        compose.onNodeWithTag("category-search").performTextInput("PPC")
        compose.onNodeWithTag("category-tile-PPC").performClick()
        compose.onNodeWithText("Mesure").performScrollTo().performClick()

        val hours = compose.onNodeWithTag("duration-hours")
        val minutes = compose.onNodeWithTag("duration-minutes")
        hours.assertIsDisplayed().performTextInput("26")
        minutes.assertIsDisplayed().performTextInput("10")
        pressBack()
        compose.onNodeWithText("Heures sans limite · minutes de 0 à 59 · facultatif").assertIsDisplayed()
    }
}
