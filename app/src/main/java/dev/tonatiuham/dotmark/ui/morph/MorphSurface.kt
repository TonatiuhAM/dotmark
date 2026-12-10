package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.ExperimentalTransitionApi
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.createChildTransition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.util.lerp
import dev.tonatiuham.dotmark.ui.components.ACTION_CLOSE
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlin.math.abs

/**
 * How far the surface around is in its opening or its close ([MorphSize.progress]): 0 at its origin and 1 at its own size,
 * which is where it always is when it only fades.
 */
internal val LocalMorphProgress = staticCompositionLocalOf<() -> Float> { { 1f } }

/** What a surface opens as (spec 18 section 3.2). The anchored and full-screen kinds come with the openings that use them. */
internal enum class MorphKind {
    /** A glass panel docked at the bottom of its pane and as wide as it, over a scrim. */
    Panel,
}

/** The scrim over what is behind an open surface (ADR-167, ADR-223). */
private const val SCRIM_ALPHA = 0.32f

/**
 * How far a surface is in its flight, read from its own size and nothing else: what follows it (the content, the icon, the
 * focus) goes with a finger and with a reversal at no cost. [origin] is the one it flies from, or null in a fade.
 */
@Stable
private class MorphSize(val origin: () -> MorphOrigin?) {
    /** The size of the surface in this frame. */
    private var now by mutableStateOf(IntSize.Zero)

    /** The size it rests at. */
    var rest by mutableStateOf(IntSize.Zero)
        private set

    /** 0 at the size of the origin and 1 at its own, on the dimension that changes most; a bounce goes past 1. */
    val progress: Float
        get() {
            val from = origin()?.size ?: return 1f
            if (rest == IntSize.Zero) return 0f
            val (width, height) = (rest.width - from.width) to (rest.height - from.height)
            return when {
                width == 0 && height == 0 -> 1f
                abs(width) >= abs(height) -> (now.width - from.width) / width.toFloat()
                else -> (now.height - from.height) / height.toFloat()
            }
        }

    /** Reads them from the measure passes of the surface: the lookahead one is where it is going. */
    fun reader(): Modifier = Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val size = IntSize(placeable.width, placeable.height)
        if (isLookingAhead) rest = size else now = size
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}

/**
 * The outline of a surface in flight: its corners go from those of its origin to the panel's (`radius.sheet` at the top,
 * square at the bottom, where it is docked), following the height of the surface itself. It needs no animated state: the
 * bounds already are it. In a fade it is the panel's.
 */
private class MorphShape(private val sizes: MorphSize) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val sheet = with(density) { Radii.sheet.toPx() }
        val from = sizes.origin()
        val travel = if (from == null) 0 else sizes.rest.height - from.size.height
        val way = if (from == null || travel == 0) 1f else ((size.height - from.size.height) / travel).coerceIn(0f, 1f)
        val radius = from?.radiusPx(density) ?: sheet
        val top = CornerRadius(lerp(radius, sheet, way))
        val bottom = CornerRadius(lerp(radius, 0f, way))
        return Outline.Rounded(RoundRect(size.toRect(), top, top, bottom, bottom))
    }
}

/**
 * The destination of an opening (spec 18 section 4.1): the surface the origin with the same [key] ([morphSource]) becomes
 * when [open], and from which it comes back when it is not. The caller keeps it composed after [open] turns false, so it can
 * play its close; what it shows is composed only while it is seen.
 *
 * It is drawn inside the window, with a scrim below it that covers its box from the first frame and is a "Cerrar" button
 * that calls [onDismiss]. [title] is its spoken title (`paneTitle`, ADR-180). As a [MorphKind.Panel] it is glass at the sheet
 * level, docked at the bottom of [modifier]'s box and lifted by the keyboard; it swallows the taps on itself.
 *
 * A flight can be turned round at any moment (spec 18 section 3.5). A surface that closes is inert: it and its scrim take
 * every tap, and one on the scrim, in the place of the origin or on a control that only closes it ([morphClose]) calls
 * [onReopen], which has to make [open] true again with what the surface had, or with something new if it has written.
 *
 * It comes out of its origin and goes back into it when that is in sight, and otherwise fades at its place with a short
 * scale ([MorphFlight], decided once for each opening and each close). In a morph the surface is remeasured to the animated
 * bounds while its content is laid out once, at the size it rests at, and appears from half the expansion. Without a
 * [MorphHost] it only fades (`motion.fade`).
 */
@Composable
internal fun MorphSurface(
    key: MorphKey,
    open: Boolean,
    kind: MorphKind,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onReopen: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalMorphHost.current
    val shown = if (host == null) rememberOwnTransition(open) else host.rememberTransitionOf(key, open, onDismiss)
    // Not an `AnimatedVisibility`: it keeps its content two frames after the transition ends, and with the flight over the
    // shared bounds would give it those at its full size.
    val seen = if (host == null) shown.currentState || shown.targetState else host.isShown(key)
    val taps = remember(host, key) { MorphTaps(origin = { host?.origin(key) }, isFlying = { host?.isFlying(key) == true }) }
    SideEffect { taps.update(open, onDismiss, onReopen) }
    // That of a surface over another one is the other's, which stays open, or goes with it.
    HideKeyboardOnClose(open) { host?.isStacked(key) != true }
    Box(modifier.fillMaxSize().then(stackingOf(host, key))) {
        if (open || seen) MorphScrim(shown, springs = host != null && !LocalReduceMotion.current, onClick = taps::turn)
        if (seen) {
            when (kind) {
                MorphKind.Panel -> PlacedWhile({ host?.isShown(key) != false }, Modifier.align(Alignment.BottomCenter).imePadding()) {
                    CompositionLocalProvider(LocalMorphTaps provides taps) { MorphPanel(key, title, host, shown, taps, content) }
                }
            }
        }
    }
}

/**
 * Places [content] only while [shown]. The end of a flight is known after the composition of its frame and before its
 * layout, so without this a closed surface would be laid out and drawn once more, at its full size, before it goes.
 */
@Composable
private fun PlacedWhile(shown: () -> Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val placeable = measurables.single().measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(placeable.width, placeable.height) { if (shown()) placeable.place(0, 0) }
    }
}

/** Keeps [key] in the host's list while [open], and follows the host's one transition. */
@OptIn(ExperimentalTransitionApi::class)
@Composable
private fun MorphHostState.rememberTransitionOf(key: MorphKey, open: Boolean, onDismiss: () -> Unit): Transition<Boolean> {
    val dismiss by rememberUpdatedState(onDismiss)
    DisposableEffect(this, key, open) {
        if (open) open(key) { dismiss() }
        onDispose { if (open) close(key) }
    }
    if (open) seed(key)
    return transition.createChildTransition(label = "surface") { isIn(it, key) }
}

/**
 * What being under or over another surface does to that of [key] (spec 18 section 3.6). One that has another over it is
 * hidden from accessibility services, as what is behind a sheet is. One that fades over another that morphs, as the two
 * close at once, is drawn over it as it was.
 */
@Composable
private fun stackingOf(host: MorphHostState?, key: MorphKey): Modifier {
    if (host == null) return Modifier
    val covered by remember(host, key) { derivedStateOf { host.isCovered(key) } }
    val lifted by remember(host, key) { derivedStateOf { host.isLifted(key) } }
    val hidden = if (covered) Modifier.semantics { hideFromAccessibility() } else Modifier
    if (!lifted) return hidden
    return with(host.sharedScope) { hidden.renderInSharedTransitionScopeOverlay(zIndexInOverlay = MorphTokens.LIFTED_Z) }
}

/**
 * The keyboard of a surface leaves when it starts to close, not when it is gone: what the surface goes back to is under it.
 * It does only if it is [its] own.
 */
@Composable
private fun HideKeyboardOnClose(open: Boolean, its: () -> Boolean) {
    val keyboard = LocalSoftwareKeyboardController.current
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (wasOpen && !open && its()) keyboard?.hide()
        wasOpen = open
    }
}

/** The transition of a surface with no host: it starts closed, so an open one plays its opening. */
@Composable
private fun rememberOwnTransition(open: Boolean): Transition<Boolean> {
    val state = remember { MutableTransitionState(false) }
    state.targetState = open
    return rememberTransition(state, label = "surface")
}

@Composable
private fun fadeMillis(): Int = if (LocalReduceMotion.current) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS

/**
 * The scrim under a surface: from the frame that opens it (a tap during the flight never reaches what is behind,
 * T-05.1-25) until its close has ended, as dark as the flight has got. It blurs nothing (ADR-238).
 */
@Composable
private fun MorphScrim(shown: Transition<Boolean>, springs: Boolean, onClick: () -> Unit) {
    val fade = fadeMillis()
    val opening = motionSpring<Float>(Springs.morphOpen)
    val closing = motionSpring<Float>(Springs.morphClose)
    val dark by shown.animateFloat(
        transitionSpec = { if (!springs) tween(fade) else if (targetState) opening else closing },
        label = "scrim",
    ) { if (it) SCRIM_ALPHA else 0f }
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = dark.coerceIn(0f, SCRIM_ALPHA)) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = ACTION_CLOSE,
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(SHEET_SCRIM_TAG),
    )
}

/** A [MorphKind.Panel] as its flight wants it: sharing its bounds with the origin of [key], or fading. */
@Composable
private fun MorphPanel(
    key: MorphKey,
    title: String,
    host: MorphHostState?,
    shown: Transition<Boolean>,
    taps: MorphTaps,
    content: @Composable ColumnScope.() -> Unit,
) {
    val morphs = host?.flightOf(key) == MorphFlight.Morph
    val sizes = remember(host, key) {
        MorphSize(origin = { if (host?.flightOf(key) == MorphFlight.Morph) host.origin(key) else null })
    }
    if (host != null) {
        DisposableEffect(host, key, sizes) {
            val progress = { sizes.progress }
            host.addProgress(key, progress)
            onDispose { host.removeProgress(key, progress) }
        }
    }
    val shape = remember(sizes) { MorphShape(sizes) }
    val flight = if (morphs) host.sharedBoundsOf(key) else rememberFade(shown, scales = host != null)
    val atRestSize = if (host == null) Modifier else with(host.sharedScope) { Modifier.skipToLookaheadSize() }
    val late = Modifier.graphicsLayer { alpha = MorphTokens.contentAlpha(sizes.progress) }
    GlassPanel(
        title = title,
        shape = shape,
        modifier = flight.then(remember(sizes) { sizes.reader() }).flightTaps(taps),
        contentModifier = atRestSize.then(late),
        behind = { if (morphs) OriginFace(sizes) },
    ) {
        CompositionLocalProvider(LocalMorphProgress provides { sizes.progress }) { content() }
    }
}

/**
 * The tint and the icon of the origin, behind the content: whole in the frame the surface leaves it, gone when the content
 * starts to appear. The icon keeps the centre of the origin's place, wherever the surface is, and turns as it fades.
 */
@Composable
private fun BoxScope.OriginFace(sizes: MorphSize) {
    val face = sizes.origin()?.face ?: return
    var surface: LayoutCoordinates? by remember { mutableStateOf(null) }
    Box(
        Modifier
            .matchParentSize()
            .onPlaced { surface = it }
            .drawBehind {
                val left = MorphTokens.faceAlpha(sizes.progress)
                if (left == 0f) return@drawBehind
                drawRect(face.tint, alpha = left)
                val centre = originCentre(sizes.origin(), surface) ?: return@drawBehind
                val half = face.iconSize.toPx() / 2f
                withTransform({
                    inset(centre.x - half, centre.y - half, size.width - centre.x - half, size.height - centre.y - half)
                    rotate(MorphTokens.ICON_TURN * (1f - left))
                }) {
                    with(face) { icon(left) }
                }
            },
    )
}

/** The centre of [origin]'s place in the coordinates of [surface], or null when one of them is not in the window. */
private fun originCentre(origin: MorphOrigin?, surface: LayoutCoordinates?): Offset? {
    val place = origin?.coordinates?.takeIf { it.isAttached } ?: return null
    if (surface == null || !surface.isAttached) return null
    return surface.localPositionOf(place, place.size.center.toOffset())
}

/** The surface's end of a morph. The other is its origin's ([morphSource]). */
@Composable
private fun MorphHostState.sharedBoundsOf(key: MorphKey): Modifier = with(sharedScope) {
    Modifier.sharedBounds(
        sharedContentState = rememberSharedContentState(key),
        animatedVisibilityScope = rememberVisibility(key, seenWhenOpen = true),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
        boundsTransform = remember(key) { boundsTransform(key) },
        resizeMode = ResizeMode.RemeasureToBounds,
    )
}

/**
 * [MorphFlight.Fade]: `motion.fade` and, when it [scales] and reduce motion is off, the short scale
 * ([MorphTokens.FADE_SCALE]) on the springs of the morphs. It changes no layout.
 */
@Composable
private fun rememberFade(shown: Transition<Boolean>, scales: Boolean): Modifier {
    val fade = fadeMillis()
    val alpha by shown.animateFloat(transitionSpec = { tween(fade) }, label = "fade") { if (it) 1f else 0f }
    val scale by if (scales && !LocalReduceMotion.current) {
        val opening = motionSpring<Float>(Springs.morphOpen)
        val closing = motionSpring<Float>(Springs.morphClose)
        shown.animateFloat(transitionSpec = { if (targetState) opening else closing }, label = "scale") {
            if (it) 1f else MorphTokens.FADE_SCALE
        }
    } else {
        remember { mutableFloatStateOf(1f) }
    }
    return Modifier.graphicsLayer {
        this.alpha = alpha
        scaleX = scale
        scaleY = scale
    }
}

/** The glass of a [MorphKind.Panel], with what every bottom sheet has. */
@Composable
private fun GlassPanel(
    title: String,
    shape: Shape,
    modifier: Modifier,
    contentModifier: Modifier,
    behind: @Composable BoxScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSurface(
        level = GlassLevel.SHEET,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .semantics { paneTitle = title }
            // The surface swallows taps so one on itself never reaches the scrim and closes it. A pointer handler, not
            // `clickable`: that would merge the whole surface into one accessibility node.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        behind()
        Column(
            contentModifier.navigationBarsPadding().padding(Spacing.lg).verticalScroll(rememberScrollState()),
            content = content,
        )
    }
}
