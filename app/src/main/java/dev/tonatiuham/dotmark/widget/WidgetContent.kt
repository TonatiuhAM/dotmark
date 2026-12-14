package dev.tonatiuham.dotmark.widget

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors

/**
 * The widget's Glance content (spec 12 §4, ADR-258, UI-SPEC "Screens and Layout Contract"): a full-size panel in the app's
 * panel colour ([dev.tonatiuham.dotmark.ui.theme.DotmarkColors.glassUnderlay], solid, D-01) with the system widget corner
 * radius, and a scrolling list of the widget rows, each its text in textPrimary. Glance composables only (research
 * Pitfall 1). The theme is the stored one; AUTOMATIC reads the context's night mode for now (the day/night providers are
 * plan 06-05). The circle, tags, counter, "+", messages, sizes and every click are later plans of the phase.
 */
@Composable
fun WidgetContent(snapshot: WidgetSnapshot, settings: AppSettings) {
    val context = LocalContext.current
    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTOMATIC ->
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
    val colors = dotmarkColors(dark, settings.accent)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(colors.glassUnderlay)
            .cornerRadius(android.R.dimen.system_app_widget_background_radius),
    ) {
        if (snapshot is WidgetSnapshot.Tasks) {
            val text = TextStyle(color = ColorProvider(colors.textPrimary))
            LazyColumn(modifier = GlanceModifier.fillMaxWidth()) {
                items(snapshot.rows, itemId = { stableId(it.key) }) { row ->
                    Text(text = row.text, style = text)
                }
            }
        }
    }
}

/**
 * A stable list id from a row key (FNV-1a, 64 bits), so the launcher keeps the scroll position across updates. Never
 * negative: Glance reserves a negative range for its own ids.
 */
internal fun stableId(key: String): Long {
    var hash = -0x340d631b7bdddcdbL
    for (c in key) {
        hash = hash xor c.code.toLong()
        hash *= 0x100000001b3L
    }
    return hash and Long.MAX_VALUE
}
