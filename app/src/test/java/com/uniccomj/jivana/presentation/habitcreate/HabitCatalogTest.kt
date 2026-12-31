package com.uniccomj.jivana.presentation.habitcreate

import com.uniccomj.jivana.R
import com.uniccomj.jivana.domain.model.HabitSchedule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HabitCatalogTest {
    @Test
    fun `catalog groups all eighteen templates under stable unique identifiers`() {
        val expected = mapOf(
            "health" to listOf(
                "drink_water",
                "eat_healthy",
                "limit_sweets",
                "eat_vegetables",
                "avoid_snacking",
                "regular_sleep"
            ),
            "activity" to listOf("walk", "workout", "run", "stretch"),
            "growth" to listOf("read", "learn_language", "meditate", "learn_skill"),
            "everyday" to listOf("tidy_up", "limit_phone", "plan_day", "journal")
        )
        val actual = HabitCatalog.associate { category ->
            category.id to category.templates.map { it.id }
        }
        assertEquals(expected.toList(), actual.toList())
        val ids = HabitCatalog.flatMap { category -> category.templates.map { it.id } }
        assertEquals(18, ids.size)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `approved icon resources are keyed to the stable category identifiers`() {
        assertEquals(
            mapOf(
                "health" to R.drawable.ic_catalog_category_health,
                "activity" to R.drawable.ic_catalog_category_activity,
                "growth" to R.drawable.ic_catalog_category_growth,
                "everyday" to R.drawable.ic_catalog_category_everyday
            ),
            HabitCatalog.associate { it.id to it.icon }
        )
    }

    @Test
    fun `search preserves group order and removes empty groups`() {
        val groups = searchHabitCatalog("  MATCH  ") {
            if (it.id in listOf("eat_healthy", "run", "learn_skill")) "A match" else it.id
        }
        assertEquals(listOf("health", "activity", "growth"), groups.map { it.id })
        assertEquals(
            listOf("eat_healthy", "run", "learn_skill"),
            groups.flatMap { it.templates }.map { it.id }
        )
        assertEquals(HabitCatalog, searchHabitCatalog("  ") { error("Unexpected filter") })
        assertTrue(searchHabitCatalog("absent") { it.id }.isEmpty())
    }

    @Test
    fun `catalog suggests daily habits and supported weekly targets`() {
        val templates = HabitCatalog.flatMap { it.templates }
        assertTrue(templates.any { it.suggestedWeeklyTarget == null })
        val weekly = templates.mapNotNull { template ->
            template.suggestedWeeklyTarget?.let { template.id to HabitSchedule.WeeklyTarget(it) }
        }.toMap()
        assertEquals(
            mapOf("workout" to 3, "run" to 2, "learn_language" to 4, "learn_skill" to 3),
            weekly.mapValues { it.value.completionsPerWeek }
        )
    }
}
