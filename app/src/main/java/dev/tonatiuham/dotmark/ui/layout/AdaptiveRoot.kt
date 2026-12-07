package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Test tag of the navigation pane (the left panel) of the two-pane layout. */
internal const val NAV_PANE_TAG = "navPane"

/** Test tag of the content pane, which exists in both layouts. */
internal const val CONTENT_PANE_TAG = "contentPane"

/**
 * The host of the one-pane and two-pane layouts (spec 14 section 3.4, ADR-091): with [showNav] the [nav] pane takes exactly
 * 1/3 of the window width and the content 2/3; without it the content fills the window. The panes are not resizable and
 * have no divider. The [nav] pane is at the start of the window for [ThumbSide.End] (right-handed) and at its end for
 * [ThumbSide.Start] ("Modo zurdo", D-08), so the content pane is always the one under the thumb.
 *
 * The [content] is composed in exactly one call site, wrapped in a fixed `key`, and the order in which the two panes are
 * composed does not depend on [thumbSide]: only their alignment in the window does. A `rememberSaveable` without an explicit
 * key is stored under the composite key of every enclosing group, so keeping the content at one fixed position means its
 * saved state (scroll position, the text of an open sheet) keeps the same identity when the navigation pane appears or
 * disappears across the Activity recreation of a fold (LAY-05, SC-06), and when "Modo zurdo" is switched while the
 * settings, which are the content, are open (ADR-188). Sheets and every other overlay of the content are drawn inside this
 * pane, so they are anchored to its width (D-14).
 */
@Composable
fun AdaptiveRoot(
    showNav: Boolean,
    nav: @Composable () -> Unit,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    thumbSide: ThumbSide = ThumbSide.End,
) {
    val start = thumbSide == ThumbSide.Start
    Box(modifier.fillMaxSize()) {
        if (showNav) {
            Box(
                Modifier
                    .align(if (start) Alignment.CenterEnd else Alignment.CenterStart)
                    .fillMaxWidth(NAV_FRACTION)
                    .fillMaxHeight()
                    .testTag(NAV_PANE_TAG),
            ) { nav() }
        }
        key("content") {
            Box(
                Modifier
                    .align(if (start) Alignment.CenterStart else Alignment.CenterEnd)
                    .fillMaxWidth(if (showNav) CONTENT_FRACTION else 1f)
                    .fillMaxHeight()
                    .testTag(CONTENT_PANE_TAG),
            ) { content() }
        }
    }
}

/** The navigation pane is exactly 1/3 of the window width and the content pane 2/3 (spec 14 section 3.4, ADR-091). */
private const val NAV_FRACTION = 1f / 3f
private const val CONTENT_FRACTION = 2f / 3f
