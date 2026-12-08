package com.studiostefan.lifestudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.pressBack
import org.junit.Rule
import org.junit.Test

class QuickCategoryDraftTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun quickCategoryDraftSurvivesEmojiCancellationAndSelection() {
        compose.onNodeWithContentDescription("Actions").performClick()
        compose.onNodeWithText("Créer un événement").performClick()
        compose.onNodeWithText("Catégorie").performClick()
        compose.onNodeWithContentDescription("Créer une catégorie").performClick()
        compose.onNodeWithTag("quick-category-name").performTextInput("Brouillon non régression")

        compose.onNodeWithText("Choisir un emoji").performClick()
        pressBack()
        compose.waitForIdle()
        compose.onNodeWithText("Créer une catégorie").assertIsDisplayed()
        compose.onNodeWithTag("quick-category-name").assertIsDisplayed()
        compose.onNodeWithText("Choisir un emoji").assertIsDisplayed()

        compose.onNodeWithText("Choisir un emoji").performClick()
        compose.onAllNodesWithText("😀")[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Créer une catégorie").assertIsDisplayed()
        compose.onNodeWithTag("quick-category-name").assertIsDisplayed()
        compose.onNodeWithText("😀  Modifier").assertIsDisplayed()

        compose.onNodeWithText("Annuler").performClick()
        compose.onNodeWithText("Catégories").assertIsDisplayed()
    }
}
