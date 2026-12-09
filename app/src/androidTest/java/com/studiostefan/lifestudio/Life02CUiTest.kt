package com.studiostefan.lifestudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class Life02CUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun weekdayRecurrenceHidesIntervalAndEventSectionsAreAvailable() {
        compose.onNodeWithContentDescription("Actions").performClick()
        compose.onNodeWithText("Créer un événement").performClick()
        compose.onNodeWithText("Récurrence").performClick()
        compose.onNodeWithText("Du lundi au vendredi").performClick()
        compose.onNodeWithText("Jours fériés compris").assertIsDisplayed()
        compose.onNodeWithText("Intervalle").assertDoesNotExist()
        compose.onNodeWithText("Appliquer").performClick()
        compose.onNodeWithText("Localisation").performScrollTo().performClick()
        compose.onNodeWithText("Nom du lieu ou adresse").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Priorité d’affichage").performScrollTo().performClick()
        compose.onNodeWithText("Cette priorité concerne uniquement la vue mensuelle.").performScrollTo().assertIsDisplayed()
    }

    @Test fun monthlyPrioritySettingsDestinationIsReachable() {
        compose.onNodeWithContentDescription("Paramètres").performClick()
        compose.onNodeWithText("Priorités mensuelles").performClick()
        compose.onNodeWithText("Rechercher une catégorie").assertIsDisplayed()
    }
}
