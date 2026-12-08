package com.studiostefan.lifestudio.domain.catalog

import com.studiostefan.lifestudio.core.data.CategoryEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryCatalogRulesTest {
    @Test fun countReflectsPersistedRowsAndPreservesEmptyFamilies() {
        val categories = listOf(
            CategoryEntity("c1", "family-a", "Alpha", 0),
            CategoryEntity("c2", "family-a", "Beta", 1),
            CategoryEntity("c3", "family-b", "Gamma", 2)
        )

        assertEquals(2, familyCategoryCount("family-a", categories))
        assertEquals(1, familyCategoryCount("family-b", categories))
        assertEquals(0, familyCategoryCount("family-empty", categories))
        assertEquals(2, familyCategoryCount("family-a", categories + CategoryEntity("retired", "family-a", "Retired", 3, isEnabled = false)))
    }
}
