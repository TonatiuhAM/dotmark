package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring

/**
 * The card of the menu [key], of [cardShape], while the menu is out (spec 06 §3.4.4): it rises a little (a slight scale and
 * a shadow, with a spring that honours reduce motion) and is drawn over the scrim, so it stays in view with its menu. Taps
 * still go to the scrim, which closes the menu.
 */
internal fun Modifier.morphLift(key: MorphKey.Options, cardShape: Shape): Modifier = composed {
    val host = LocalMorphHost.current ?: return@composed Modifier
    val lifted by remember(host, key) { derivedStateOf { host.isShown(key) } }
    val rise by animateFloatAsState(if (lifted) 1f else 0f, motionSpring(Springs.snappy), label = "lift")
    val elevation = with(LocalDensity.current) { LiftElevation.toPx() }
    with(host.sharedScope) {
        Modifier
            .renderInSharedTransitionScopeOverlay(renderInOverlay = { lifted }, zIndexInOverlay = LIFTED_CARD_Z)
            .graphicsLayer {
                val scale = 1f + (LIFT_SCALE - 1f) * rise
                scaleX = scale
                scaleY = scale
                shadowElevation = elevation * rise
                shape = cardShape
                clip = false
            }
    }
}

/** How much a held card grows while its menu is out (to be confirmed on the Fold). */
private const val LIFT_SCALE = 1.03f

/** The shadow of a held card (to be confirmed on the Fold). */
private val LiftElevation = 8.dp

/** Under what flies in the overlay: the menu comes out from under its card. */
private const val LIFTED_CARD_Z = -1f
