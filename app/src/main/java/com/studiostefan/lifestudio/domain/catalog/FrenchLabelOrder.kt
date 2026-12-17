package com.studiostefan.lifestudio.domain.catalog

import java.text.Collator
import java.util.Locale

/** French alphabetical order, including accents and ignoring case. */
fun frenchLabelComparator(): Comparator<String> {
    val collator = Collator.getInstance(Locale.FRANCE).apply { strength = Collator.SECONDARY }
    return Comparator { first, second -> collator.compare(first, second) }
}
