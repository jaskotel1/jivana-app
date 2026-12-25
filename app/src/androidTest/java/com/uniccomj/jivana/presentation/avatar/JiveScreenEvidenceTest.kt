package com.uniccomj.jivana.presentation.avatar

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.LocaleList
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.BottomNavigationBar
import com.uniccomj.jivana.core.ui.components.MainTab
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.core.ui.theme.configureJivanaSystemBars
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveEnergy
import com.uniccomj.jivana.domain.model.JiveMood
import com.uniccomj.jivana.domain.model.JiveSleepiness
import com.uniccomj.jivana.presentation.navigation.NavigationTopBar
import java.io.File
import java.util.Locale
import org.junit.Rule
import org.junit.Test

/** Emulator evidence rendered from the production Jive screen and navigation components. */
class JiveScreenEvidenceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureApprovedStates() {
        var state by mutableStateOf(visibleState())
        compose.mainClock.autoAdvance = false
        show(state = { state }, language = "pl", fontScale = 1f)

        settle()
        capture("pl/visible")
        compose.runOnIdle {
            state = JiveScreenState(
                condition = JiveCondition(
                    mood = JiveMood.SAD,
                    energy = JiveEnergy.VERY_TIRED,
                    sleepiness = JiveSleepiness.VERY_SLEEPY
                ),
                hasHistory = true,
                loading = false
            )
        }
        settle()
        capture("pl/different-condition")
        compose.runOnIdle {
            state = JiveScreenState(
                condition = JiveCondition(
                    mood = JiveMood.NEUTRAL,
                    energy = JiveEnergy.TIRED,
                    sleepiness = JiveSleepiness.SLEEPING
                ),
                hasHistory = true,
                loading = false
            )
        }
        settle()
        capture("pl/sleeping")
        compose.runOnIdle {
            state = JiveScreenState(
                condition = JiveCondition(
                    mood = JiveMood.DEVASTATED,
                    energy = JiveEnergy.EXHAUSTED,
                    sleepiness = JiveSleepiness.VERY_SLEEPY,
                    hidden = true
                ),
                hasHistory = true,
                loading = false
            )
        }
        settle()
        capture("pl/hidden")
        compose.runOnIdle {
            state = JiveScreenState(
                condition = JiveCondition(),
                hasHistory = false,
                loading = false
            )
        }
        settle()
        capture("pl/no-history")
        compose.onNodeWithTag("jive_scroll").performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, 10_000f)
        }
        settle()
        capture("pl/full-card")
        for (dimension in listOf("mood", "energy", "sleepiness")) {
            val icon = compose.onNodeWithTag("jive_${dimension}_illustration")
            saveBitmap("icons/$dimension", icon.captureToImage().asAndroidBitmap())
        }
    }

    @Test
    fun capturePolishAtNarrowWidthAndLargeText() {
        captureNarrowLargeText("pl")
    }

    @Test
    fun captureEnglishAtNarrowWidthAndLargeText() {
        captureNarrowLargeText("en")
    }

    private fun captureNarrowLargeText(language: String) {
        show(
            state = {
                JiveScreenState(
                    condition = JiveCondition(
                        mood = JiveMood.DEVASTATED,
                        energy = JiveEnergy.EXHAUSTED,
                        sleepiness = JiveSleepiness.SLEEPING,
                        hidden = true
                    ),
                    hasHistory = true,
                    loading = false
                )
            },
            language = language,
            fontScale = 2f
        )
        capture("$language/narrow-320dp-200-text-scene")
        compose.onNodeWithTag("jive_condition_card").performScrollTo()
        capture("$language/narrow-320dp-200-text")
        compose.onNodeWithTag("jive_back_to_habit").performScrollTo()
        capture("$language/narrow-320dp-200-text-bottom")
    }

    private fun show(state: () -> JiveScreenState, language: String, fontScale: Float) {
        compose.runOnUiThread { compose.activity.configureJivanaSystemBars() }
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                setLocales(LocaleList(Locale.forLanguageTag(language)))
                this.fontScale = fontScale
            }
            val localized = compose.activity.createConfigurationContext(configuration)
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalResources provides localized.resources,
                LocalConfiguration provides configuration,
                LocalDensity provides Density(LocalDensity.current.density, fontScale)
            ) {
                JivanaTheme { EvidenceShell(state()) }
            }
        }
    }

    @Composable
    private fun EvidenceShell(state: JiveScreenState) {
        Scaffold(
            topBar = {
                NavigationTopBar(
                    title = stringResource(R.string.ds_jive),
                    isSettings = false,
                    onSettings = {},
                    onBack = {}
                )
            },
            bottomBar = {
                Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    BottomNavigationBar(MainTab.Jive, {})
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding)) {
                JiveScreen(state, onRetry = {}, onBackToHabit = {})
            }
        }
    }

    private fun visibleState() = JiveScreenState(
        condition = JiveCondition(
            mood = JiveMood.HAPPY,
            energy = JiveEnergy.NORMAL,
            sleepiness = JiveSleepiness.AWAKE
        ),
        hasHistory = true,
        loading = false
    )

    private fun settle() {
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        SystemClock.sleep(350)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        try {
            saveBitmap(name, bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private fun saveBitmap(name: String, bitmap: Bitmap) {
        val activity = compose.activity
        val file = File(activity.getExternalFilesDir(null), "jiv111/$name.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val config = activity.resources.configuration
        val configurationFile = File(file.parentFile, "configuration.txt")
        configurationFile.writeText(
            "API=${android.os.Build.VERSION.SDK_INT} " +
                "contentLanguage=${name.substringBefore('/')} " +
                "deviceLanguage=${config.locales[0].language} " +
                "widthDp=${config.screenWidthDp} fontScale=${config.fontScale} " +
                "density=${activity.resources.displayMetrics.densityDpi}"
        )
        val evidenceName = name.replace('/', '-')
        val shell = InstrumentationRegistry.getInstrumentation().uiAutomation
        val output = "/sdcard/Download/jiv111-visual"
        shell.executeShellCommand("mkdir -p $output").close()
        shell.executeShellCommand(
            "cp ${file.absolutePath} $output/$evidenceName.png"
        ).close()
        shell.executeShellCommand(
            "cp ${configurationFile.absolutePath} " +
                "$output/$evidenceName-configuration.txt"
        ).close()
    }
}
