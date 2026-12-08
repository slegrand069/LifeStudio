package com.studiostefan.lifestudio.domain.catalog

import com.studiostefan.lifestudio.core.data.CategoryEntity

/** Count all persisted categories in a family, independently of any active search filter. */
fun familyCategoryCount(familyId: String, categories: List<CategoryEntity>): Int =
    categories.count { it.familyId == familyId && it.isEnabled }
