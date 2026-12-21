package com.uniccomj.jivana.presentation.message

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class JiveMessageResourcesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun allVariantsResolveInBothLanguagesAndFormatTheStartDate() {
        val english = localized(Locale.ENGLISH)
        val polish = localized(Locale.forLanguageTag("pl"))
        for (family in JiveMessageFamily.entries) {
            for (index in family.resources.indices) {
                val date = LocalDate.of(2027, 1, 4)
                    .takeIf { family == JiveMessageFamily.SCHEDULED_DATE }
                val selection = JiveMessageSelection(family, index, date)
                val en = selection.text(english)
                val pl = selection.text(polish)
                assertFalse(en.isBlank() || pl.isBlank())
                assertFalse(en.contains("%1") || pl.contains("%1"))
                assertNotEquals(selection.variantId, en, pl)
            }
        }
        val returned = JiveMessageCatalog.fallback(JiveMessageFamily.RETURN)
        assertEquals(
            "No dobra, już się nie gniewam. Fajnie znów Cię widzieć!",
            returned.text(polish)
        )
        assertEquals(
            "All right, I’m done sulking. It’s good to see you again!",
            returned.text(english)
        )
    }

    private fun localized(locale: Locale): Context = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
    )
}
