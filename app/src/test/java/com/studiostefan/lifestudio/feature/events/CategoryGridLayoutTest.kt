package com.studiostefan.lifestudio.feature.events

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryGridLayoutTest {
    @Test fun fiveColumnsAtReferenceWidthsAndSixOnWiderScreens() {
        assertEquals(5, CategoryGridLayout.columnsForWidthDp(360f))
        assertEquals(5, CategoryGridLayout.columnsForWidthDp(393f))
        assertEquals(5, CategoryGridLayout.columnsForWidthDp(431.9f))
        assertEquals(6, CategoryGridLayout.columnsForWidthDp(432f))
        assertEquals(6, CategoryGridLayout.columnsForWidthDp(480f))
    }

    @Test fun longStudioNamesUseDisplayOnlyShortLabels() {
        assertEquals("CalcStudio / Pro", CategoryGridLayout.displayLabel("CalcStudioPro"))
        assertEquals("MathsLab / Studio", CategoryGridLayout.displayLabel("MathsLabStudio"))
        assertEquals("Subtitle / Studio", CategoryGridLayout.displayLabel("SubtitleStudio"))
        assertEquals("Une catégorie", CategoryGridLayout.displayLabel("Une catégorie"))
    }
}
