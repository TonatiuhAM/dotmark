package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.WindowMetricsCalculator

/** How many panes the window shows: the one-pane outer-screen layout or the two-pane inner-screen layout. */
enum class PaneLayout { ONE, TWO }

/** Both sides of the window must reach this width, in dp, for two panes (ADR-195, amending D-15 and ADR-003). */
const val TWO_PANE_MIN_WIDTH_DP = 600f

/** Both sides of the window must reach this height, in dp, for two panes (ADR-195). */
const val TWO_PANE_MIN_HEIGHT_DP = 600f

/**
 * The pane decision as a pure function of the window size in dp (spec 14 section 6, ADR-195): two panes only when the
 * window is at least [TWO_PANE_MIN_WIDTH_DP] wide and [TWO_PANE_MIN_HEIGHT_DP] high, so the inner screen (932.6 x 704.0
 * dp in both orientations) is two panes and the outer screen (475.4 x 751.2 dp and 751.2 x 475.4 dp) and the halves of
 * a split screen are one pane. A change of rule is a change of these two constants only.
 */
fun paneLayoutFor(widthDp: Float, heightDp: Float): PaneLayout =
    if (widthDp >= TWO_PANE_MIN_WIDTH_DP && heightDp >= TWO_PANE_MIN_HEIGHT_DP) PaneLayout.TWO else PaneLayout.ONE

/**
 * The layout of the window the app is in now. The layout follows the window, never the device (spec 14 section 6): the
 * size comes from Jetpack WindowManager (ADR-003). It is computed again when the configuration changes, not on every
 * recomposition, so a fold or a split-screen resize re-classifies and a plain recomposition costs nothing.
 */
@Composable
fun rememberPaneLayout(): PaneLayout {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) {
        val metrics = WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(context)
        paneLayoutFor(metrics.widthDp, metrics.heightDp)
    }
}
