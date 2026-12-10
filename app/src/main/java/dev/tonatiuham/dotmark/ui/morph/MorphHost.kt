package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Test tag of the one [MorphHost] at the root of the app. */
internal const val MORPH_HOST_TAG = "morphHost"

/** Names one opening: its origin and what it opens carry the same key. */
internal sealed interface MorphKey {
    /** The "+" and the composer. */
    data object Plus : MorphKey
}

/** What [MorphHost] gives the app inside it: the [sharedScope] an origin and what it opens share their bounds in. */
@Stable
internal class MorphHostState(val sharedScope: SharedTransitionScope)

/** The [MorphHost] around the composition, or null outside one (a screen composed on its own). */
internal val LocalMorphHost = staticCompositionLocalOf<MorphHostState?> { null }

/**
 * The one place every morph of the app happens in (spec 18 section 4.1, ADR-235): a [SharedTransitionLayout] that fills the
 * window, at the root, above both panes, so an origin in one pane and what it opens in the other are in the same scope.
 *
 * It is composed unconditionally, in both pane forms and with reduce motion on or off: a layout that came and went would
 * change the identity of everything inside it and lose its saved state on a fold (ADR-214).
 */
@Composable
internal fun MorphHost(content: @Composable () -> Unit) {
    SharedTransitionLayout(Modifier.fillMaxSize().testTag(MORPH_HOST_TAG)) {
        val state = remember(this) { MorphHostState(this) }
        CompositionLocalProvider(LocalMorphHost provides state) { content() }
    }
}
