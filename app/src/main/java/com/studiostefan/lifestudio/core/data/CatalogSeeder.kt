package com.studiostefan.lifestudio.core.data

import android.content.res.AssetManager
import androidx.room.withTransaction
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.text.Normalizer
import java.util.UUID

data class CatalogDefinition(val families: List<SeedFamily>)
data class CatalogConflict(val categoryName: String, val familyName: String)
data class SeedFamily(val key: String, val label: String, val order: Int, val categories: List<SeedCategory>)
data class SeedCategory(
    val key: String, val familyKey: String, val name: String, val emoji: String, val order: Int,
    val values: List<SeedValue>, val measureType: String?, val measureUnit: String?,
    val measureRequired: Boolean, val systemRequired: Boolean
)
data class SeedValue(val key: String, val label: String, val emoji: String, val order: Int)

object CatalogSeeder {
    private const val ASSET_PATH = "catalog/lifestudio_initial.json"

    /** Exact IDs emitted by the LIFE02A seed before the validated JSON catalogue was supplied. */
    private val legacyCategoryKeys = setOf(
        "day_quality", "mood", "energy", "walk", "cycling", "swimming", "running", "hiking", "yoga",
        "strength", "gym", "badminton", "skating", "roller", "table_tennis", "coloring", "drawing",
        "painting", "photography", "music", "work_from_home", "tea", "restaurant", "groceries", "other"
    )

    fun stableId(kind: String, key: String): String = UUID.nameUUIDFromBytes(
        "com.studiostefan.lifestudio:$kind:$key".toByteArray(StandardCharsets.UTF_8)
    ).toString()

    fun readDefinition(assets: AssetManager): CatalogDefinition {
        val json = assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        val families = json.getJSONArray("families")
        val parsedFamilies = (0 until families.length()).map { familyIndex ->
            val family = families.getJSONObject(familyIndex)
            val categories = family.getJSONArray("categories")
            val parsedCategories = (0 until categories.length()).map { categoryIndex ->
                val category = categories.getJSONObject(categoryIndex)
                val values = category.getJSONArray("values")
                val parsedValues = (0 until values.length()).map { valueIndex ->
                    val value = values.getJSONObject(valueIndex)
                    SeedValue(value.getString("key"), value.getString("label"), value.getString("emoji"), value.getInt("order"))
                }
                val measure = category.optJSONObject("measure")
                val type = measure?.optString("type")?.takeIf(String::isNotBlank)?.uppercase()
                require(type == null || type in setOf("INTEGER", "DECIMAL", "DURATION")) {
                    "Type de mesure invalide pour ${category.getString("key")}: $type"
                }
                SeedCategory(
                    key = category.getString("key"), familyKey = family.getString("key"),
                    name = category.getString("label"), emoji = category.getString("emoji"),
                    order = category.getInt("order"), values = parsedValues,
                    measureType = type, measureUnit = measure?.optString("unit")?.takeIf(String::isNotBlank),
                    measureRequired = measure?.optBoolean("required", false) ?: false,
                    systemRequired = category.optBoolean("systemRequired", false)
                )
            }
            SeedFamily(family.getString("key"), family.getString("label"), family.getInt("order"), parsedCategories)
        }
        validate(parsedFamilies)
        return CatalogDefinition(parsedFamilies)
    }

    private fun validate(families: List<SeedFamily>) {
        require(families.map { it.key }.distinct().size == families.size) { "Clés de familles dupliquées." }
        val categories = families.flatMap { it.categories }
        require(categories.map { it.key }.distinct().size == categories.size) { "Clés de catégories dupliquées." }
        val values = categories.flatMap { it.values }
        require(values.map { it.key }.distinct().size == values.size) { "Clés de valeurs dupliquées." }
        require(categories.all { it.values.isNotEmpty() && it.values.all { value -> value.emoji.isNotBlank() } }) {
            "Chaque catégorie doit fournir au moins une valeur et un emoji."
        }
        require(families.size == 22 && categories.size == 311 && categories.count { it.values.size > 1 } == 20 &&
            categories.count { it.measureType != null } == 86) { "Le référentiel n’a pas les volumes validés LIFE02A.1." }
    }

    suspend fun seed(db: AppDatabase, assets: AssetManager): List<CatalogConflict> {
        // Parse and validate before opening the transaction so malformed assets cannot partially seed data.
        val definition = readDefinition(assets)
        val conflicts = mutableListOf<CatalogConflict>()
        db.withTransaction {
            val dao = db.calendarDao()
            val priorFamilies = dao.allFamilies()
            val priorCategories = dao.allCategories()
            val priorValues = dao.allValues()
            val eventsByValue = priorValues.associate { it.id to dao.eventCountForValue(it.id) }
            val familyIds = mutableMapOf<String, String>()
            definition.families.forEach { family ->
                val existing = priorFamilies.firstOrNull { it.seedKey == family.key }
                    ?: priorFamilies.firstOrNull { it.systemCode == "family:${family.key}" }
                    ?: priorFamilies.firstOrNull { CanonicalNames.of(it.name) == CanonicalNames.of(family.label) }
                val entity = CategoryFamilyEntity(
                    id = existing?.id ?: stableId("family", family.label), name = family.label, priority = family.order,
                    systemCode = existing?.systemCode ?: "family:${family.key}", seedKey = family.key
                )
                if (existing == null) dao.insertFamily(entity) else dao.updateFamily(entity)
                familyIds[family.key] = entity.id
            }

            val matchedCategoryIds = mutableSetOf<String>()
            val matchedValueIds = mutableSetOf<String>()
            definition.families.forEach { family ->
                val familyId = familyIds.getValue(family.key)
                family.categories.forEach categoryLoop@{ seed ->
                    val normalized = CanonicalNames.of(seed.name)
                    val existing = priorCategories.firstOrNull { it.seedKey == seed.key }
                        ?: priorCategories.firstOrNull { it.systemCode == "category:${seed.key}" }
                        ?: priorCategories.firstOrNull { it.id == stableId("category", seed.key) }
                        ?: priorCategories.firstOrNull {
                            it.familyId == familyId && it.normalizedName == normalized &&
                                (it.systemCode != null || legacyCategoryKeys.any { legacy -> it.id == stableId("category", legacy) })
                        }
                    val conflictingPersonalCategory = priorCategories.firstOrNull {
                        it.familyId == familyId && it.normalizedName == normalized && it.id !in matchedCategoryIds &&
                            it.seedKey == null && it.systemCode == null && legacyCategoryKeys.none { legacy -> it.id == stableId("category", legacy) }
                    }
                    if (conflictingPersonalCategory != null) {
                        conflicts += CatalogConflict(seed.name, family.label)
                        return@categoryLoop
                    }
                    val entity = CategoryEntity(
                        id = existing?.id ?: stableId("category", seed.key), familyId = familyId,
                        name = seed.name, priority = seed.order,
                        showWeekly = existing?.showWeekly ?: true, showMonthly = existing?.showMonthly ?: true,
                        systemCode = existing?.systemCode ?: if (seed.systemRequired) "category:${seed.key}" else null,
                        normalizedName = normalized, seedKey = seed.key, isEnabled = true,
                        measureType = seed.measureType, measureUnit = seed.measureUnit,
                        measureRequired = seed.measureRequired,
                        monthlyDisplayPriority = existing?.monthlyDisplayPriority ?: "NORMAL"
                    )
                    if (existing == null) dao.insertCategory(entity) else dao.updateCategory(entity)
                    matchedCategoryIds += entity.id

                    val oldCategoryValues = priorValues.filter { it.categoryId == entity.id }
                    seed.values.forEach { value ->
                        val oldValue = oldCategoryValues.firstOrNull { it.seedKey == value.key }
                            ?: oldCategoryValues.firstOrNull { it.systemCode == "value:${value.key}" }
                            ?: oldCategoryValues.firstOrNull {
                                CanonicalNames.of(it.meaning) == CanonicalNames.of(value.label) && it.isEnabled
                            }
                        val valueEntity = CategoryValueEntity(
                            id = oldValue?.id ?: stableId("value", value.key), categoryId = entity.id,
                            emoji = value.emoji, meaning = value.label, priority = value.order,
                            systemCode = oldValue?.systemCode, seedKey = value.key, isEnabled = true
                        )
                        if (oldValue == null) dao.insertValue(valueEntity) else dao.updateValue(valueEntity)
                        matchedValueIds += valueEntity.id
                    }
                }
            }

            // Retire only rows known to come from the old deterministic seed. Keep any referenced rows hidden
            // so historical events retain their foreign keys; do not touch genuinely user-created categories.
            val legacyIds = legacyCategoryKeys.map { stableId("category", it) }.toSet()
            priorCategories.filter { it.id in legacyIds && it.id !in matchedCategoryIds }.forEach { category ->
                val categoryValues = priorValues.filter { it.categoryId == category.id }
                val hasHistory = categoryValues.any { (eventsByValue[it.id] ?: 0) > 0 }
                if (hasHistory) {
                    dao.updateCategory(category.copy(isEnabled = false))
                    categoryValues.forEach { value ->
                        if ((eventsByValue[value.id] ?: 0) > 0) dao.updateValue(value.copy(isEnabled = false))
                        else dao.deleteValue(value.id)
                    }
                } else {
                    categoryValues.forEach { dao.deleteValue(it.id) }
                    dao.deleteCategory(category.id)
                }
            }
            // Obsolete values of matched legacy seed categories are hidden if referenced, otherwise removed.
            priorValues.filter { it.categoryId in matchedCategoryIds && it.id !in matchedValueIds }.forEach { value ->
                if ((eventsByValue[value.id] ?: 0) > 0) dao.updateValue(value.copy(isEnabled = false)) else dao.deleteValue(value.id)
            }
        }
        return conflicts
    }
}

object CanonicalNames {
    fun of(value: String): String = Normalizer.normalize(value.trim().lowercase(java.util.Locale.ROOT), Normalizer.Form.NFD)
        .filter { Character.getType(it).toInt() != Character.NON_SPACING_MARK.toInt() }
}
