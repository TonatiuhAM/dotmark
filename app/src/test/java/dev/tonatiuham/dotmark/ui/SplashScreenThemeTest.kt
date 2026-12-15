package dev.tonatiuham.dotmark.ui

import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import androidx.annotation.AttrRes
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dev.tonatiuham.dotmark.DotmarkApp
import dev.tonatiuham.dotmark.MainActivity
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.fakes.RoboSplashScreen

/**
 * The splash screen and the window behind the app have the app's background colour for the chosen theme (ADR-263, spec 01
 * section 4.3). Android draws the splash screen from a theme before the app runs: the manifest's, which follows the system,
 * or the one the app last gave it by name.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [NoAllFilesAccessEnvironment::class])
class SplashScreenThemeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val lightBackground = dotmarkColors(dark = false, accent = Accent.MAUVE).background.toArgb()
    private val darkBackground = dotmarkColors(dark = true, accent = Accent.MAUVE).background.toArgb()

    private val app get() = composeRule.activity.application as DotmarkApp

    private fun contextIn(night: Boolean): Context {
        val config = Configuration(app.resources.configuration)
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            (if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
        return app.createConfigurationContext(config)
    }

    /** The colour of [attr] in the theme [themeId], as the system resolves it while it is in its light or its dark mode. */
    private fun colorOf(@AttrRes attr: Int, themeId: Int, night: Boolean): Int {
        val context = contextIn(night)
        val theme = context.resources.newTheme().apply { applyStyle(themeId, true) }
        val values = theme.obtainStyledAttributes(intArrayOf(attr))
        return values.getColor(0, 0).also { values.recycle() }
    }

    private fun assertBackground(expected: Int, themeId: Int, night: Boolean) {
        val splash = colorOf(android.R.attr.windowSplashScreenBackground, themeId, night)
        val window = colorOf(android.R.attr.windowBackground, themeId, night)
        assertEquals("splash, night=$night", Integer.toHexString(expected), Integer.toHexString(splash))
        assertEquals("window, night=$night", Integer.toHexString(expected), Integer.toHexString(window))
    }

    /** Looked up by name, as Android does with the stored one: the names must not change between versions. */
    private fun themeNamed(name: String): Int = app.resources.getIdentifier(name, "style", app.packageName)

    /** The name of the theme the app last gave to Android, or null when it is the manifest's. */
    private fun givenTheme(): String? = (composeRule.activity.splashScreen as RoboSplashScreen).splashScreenTheme
        .takeIf { it != 0 }?.let(app.resources::getResourceEntryName)

    private fun windowColor(): Int? = (composeRule.activity.window.decorView.background as? ColorDrawable)?.color

    private fun store(mode: ThemeMode) = runBlocking { app.container.preferences.setThemeMode(mode) }

    /** What the app gives Android, and draws behind itself, once it has settled on [theme] and [background] or 5 s have gone. */
    private fun assertSettlesOn(theme: String?, background: Int) {
        runCatching { composeRule.waitUntil(5_000) { givenTheme() == theme && windowColor() == background } }
        assertEquals(theme, givenTheme())
        assertEquals(background, windowColor())
    }

    @Test
    fun theThemeOfTheManifestHasTheBackgroundOfTheModeOfTheSystem() {
        val activity = app.packageManager.getActivityInfo(ComponentName(app, MainActivity::class.java), 0)

        assertBackground(lightBackground, activity.themeResource, night = false)
        assertBackground(darkBackground, activity.themeResource, night = true)
    }

    @Test
    fun theLightAndDarkThemesKeepTheirBackgroundInBothModesOfTheSystem() {
        for (night in listOf(false, true)) {
            assertBackground(lightBackground, themeNamed("Theme.Dotmark.Light"), night)
            assertBackground(darkBackground, themeNamed("Theme.Dotmark.Dark"), night)
        }
    }

    @Test
    @Config(qualifiers = "notnight")
    fun inALightSystemEachChosenThemeGoesToAndroidAsItChanges() {
        assertSettlesOn(null, lightBackground)
        store(ThemeMode.DARK)
        assertSettlesOn("Theme.Dotmark.Dark", darkBackground)
        store(ThemeMode.LIGHT)
        assertSettlesOn("Theme.Dotmark.Light", lightBackground)
        store(ThemeMode.AUTOMATIC)
        assertSettlesOn(null, lightBackground)
    }

    @Test
    @Config(qualifiers = "night")
    fun inADarkSystemEachChosenThemeGoesToAndroidAsItChanges() {
        assertSettlesOn(null, darkBackground)
        store(ThemeMode.LIGHT)
        assertSettlesOn("Theme.Dotmark.Light", lightBackground)
        store(ThemeMode.DARK)
        assertSettlesOn("Theme.Dotmark.Dark", darkBackground)
        store(ThemeMode.AUTOMATIC)
        assertSettlesOn(null, darkBackground)
    }

    @Test
    @Config(qualifiers = "notnight")
    fun theStoredThemeGoesToAndroidAgainOnEachStart() {
        store(ThemeMode.DARK)

        composeRule.activityRule.scenario.recreate()

        assertSettlesOn("Theme.Dotmark.Dark", darkBackground)
    }
}
