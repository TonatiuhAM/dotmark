package dev.tonatiuham.dotmark.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import dev.tonatiuham.dotmark.DotmarkApp
import dev.tonatiuham.dotmark.domain.projection.WidgetTasks
import kotlinx.coroutines.flow.first

/**
 * The home-screen widget (spec 12, ADR-002). A second view of the app's one repository (ARCH-01, ARCH-02): it takes the
 * process's [dev.tonatiuham.dotmark.di.AppContainer], starts the repository when the launcher created the process for it
 * (cold start, research Pitfall 3), and reads the state and the settings inside the composition, never before it, so a
 * live session follows them (research Pattern 5), with the keys of the rows being ticked (D-08). Drawing never touches
 * the file; the only write is the tick of a row's circle ([TickCallback], [WidgetTick]). The app draws it itself, through
 * [WidgetDraw], so a draw does not wait on a Glance session.
 */
class TasksWidget : GlanceAppWidget() {
    /** Compact at 2x2 and Regular at any larger size (D-07); the content reads the bucket from `LocalSize`. */
    override val sizeMode: SizeMode = WidgetSizes.Responsive

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as DotmarkApp).container
        container.ensureStarted()
        // The stored settings once, as the first value, so the panel does not flash the default theme.
        val firstSettings = container.preferences.settings().first()
        provideContent {
            val state by container.repository.state.collectAsState()
            val settingsFlow = remember { container.preferences.settings() }
            val settings by settingsFlow.collectAsState(initial = firstSettings)
            val ticking by container.widgetTicks.keys.collectAsState()
            WidgetContent(WidgetTasks.contentOf(state, settings.showNotes, container.clock.today()), WidgetPalette.of(settings), ticking)
        }
    }
}
