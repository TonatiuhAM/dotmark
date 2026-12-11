package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.ExperimentalTransitionApi
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.createChildTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.approachLayout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.round
import kotlin.math.min

/**
 * What an origin shows and its surface does not: its [tint] over the glass, and an [icon] of [iconSize] at its centre,
 * drawn with the alpha it is given. The surface draws both while it is near the size of the origin, so its first frame is
 * the origin itself.
 */
@Stable
internal class MorphFace(val tint: Color, val iconSize: Dp, val icon: DrawScope.(alpha: Float) -> Unit)

/**
 * Where an origin is, what its corners are and what it shows, as [morphSource] last saw it placed. [isShown] is what whoever
 * holds it says of it ([LocalOriginsShown]), and [growsUp] whether there is no room under it for what it opens beside it.
 * [holder] is the surface it is in, if it is in one.
 */
@Stable
internal class MorphOrigin(
    private val radius: Dp,
    val face: MorphFace?,
    val growsUp: Boolean = false,
    val holder: MorphKey? = null,
    val isShown: () -> Boolean = { true },
) {
    /** The origin's place in its parent, which does not move in a flight. */
    var coordinates: LayoutCoordinates? = null

    /** Its size when it was last placed; it outlives the origin. */
    var size: IntSize = IntSize.Zero

    /** Its corner radius in pixels: the one it was given, or half its height (a circle or a pill). */
    fun radiusPx(density: Density): Float =
        if (radius.isSpecified) with(density) { radius.toPx() } else min(size.width, size.height) / 2f
}

/**
 * Whether the origins inside are shown. The controls that a scroll hides take some frames to leave the screen, and from the
 * first of them they are nowhere to go back to; nor are the buttons of a list that is about to change.
 */
internal val LocalOriginsShown = staticCompositionLocalOf<() -> Boolean> { { true } }

/** The key of the [MorphSurface] around the composition, or null outside one. */
internal val LocalMorphHolder = staticCompositionLocalOf<MorphKey?> { null }

/** Whether one end of a morph is seen, as the visibility a shared element needs. */
private class MorphVisibility(override val transition: Transition<EnterExitState>) : AnimatedVisibilityScope

/** Seen while the list of open keys has [key] (the surface, [seenWhenOpen]) or while it has not (the origin). */
@OptIn(ExperimentalTransitionApi::class)
@Composable
internal fun MorphHostState.rememberVisibility(key: MorphKey, seenWhenOpen: Boolean): AnimatedVisibilityScope {
    val transition = transition.createChildTransition(label = "visibility") { open ->
        if (isIn(open, key) == seenWhenOpen) EnterExitState.Visible else EnterExitState.PostExit
    }
    return remember(transition) { MorphVisibility(transition) }
}

/**
 * The one line of an origin (spec 18 section 4.1): marks this element as the one that becomes the [MorphSurface] with the
 * same [key] when it opens, and that it becomes again when it closes. [radius] is its corner radius; without one it is a
 * circle or a pill. [face] is what of it goes into the flight (the icon that turns and fades).
 *
 * While its surface is open the element stays composed and laid out but is not drawn, so its gap keeps itself and nothing
 * around it moves; in flight it stays laid out as at rest ([stayAtRest]). With [fades] it goes and comes little by little over the surface in the first half of the expansion,
 * instead of at once. One that [growsUp] has no room under it for what it opens beside it ([rememberMorphAnchor]). It
 * shares its bounds only in flight (see [MorphHostState.isAttached]). Without a [MorphHost] it does nothing. Put it after
 * any padding that places the element and before its size.
 */
internal fun Modifier.morphSource(
    key: MorphKey,
    radius: Dp = Dp.Unspecified,
    face: MorphFace? = null,
    fades: Boolean = false,
    growsUp: Boolean = false,
): Modifier = composed {
    val host = LocalMorphHost.current ?: return@composed Modifier
    val isShown = LocalOriginsShown.current
    val holder = LocalMorphHolder.current
    val origin = remember(host, key, radius, face, growsUp, holder, isShown) { MorphOrigin(radius, face, growsUp, holder, isShown) }
    DisposableEffect(host, key, origin) {
        host.addOrigin(key, origin)
        onDispose { host.removeOrigin(key, origin) }
    }
    val attached by remember(host, key) { derivedStateOf { host.isAttached(key) } }
    val shared = if (attached) {
        with(host.sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key),
                animatedVisibilityScope = host.rememberVisibility(key, seenWhenOpen = false),
                enter = EnterTransition.None,
                exit = ExitTransition.None,
                boundsTransform = remember(host, key) { host.boundsTransform(key) },
                resizeMode = ResizeMode.RemeasureToBounds,
                zIndexInOverlay = if (fades) MorphTokens.FADING_ORIGIN_Z else 0f,
            )
        }
    } else {
        Modifier
    }
    Modifier
        .onPlaced {
            origin.coordinates = it
            origin.size = it.size
        }
        .then(shared)
        // One that fades is seen, at the size of the flight; one that is not drawn need not fly (review CR-01).
        .then(if (attached && !fades) Modifier.stayAtRest { origin.coordinates } else Modifier)
        .graphicsLayer { alpha = if (fades) host.originAlpha(key) else if (host.isShown(key)) 0f else 1f }
}

/**
 * Inside the shared bounds of an origin that is not drawn while its surface flies: what is in it stays laid out as at rest,
 * at its own size and in its own place, where the shared bounds would give it the size and place of the flight. So the
 * glass of a circle keeps the shadow it has instead of building one of each size in every frame, and a tap where the
 * origin is still reaches it (review CR-01 and WR-02). [anchor] is where the shared bounds are laid out, which the flight
 * does not move. Nothing of it is seen: it is not drawn.
 */
private fun Modifier.stayAtRest(anchor: () -> LayoutCoordinates?): Modifier = approachLayout(
    isMeasurementApproachInProgress = { true },
    isPlacementApproachInProgress = { true },
) { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixed(lookaheadSize.width, lookaheadSize.height))
    layout(constraints.constrainWidth(placeable.width), constraints.constrainHeight(placeable.height)) {
        val here = coordinates
        val at = anchor()?.takeIf { it.isAttached }
        // How far the shared bounds moved this from where they are: what is in it goes back as far.
        val moved = if (here == null || at == null) Offset.Zero else at.localPositionOf(here, Offset.Zero)
        placeable.place(-moved.round())
    }
}
