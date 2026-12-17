package com.studiostefan.lifestudio.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrenchLabelOrderTest {
    @Test fun sortsFrenchLabelsIgnoringCaseAndRespectingAccents() {
        val order = frenchLabelComparator()
        assertEquals(0, order.compare("École", "éCOLE"))
        assertTrue(order.compare("Ecole", "École") < 0)
        assertEquals(listOf("Badminton", "École", "Marche"), listOf("Marche", "École", "Badminton").sortedWith(order))
    }
}
