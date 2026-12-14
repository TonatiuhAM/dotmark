package dev.tonatiuham.dotmark.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import androidx.glance.color.ColorProvider as DayNightColorProvider

/**
 * The colours the widget draws with: the app palette ([dotmarkColors]) for the stored theme and accent (D-01, spec 12 §4,
 * UI-SPEC "Color"), never `GlanceTheme`. LIGHT and DARK are fixed colours. AUTOMATIC is a day/night pair of the light and
 * the dark palette, resolved by the launcher from the system theme, so it follows the system with the app closed (research
 * Pattern 6, A10). [panel] is `glassUnderlay`, the colour of the app's panels, solid (P-1). [accent] is for the "+" disc
 * only; the tag pills take their own colours (`tagAccent`), which are the same in both themes.
 */
class WidgetPalette(
    val panel: ColorProvider,
    val textPrimary: ColorProvider,
    val textSecondary: ColorProvider,
    val overlay: ColorProvider,
    val accent: ColorProvider,
    val onAccent: ColorProvider,
) {
    companion object {
        fun of(settings: AppSettings): WidgetPalette = of(settings.themeMode, settings.accent)

        fun of(themeMode: ThemeMode, accent: Accent): WidgetPalette {
            val light = dotmarkColors(false, accent)
            val dark = dotmarkColors(true, accent)
            return when (themeMode) {
                ThemeMode.LIGHT -> from(light, light)
                ThemeMode.DARK -> from(dark, dark)
                ThemeMode.AUTOMATIC -> from(light, dark)
            }
        }

        /** Fixed colours when [day] and [night] are the same palette; otherwise the launcher picks by the system theme. */
        private fun from(day: DotmarkColors, night: DotmarkColors): WidgetPalette {
            fun provider(role: (DotmarkColors) -> Color): ColorProvider =
                if (day === night) ColorProvider(role(day)) else DayNightColorProvider(day = role(day), night = role(night))
            return WidgetPalette(
                panel = provider { it.glassUnderlay },
                textPrimary = provider { it.textPrimary },
                textSecondary = provider { it.textSecondary },
                overlay = provider { it.overlay },
                accent = provider { it.accent },
                onAccent = provider { it.onAccent },
            )
        }
    }
}
