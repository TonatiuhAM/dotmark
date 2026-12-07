package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Test tag of the navigation pane (the left panel) of the two-pane layout. */
internal const val NAV_PANE_TAG = "navPane"

/** Test tag of the content pane, which exists in both layouts. */
internal const val CONTENT_PANE_TAG = "contentPane"

/**
 * The host of the one-pane and two-pane layouts (spec 14 section 3.4, ADR-091): one [Row] in both. With [showNav] the
 * [nav] pane takes exactly 1/3 of the window width, before the content, and the content 2/3; without it the content fills
 * the window. The panes are not resizable and have no divider.
 *
 * The [content] is composed in exactly one call site, wrapped in a fixed `key`. A `rememberSaveable` without an explicit
 * key is stored under the composite key of every enclosing group, so keeping the content at one fixed position means its
 * saved state (scroll position, the text of an open sheet) keeps the same identity when the navigation pane appears or
 * disappears across the Activity recreation of a fold (LAY-05, SC-06). The only structural difference between the layouts
 * is the presence of the [nav] slot before it. Sheets and every other overlay of the content are drawn inside this pane,
 * so they are anchored to its width (D-14).
 */
@Composable
fun AdaptiveRoot(
    showNav: Boolean,
    nav: @Composable () -> Unit,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxSize()) {
        if (showNav) {
            Box(Modifier.weight(1f).fillMaxHeight().testTag(NAV_PANE_TAG)) { nav() }
        }
        key("content") {
            Box(Modifier.weight(if (showNav) 2f else 1f).fillMaxHeight().testTag(CONTENT_PANE_TAG)) { content() }
        }
    }
}
