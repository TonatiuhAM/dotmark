package dev.tonatiuham.dotmark.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The widget's colours are the app palette for the stored theme and accent (D-01, spec 12 §4, UI-SPEC "Color"): LIGHT and
 * DARK are fixed whatever the system says; AUTOMATIC follows the system's night mode, resolved from the configuration the
 * launcher draws with (research Pattern 6, A10). The panel is `glassUnderlay` (P-1).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetPaletteTest {
    private fun contextIn(night: Boolean): Context {
        val app = RuntimeEnvironment.getApplication()
        val config = Configuration(app.resources.configuration)
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            (if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
        return app.createConfigurationContext(config)
    }

    private val day get() = contextIn(night = false)
    private val night get() = contextIn(night = true)

    /** The six colours of [palette] as drawn in [context], in a fixed order. */
    private fun drawn(palette: WidgetPalette, context: Context): List<Color> = listOf(
        palette.panel, palette.textPrimary, palette.textSecondary, palette.overlay, palette.accent, palette.onAccent,
    ).map { it.getColor(context) }

    private fun expected(colors: DotmarkColors): List<Color> = listOf(
        colors.glassUnderlay, colors.textPrimary, colors.textSecondary, colors.overlay, colors.accent, colors.onAccent,
    )

    @Test
    fun lightGivesTheLightColoursByDayAndByNight() {
        val palette = WidgetPalette.of(AppSettings(themeMode = ThemeMode.LIGHT, accent = Accent.MAUVE))
        val light = expected(dotmarkColors(false, Accent.MAUVE))

        assertEquals(light, drawn(palette, day))
        assertEquals(light, drawn(palette, night))
    }

    @Test
    fun darkGivesTheDarkColoursByDayAndByNight() {
        val palette = WidgetPalette.of(AppSettings(themeMode = ThemeMode.DARK, accent = Accent.MAUVE))
        val dark = expected(dotmarkColors(true, Accent.MAUVE))

        assertEquals(dark, drawn(palette, day))
        assertEquals(dark, drawn(palette, night))
    }

    @Test
    fun automaticFollowsTheNightConfiguration() {
        val palette = WidgetPalette.of(AppSettings(themeMode = ThemeMode.AUTOMATIC, accent = Accent.MAUVE))

        assertEquals(expected(dotmarkColors(false, Accent.MAUVE)), drawn(palette, day))
        assertEquals(expected(dotmarkColors(true, Accent.MAUVE)), drawn(palette, night))
    }

    @Test
    fun thePanelIsTheGlassUnderlayOfTheApp() {
        val palette = WidgetPalette.of(AppSettings(themeMode = ThemeMode.AUTOMATIC))

        assertEquals(Color(0xFFEFF1F5), palette.panel.getColor(day))
        assertEquals(Color(0xFF313244), palette.panel.getColor(night))
    }

    @Test
    fun anotherAccentChangesOnlyTheAccentColour() {
        for (mode in ThemeMode.entries) {
            for (context in listOf(day, night)) {
                val mauve = drawn(WidgetPalette.of(AppSettings(themeMode = mode, accent = Accent.MAUVE)), context)
                val green = drawn(WidgetPalette.of(AppSettings(themeMode = mode, accent = Accent.GREEN)), context)

                assertEquals("$mode", mauve.filterIndexed { i, _ -> i != 4 }, green.filterIndexed { i, _ -> i != 4 })
                assertNotEquals("$mode", mauve[4], green[4])
                assertEquals("$mode", Color(0xFFA6E3A1), green[4])
            }
        }
    }
}
