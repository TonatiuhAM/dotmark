package dev.tonatiuham.dotmark.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider
import dev.tonatiuham.dotmark.domain.settings.AppSettings

/** The widget's colours (RED stub: the mapping from the settings is plan 06-05's GREEN). */
class WidgetPalette(
    val panel: ColorProvider,
    val textPrimary: ColorProvider,
    val textSecondary: ColorProvider,
    val overlay: ColorProvider,
    val accent: ColorProvider,
    val onAccent: ColorProvider,
) {
    companion object {
        fun of(settings: AppSettings): WidgetPalette {
            val none = ColorProvider(Color.Black)
            return WidgetPalette(none, none, none, none, none, none)
        }
    }
}
