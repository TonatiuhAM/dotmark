package dev.tonatiuham.dotmark.ui.theme

import android.app.Activity
import android.content.res.Resources
import androidx.annotation.ColorRes
import androidx.annotation.StyleRes
import dev.tonatiuham.dotmark.R
import dev.tonatiuham.dotmark.domain.settings.ThemeMode

/**
 * The theme Android draws the splash screen from for this setting (ADR-263, spec 01 section 4.3): a fixed one for LIGHT and
 * DARK, and none for AUTOMATIC, which leaves the manifest's, the one that follows the system.
 */
@get:StyleRes
private val ThemeMode.splashTheme: Int
    get() = when (this) {
        ThemeMode.LIGHT -> R.style.Theme_Dotmark_Light
        ThemeMode.DARK -> R.style.Theme_Dotmark_Dark
        ThemeMode.AUTOMATIC -> Resources.ID_NULL
    }

@get:ColorRes
private val ThemeMode.windowBackground: Int
    get() = when (this) {
        ThemeMode.LIGHT -> R.color.app_background_light
        ThemeMode.DARK -> R.color.app_background_dark
        ThemeMode.AUTOMATIC -> R.color.app_background
    }

/**
 * Gives Android the splash screen of [mode] for the next starts, and this window the same background. Android keeps the
 * theme by its name and has no way to ask for it, so it is given again on each start. Call it from the activity's start on:
 * during `onCreate` Android 12 does not know the activity yet and ignores the theme.
 */
fun Activity.applySplashTheme(mode: ThemeMode) {
    splashScreen.setSplashScreenTheme(mode.splashTheme)
    window.setBackgroundDrawableResource(mode.windowBackground)
}
