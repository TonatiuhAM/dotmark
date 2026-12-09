package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/** Test tag of the one [MorphHost] at the root of the app. */
internal const val MORPH_HOST_TAG = "morphHost"

/** Scaffold of the RED commit, so the tests compile and fail on their assertions. */
internal class MorphHostState(val sharedScope: SharedTransitionScope)

/** Scaffold of the RED commit. */
internal val LocalMorphHost = staticCompositionLocalOf<MorphHostState?> { null }

/** Scaffold of the RED commit: it hosts nothing yet. */
@Composable
internal fun MorphHost(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) { content() }
}
