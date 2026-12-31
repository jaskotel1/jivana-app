package com.uniccomj.jivana.core.ui.components

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.core.ui.theme.configureJivanaSystemBars
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Test-only fixtures. No gallery, fake data or navigation destinations enter the app. */
class DesignSystemTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private var locale by mutableStateOf("pl")
    private var scale by mutableStateOf(1f)
    private var section by mutableStateOf(0)
    private var selected by mutableStateOf(MainTab.Progress)
    private var weekly by mutableStateOf(true)
    private var target by mutableStateOf(3)
    private var dialog by mutableStateOf(false)
    private var confirmed = 0

    @Test
    fun representativeComponentsHaveNoClippedTextInBothLocalesAtThreeScales() {
        showFixture()
        for (language in listOf("pl", "en")) {
            for (fontScale in listOf(1f, 1.3f, 2f)) {
                for (page in 0..3) {
                    compose.runOnIdle {
                        locale = language
                        scale = fontScale
                        section = page
                    }
                    compose.waitForIdle()
                    save("${language}_${fontScale}_section$page")
                    assertNoTextOverflow()
                    compose.onNodeWithTag("last").performScrollTo()
                    save("${language}_${fontScale}_section${page}_bottom")
                }
            }
        }
    }

    @Test
    fun selectionDisabledActionsAndDialogCancellationExposeTheirState() {
        showFixture()
        compose.onNodeWithTag("busy").assertIsNotEnabled()
        compose.onNodeWithTag("disabled").assertIsNotEnabled()
        compose.onNodeWithText("Postęp").assertIsSelected()
        compose.onNodeWithText("Jive").performClick().assertIsSelected()
        compose.runOnIdle { section = 2 }
        compose.onNodeWithTag("habit_weekly").assertIsSelected()
        compose.onNodeWithTag("habit_daily").performClick().assertIsSelected()
        compose.runOnIdle {
            section = 3
            scale = 2f
        }
        compose.onNodeWithTag("open_dialog").performScrollTo()
            .performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        compose.onNodeWithTag("open_dialog").performClick()
        assertNoTextOverflow()
        save("dialog_pl_2")
        compose.onNodeWithText("Anuluj").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(0, confirmed)
            assertFalse(dialog)
        }
        compose.onNodeWithTag("open_dialog").performScrollTo().performClick()
        compose.onNodeWithTag("confirm").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, confirmed) }
    }

    @Test
    fun weeklyGoalLabelsHaveSpaceAndEveryTargetRemainsReachable() {
        showFixture()
        val labels = listOf(
            Triple("pl", "Cel tygodniowy", "3 razy"),
            Triple("en", "Weekly goal", "3 times")
        )
        for ((language, heading, value) in labels) {
            for (fontScale in listOf(1f, 2f)) {
                compose.runOnIdle {
                    locale = language
                    scale = fontScale
                    section = 2
                }
                val title = compose.onNodeWithText(heading).performScrollTo()
                    .getUnclippedBoundsInRoot()
                val count = compose.onNodeWithText(value).getUnclippedBoundsInRoot()
                val separated = if (count.top >= title.bottom) {
                    count.top - title.bottom >= JivanaSpacing.ExtraSmall
                } else {
                    count.left - title.right >= JivanaSpacing.Small
                }
                assertTrue("$language at ${fontScale}x: $title and $count", separated)
                for (target in 1..7) {
                    val chip = compose.onNodeWithTag("habit_target_$target").performScrollTo()
                    val size = chip.fetchSemanticsNode().size
                    val density = compose.activity.resources.displayMetrics.density
                    val minimumPx = (JivanaSpacing.TouchTarget.value * density).roundToInt()
                    assertTrue(
                        "$target: $size",
                        size.width >= minimumPx && size.height >= minimumPx
                    )
                    chip.performClick().assertIsSelected()
                }
                compose.runOnIdle { target = 3 }
            }
        }
    }

    @Test
    fun filledButtonRetainsContrastWhenPressedAndShowsKeyboardFocus() {
        showFixture()
        val button = compose.onNodeWithTag("primary")
        button.performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        save("button_focus")
        button.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(150)
        val bitmap = button.captureToImage().asAndroidBitmap()
        saveBitmap("button_pressed", bitmap)
        val colors = mutableMapOf<Int, Int>()
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                colors[pixel] = (colors[pixel] ?: 0) + 1
            }
        }
        val background = colors.maxBy { it.value }.key
        assertTrue(
            "Pressed CTA contrast",
            contrast(background, android.graphics.Color.WHITE) >= 4.5
        )
        button.performTouchInput { up() }
    }

    private fun showFixture() {
        compose.runOnUiThread { compose.activity.configureJivanaSystemBars() }
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                setLocales(LocaleList(Locale.forLanguageTag(this@DesignSystemTest.locale)))
                fontScale = scale
            }
            val localized = compose.activity.createConfigurationContext(configuration)
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalResources provides localized.resources,
                LocalConfiguration provides configuration,
                LocalDensity provides Density(LocalDensity.current.density, scale)
            ) { JivanaTheme { Fixture() } }
        }
    }

    @Composable
    private fun Fixture() {
        val scroll = remember(locale, scale, section) { ScrollState(0) }
        Scaffold(
            topBar = { AppTopBar(stringResource(R.string.habit_create_title), {}) },
            bottomBar = { BottomNavigationBar(selected, { selected = it }) }
        ) { padding ->
            Column(
                Modifier.padding(padding).width(320.dp).fillMaxSize()
                    .verticalScroll(scroll).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (section) {
                    0 -> Buttons()
                    1 -> Cards()
                    2 -> Inputs()
                    3 -> States()
                }
                Text(stringResource(R.string.habit_catalog_back), Modifier.testTag("last"))
            }
        }
        if (dialog) {
            ConfirmationDialog(
                title = stringResource(R.string.habit_archive),
                message = stringResource(R.string.habit_archive_confirmation, longName()),
                confirmLabel = stringResource(R.string.habit_archive),
                onConfirm = {
                    confirmed++
                    dialog = false
                },
                onDismiss = { dialog = false },
                destructive = true,
                confirmModifier = Modifier.testTag("confirm")
            )
        }
    }

    @Composable
    private fun Buttons() {
        PrimaryButton(stringResource(R.string.habit_resume), {
        }, Modifier.fillMaxWidth().testTag("primary"))
        SecondaryButton(stringResource(R.string.habit_retry), {}, Modifier.fillMaxWidth())
        DestructiveButton(stringResource(R.string.habit_archive), {}, Modifier.fillMaxWidth())
        PrimaryButton(stringResource(R.string.habit_saving), {
        }, Modifier.testTag("busy"), busy = true)
        PrimaryButton(stringResource(R.string.habit_resume), {
        }, Modifier.testTag("disabled"), enabled = false)
    }

    @Composable
    private fun Cards() {
        HabitCard(longName()) {
            StatusChip(stringResource(R.string.habit_paused), tone = StatusTone.Warning)
        }
        CycleProgressCard(
            stringResource(R.string.habit_cycle_start),
            stringResource(R.string.habit_cycle_day, 17, 60),
            17f / 60,
            stringResource(R.string.habit_paused)
        )
        WeeklyProgressCard(
            stringResource(R.string.habit_weekly_goal),
            stringResource(R.string.habit_weekly_goal_number, 3),
            stringResource(R.string.habit_period_pending)
        )
        JiveConditionCard("Jive") { Text(stringResource(R.string.home_jive_hidden)) }
        StatusChip(stringResource(R.string.habit_period_full), tone = StatusTone.Success)
        StatusChip(stringResource(R.string.habit_save_error), tone = StatusTone.Error)
    }

    @Composable
    private fun Inputs() {
        JivanaTextField(
            longName(),
            {},
            stringResource(R.string.habit_name),
            errorMessage = stringResource(R.string.habit_name_required)
        )
        JivanaTextField(longName(), {}, stringResource(R.string.habit_name), enabled = false)
        FrequencySelector(weekly, target, { weekly = it }, { target = it })
        HabitCalendarDay("13.12.2026", stringResource(R.string.habit_period_pending), true, {})
    }

    @Composable
    private fun States() {
        LoadingState(stringResource(R.string.habit_loading))
        EmptyState(
            stringResource(R.string.ds_empty_title),
            stringResource(R.string.ds_empty_description)
        )
        ErrorState(stringResource(R.string.habit_save_error)) {
            SecondaryButton(stringResource(R.string.habit_retry), {})
        }
        SecondaryButton(stringResource(R.string.habit_archive), {
            dialog = true
        }, Modifier.testTag("open_dialog"))
    }

    @Composable
    private fun longName() = if (locale ==
        "pl"
    ) {
        "Czytać książkę każdego wieczoru — żółć i źdźbło"
    } else {
        "Read a book every evening before going to sleep"
    }

    private fun assertNoTextOverflow() {
        val density = compose.activity.resources.displayMetrics.density
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
            .fetchSemanticsNodes().forEach { node ->
                // Off-screen controls are clipped by the scroll viewport; their full layout
                // dimensions, rather than visible bounds, define the touch target.
                val size = node.size
                assertTrue(
                    "Small touch target ${size.width}x${size.height}: ${node.config}",
                    size.width >= 48 * density - 1 && size.height >= 48 * density - 1
                )
            }
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
        for (i in 0 until nodes.fetchSemanticsNodes().size) {
            nodes[i].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                val layouts = mutableListOf<TextLayoutResult>()
                action(layouts)
                layouts.forEach { layout ->
                    val clipped =
                        layout.didOverflowHeight || (0 until layout.lineCount).any { line ->
                            layout.isLineEllipsized(line) ||
                                layout.getLineRight(line) > layout.size.width + 1f ||
                                layout.getLineLeft(line) < -1f
                        }
                    assertFalse(
                        "Clipped $locale/$scale/$section: ${layout.layoutInput.text} " +
                            "size=${layout.size} heightOverflow=${layout.didOverflowHeight} " +
                            "lines=${(0 until layout.lineCount).map {
                                layout.getLineLeft(it) to layout.getLineRight(it)
                            }}",
                        clipped
                    )
                }
            }
        }
    }

    private fun save(name: String) {
        compose.waitForIdle()
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        try {
            saveBitmap(name, bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private fun saveBitmap(name: String, bitmap: Bitmap) {
        val folder = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "jiv102/components"
        ).apply {
            mkdirs()
        }
        println("JIV102 screenshot: ${folder.absolutePath}/$name.png")
        File(folder, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun contrast(a: Int, b: Int): Double {
        fun luminance(color: Int): Double {
            fun channel(value: Int): Double {
                val s = value / 255.0
                return if (s <= 0.04045) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * channel(android.graphics.Color.red(color)) +
                0.7152 * channel(android.graphics.Color.green(color)) +
                0.0722 * channel(android.graphics.Color.blue(color))
        }
        val values = listOf(luminance(a), luminance(b)).sorted()
        return (values.last() + 0.05) / (values.first() + 0.05)
    }
}
