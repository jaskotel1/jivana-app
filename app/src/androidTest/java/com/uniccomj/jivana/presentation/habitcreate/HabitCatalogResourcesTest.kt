package com.uniccomj.jivana.presentation.habitcreate

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitCatalogResourcesTest {
    @Test
    fun categoriesAndTemplatesHaveDistinctNonEmptyEnglishAndPolishTranslations() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val english = context.forLocale(Locale.ENGLISH)
        val polish = context.forLocale(Locale.forLanguageTag("pl"))
        val ids = HabitCatalog.flatMap { category ->
            listOf(category.title) + category.templates.flatMap { template ->
                listOfNotNull(template.name, template.description)
            }
        }
        for (id in ids) {
            val en = english.getString(id)
            val pl = polish.getString(id)
            assertTrue(en.isNotBlank())
            assertTrue(pl.isNotBlank())
            assertNotEquals(en, pl)
        }
    }

    @Test
    fun searchMatchesOnlyNamesInTheCurrentLocale() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val english = context.forLocale(Locale.ENGLISH)
        val polish = context.forLocale(Locale.forLanguageTag("pl"))
        val englishName: (HabitTemplate) -> String = { english.getString(it.name) }
        val polishName: (HabitTemplate) -> String = { polish.getString(it.name) }

        assertEquals(
            "workout",
            searchHabitCatalog("  TRENING  ", polishName).single().templates.single().id
        )
        assertEquals(
            "workout",
            searchHabitCatalog("  WORK ", englishName).single().templates.single().id
        )
        assertEquals(
            "avoid_snacking",
            searchHabitCatalog("podjadania", polishName).single().templates.single().id
        )
        assertEquals(
            "regular_sleep",
            searchHabitCatalog("sleep", englishName).single().templates.single().id
        )
        assertTrue(searchHabitCatalog("workout", polishName).isEmpty())
        assertTrue(searchHabitCatalog("podjadania", englishName).isEmpty())
        assertTrue(searchHabitCatalog("unplanned", englishName).isEmpty())
    }

    private fun Context.forLocale(locale: Locale): Context {
        val configuration = Configuration(resources.configuration).apply { setLocale(locale) }
        return createConfigurationContext(configuration)
    }
}
