package dev.tonatiuham.dotmark.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.LocalGlassBackend
import dev.tonatiuham.dotmark.ui.glass.LocalGlassSource
import dev.tonatiuham.dotmark.ui.glass.glassParamsFor
import dev.tonatiuham.dotmark.ui.glass.glassRim
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.morph.LocalMorphProgress
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.nav.drawLiquidPill
import dev.tonatiuham.dotmark.ui.nav.liquidPillColors
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.GlassTokens
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.inkOn

// The glass controls of the settings in cards (spec 15 section 4.1, ADR-245), reusable by any screen: the gradient they sit
// on, the card, the switch, the secondary pill button, the value pill, the stepper, the status chip, the amber notice and the
// segmented selector with the pill of the sections. Their values not fixed by spec 01 are proposals of the agent, to be
// confirmed on the Fold as those of ADR-242 (d) were.

/** Every control is at least 48 dp (spec 01 section 6); what is drawn of it can be smaller, in its middle. */
private val Target = 48.dp

/** A card: corners of about 24 dp, 16 dp inside and 12 dp between cards (spec 15 section 4.1). */
internal val GlassCardRadius = 24.dp
internal val GlassCardPadding = Spacing.lg
internal val GlassCardGap = Spacing.md
private val CardShape = RoundedCornerShape(GlassCardRadius)

/** How high a pill is drawn inside its 48 dp target: the recents, the buttons, the time and the theme selector. */
internal val PillVisualHeight = 40.dp

/** How big a round button of the stepper is drawn inside its 48 dp target. */
private val CircleVisualSize = 42.dp

/** The icon of an option of the segmented selector, as big as that of a secondary pill button. */
private val SegmentIconSize = 20.dp

/** The switch: its track, and the room between the track and the sphere. */
private val SwitchWidth = 50.dp
private val SwitchHeight = 30.dp
private val SwitchInset = 3.dp

/** The glow of what is chosen or on: how far it spreads. */
private val GlowBlur = 7.dp

private const val DIMMED_ALPHA = 0.45f
private const val DISABLED_ALPHA = 0.38f

// The gradient behind the cards (spec 15 section 4.1): a subtle dark one from navy to a very faint violet, and in the light
// theme one of Latte as subtle, from light blue to lavender. Made of the palette of spec 01 section 4.
private val MochaCrust = Color(0xFF11111B)
private val MochaBlue = Color(0xFF89B4FA)
private val MochaMauve = Color(0xFFCBA6F7)
private val LatteBase = Color(0xFFEFF1F5)
private val LatteBlue = Color(0xFF1E66F5)
private val LatteLavender = Color(0xFF7287FD)
private val DarkTop = lerp(MochaCrust, MochaBlue, 0.09f)
private val DarkBottom = lerp(MochaCrust, MochaMauve, 0.10f)
private val LightTop = lerp(LatteBase, LatteBlue, 0.10f)
private val LightBottom = lerp(LatteBase, LatteLavender, 0.12f)

/** The two ends of the gradient behind the cards in the theme of these [colors], top first. */
internal fun glassGradientColors(colors: DotmarkColors): Pair<Color, Color> =
    if (colors.isDark) DarkTop to DarkBottom else LightTop to LightBottom

/** Fills the node with the gradient behind the cards, from its top left corner to its bottom, leaning a little. */
@Composable
fun Modifier.glassGradientBackground(): Modifier {
    val (top, bottom) = glassGradientColors(LocalDotmarkColors.current)
    return drawBehind {
        drawRect(Brush.linearGradient(listOf(top, bottom), start = Offset.Zero, end = Offset(size.width * 0.35f, size.height)))
    }
}

/** What sits one level darker than a card (the recents, the theme track, the time): its fill and its fine neutral edge. */
internal fun innerFill(colors: DotmarkColors): Color =
    colors.backgroundSecondary.copy(alpha = if (colors.isDark) 0.55f else 0.70f)

internal fun innerEdge(colors: DotmarkColors): Color =
    lineInk(colors).copy(alpha = if (colors.isDark) 0.09f else 0.12f)

/** The colour of the fine lines and faint fills of the controls: white in the dark theme, the dark text of Latte in the light one. */
internal fun lineInk(colors: DotmarkColors): Color = if (colors.isDark) Color.White else colors.textPrimary

/** A thin divider between two rows of a card. */
@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val edge = innerEdge(LocalDotmarkColors.current)
    Box(modifier.fillMaxWidth().padding(vertical = Spacing.xs).heightIn(min = 1.dp).background(edge))
}

/**
 * A glass card (spec 15 section 4.1): the glass of the app at the sheet level, blurring what is behind it, with its rim
 * brighter at the top, corners of 24 dp and 16 dp inside. While the screen it is in flies (a morph), it is drawn with no blur:
 * its tint over what is behind, which on a gradient looks the same, as the full screens fly with no blur (ADR-244).
 */
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalDotmarkColors.current
    val backend = LocalGlassBackend.current
    val source = LocalGlassSource.current
    val progress = LocalMorphProgress.current
    val flying by remember(progress) { derivedStateOf { progress() != 1f } }
    val params = remember(colors) { glassParamsFor(GlassLevel.SHEET, CardShape, colors, accentTint = false, brighten = 0f) }
    val glass = if (source == null || flying) {
        Modifier.glassRim(CardShape, params.rim).clip(CardShape).background(params.tint)
    } else {
        with(backend) { Modifier.glassSurface(source, params) }
    }
    Column(modifier.fillMaxWidth().then(glass).padding(GlassCardPadding), content = content)
}

/** Where a pill [visual] high is drawn in the middle of a control: its top left corner and its size. */
private fun DrawScope.pillBounds(visual: Dp): Pair<Offset, Size> {
    val height = minOf(visual.toPx(), size.height)
    return Offset(0f, (size.height - height) / 2f) to Size(size.width, height)
}

/** A rounded rect of [fill] with a fine [edge]. */
internal fun DrawScope.drawFilledPill(topLeft: Offset, size: Size, fill: Color, edge: Color, radius: Float = size.height / 2f) {
    drawRoundRect(fill, topLeft, size, CornerRadius(radius))
    val half = 0.5.dp.toPx()
    drawRoundRect(
        edge,
        Offset(topLeft.x + half, topLeft.y + half),
        Size(size.width - 2 * half, size.height - 2 * half),
        CornerRadius(radius - half),
        style = Stroke(1.dp.toPx()),
    )
}

/** A soft light of [color] spread by [blur], of what [draw] draws with the paint it is given (an outer glow). */
internal fun DrawScope.drawGlow(color: Color, blur: Float, draw: (android.graphics.Canvas, android.graphics.Paint) -> Unit) {
    if (color.alpha <= 0f || blur <= 0f) return
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        draw(canvas.nativeCanvas, paint)
    }
}

/** The glow of a rounded rect of [color]: its edge, [width] wide, blurred. */
internal fun DrawScope.drawGlowRoundRect(topLeft: Offset, size: Size, radius: Float, color: Color, width: Float) =
    drawGlow(color, GlowBlur.toPx()) { canvas, paint ->
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = width
        canvas.drawRoundRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height, radius, radius, paint)
    }

/**
 * A glass switch (spec 15 section 4.1), drawn only: whoever shows it carries the toggle. A translucent track and a light
 * sphere with a sheen that slides with `spring.snappy`; on, the track is of the accent and the sphere glows of it. With
 * reduce motion the sphere does not travel: it fades out where it was and in where it goes (`motion.fade.reduced`).
 */
@Composable
fun GlassSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    val reduce = LocalReduceMotion.current
    val travel = motionSpring<Float>(Springs.snappy)
    val target = if (checked) 1f else 0f
    val position = remember { Animatable(target) }
    val seen = remember { Animatable(1f) }
    val on by animateFloatAsState(target, tween(if (reduce) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS), label = "switch")
    LaunchedEffect(target, reduce) {
        if (position.targetValue == target && position.value == target) return@LaunchedEffect
        if (reduce) {
            seen.animateTo(0f, tween(MotionTokens.FADE_REDUCED_MS / 2))
            position.snapTo(target)
            seen.animateTo(1f, tween(MotionTokens.FADE_REDUCED_MS / 2))
        } else {
            position.animateTo(target, travel)
        }
    }
    Canvas(modifier.size(SwitchWidth, SwitchHeight)) {
        val radius = size.height / 2f
        val offTrack = lineInk(colors).copy(alpha = if (colors.isDark) 0.07f else 0.10f)
        val onTrack = colors.accent.copy(alpha = if (colors.isDark) 0.55f else 0.85f)
        val offEdge = lineInk(colors).copy(alpha = if (colors.isDark) 0.16f else 0.18f)
        val onEdge = colors.accent.copy(alpha = 0.9f)
        drawFilledPill(Offset.Zero, size, lerp(offTrack, onTrack, on), lerp(offEdge, onEdge, on), radius)
        // The rim of the glass on top of the track.
        drawRoundRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = GlassTokens.rimTopAlpha * 0.6f), Color.Transparent), endY = size.height / 2f),
            cornerRadius = CornerRadius(radius),
            style = Stroke(1.dp.toPx()),
        )
        val inset = SwitchInset.toPx()
        val thumb = radius - inset
        val x = lerp(inset + thumb, size.width - inset - thumb, position.value)
        val centre = Offset(x, size.height / 2f)
        val offThumb = if (colors.isDark) colors.overlay else Color.White
        val onThumb = lerp(colors.accent, Color.White, 0.45f)
        val edge = lerp(offThumb, onThumb, on)
        drawGlow(colors.accent.copy(alpha = 0.65f * on * seen.value), GlowBlur.toPx()) { canvas, paint ->
            canvas.drawCircle(centre.x, centre.y, thumb, paint)
        }
        if (!colors.isDark) drawCircle(colors.textPrimary.copy(alpha = 0.18f * seen.value), thumb + 0.5.dp.toPx(), centre.copy(y = centre.y + 1.dp.toPx()))
        drawCircle(
            Brush.radialGradient(
                listOf(Color.White, lerp(edge, Color.White, 0.25f), edge),
                center = Offset(centre.x - thumb * 0.35f, centre.y - thumb * 0.4f),
                radius = thumb * 1.5f,
            ),
            thumb,
            centre,
            alpha = seen.value,
        )
    }
}

/**
 * A secondary pill button (spec 15 section 4.1): tonal glass with a fine rim, as the action buttons of the panel are
 * ([actionPillFace]), drawn 40 dp high in its 48 dp target, with its [icon], if it has one, at the left of its [label]. A press
 * scales it to `press.scale` and brightens it.
 */
@Composable
fun GlassPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: PanelIcon? = null,
    enabled: Boolean = true,
) {
    val face = actionPillFace(ActionPillLook.TONAL, enabled, LocalDotmarkColors.current)
    val pill = liquidPillColors()
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source)
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .heightIn(min = Target)
            .drawBehind {
                val (at, box) = pillBounds(PillVisualHeight)
                val fill = face.fill.copy(alpha = (face.fill.alpha + press.brighten).coerceIn(0f, 1f))
                drawLiquidPill(at, box, box.height / 2f, fill, pill.rimTop, pill.rimSide, alpha = 1f)
            }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = if (icon == null) Spacing.lg else Spacing.md, end = Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Canvas(Modifier.size(20.dp)) { icon(face.ink, IconStroke.toPx() * 0.85f) }
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = face.ink, maxLines = 1)
    }
}

/**
 * A value pill (spec 15 section 4.1): the value in a pill one level darker than the card, drawn 40 dp high in its 48 dp
 * target; [dimmed] draws it fainter, and it can still be tapped. [description] is what a screen reader says for it.
 * [modifier] goes on its whole box, so it is also where `morphSource` goes.
 */
@Composable
fun ValuePill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    description: String? = null,
) {
    val colors = LocalDotmarkColors.current
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source)
    val fade by animateFloatAsState(if (dimmed) DIMMED_ALPHA else 1f, tween(MotionTokens.FADE_MS), label = "dimmed")
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
                alpha = fade
            }
            .heightIn(min = Target)
            .widthIn(min = 76.dp)
            .drawBehind {
                val (at, box) = pillBounds(PillVisualHeight)
                val fill = innerFill(colors)
                drawFilledPill(at, box, fill.copy(alpha = (fill.alpha + press.brighten).coerceIn(0f, 1f)), innerEdge(colors))
            }
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, maxLines = 1)
    }
}

/**
 * A round glass button of a stepper, drawn 42 dp in its 48 dp target, with its [glyph]; one that is not [enabled] is drawn
 * faint and does nothing. [description] is what a screen reader says for it.
 */
@Composable
private fun GlassCircleControl(glyph: String, description: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalDotmarkColors.current
    GlassCircle(description, enabled, onClick, modifier) {
        Text(text = glyph, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, textAlign = TextAlign.Center)
    }
}

/**
 * A round button of discreet glass with its [icon] in `textPrimary`, drawn 42 dp in its 48 dp target as those of the stepper
 * are: the "×" of the panel "Crear" (spec 07 section 4.1). It has no blur of its own, as the panel it is in is glass already.
 * [description] is what a screen reader says for it.
 */
@Composable
internal fun GlassCircleIconButton(icon: PanelIcon, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    GlassCircle(description, enabled = true, onClick, modifier) {
        Canvas(Modifier.size(SegmentIconSize)) { icon(colors.textPrimary, IconStroke.toPx()) }
    }
}

/** The round glass of [GlassCircleControl] and [GlassCircleIconButton], with [content] in its middle. */
@Composable
private fun GlassCircle(
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val colors = LocalDotmarkColors.current
    val face = actionPillFace(ActionPillLook.TONAL, enabled = true, colors)
    val pill = liquidPillColors()
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source)
    val fade by animateFloatAsState(if (enabled) 1f else DISABLED_ALPHA, tween(MotionTokens.FADE_MS), label = "enabled")
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
                alpha = fade
            }
            .size(Target)
            .drawBehind {
                val side = CircleVisualSize.toPx()
                val at = Offset((size.width - side) / 2f, (size.height - side) / 2f)
                val fill = face.fill.copy(alpha = (face.fill.alpha + press.brighten).coerceIn(0f, 1f))
                drawLiquidPill(at, Size(side, side), side / 2f, fill, pill.rimTop, pill.rimSide, alpha = 1f)
            }
            .semantics { contentDescription = description }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * A glass stepper (spec 15 section 4.1): a round "−" button, the [value] and a round "+" button, over [range]; at each end
 * its button is drawn disabled and does nothing. The number changes with a short animation (`motion.fade`): it goes up or
 * down as it grows or shrinks, and with reduce motion it only fades (`motion.fade.reduced`). [onStep] gets -1 or +1.
 */
@Composable
fun GlassStepper(
    value: Int,
    range: IntRange,
    onStep: (Int) -> Unit,
    downDescription: String,
    upDescription: String,
    modifier: Modifier = Modifier,
    downModifier: Modifier = Modifier,
    upModifier: Modifier = Modifier,
    valueModifier: Modifier = Modifier,
) {
    val colors = LocalDotmarkColors.current
    val reduce = LocalReduceMotion.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        GlassCircleControl("−", downDescription, enabled = value > range.first, onClick = { onStep(-1) }, modifier = downModifier)
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                if (reduce) {
                    fadeIn(tween(MotionTokens.FADE_REDUCED_MS)) togetherWith fadeOut(tween(MotionTokens.FADE_REDUCED_MS))
                } else {
                    val up = targetState > initialState
                    val time = tween<Float>(MotionTokens.FADE_MS)
                    val move = tween<androidx.compose.ui.unit.IntOffset>(MotionTokens.FADE_MS)
                    (slideInVertically(move) { if (up) it / 2 else -it / 2 } + fadeIn(time)) togetherWith
                        (slideOutVertically(move) { if (up) -it / 2 else it / 2 } + fadeOut(time))
                }.using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.Center,
            label = "stepper",
            modifier = valueModifier.widthIn(min = 40.dp).semantics(mergeDescendants = true) {},
        ) { shown ->
            Text(
                text = shown.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
        }
        GlassCircleControl("+", upDescription, enabled = value < range.last, onClick = { onStep(+1) }, modifier = upModifier)
    }
}

/**
 * A status chip (spec 15 section 4.1): [text] with a check in a green circle when [positive] (`stateDone`), or with a
 * warning when not (`warning`), on a faint fill of that colour. In the light theme the text is dark, as the pastel accents
 * of Mocha are only fills there (spec 01 section 4.3).
 */
@Composable
fun StatusChip(text: String, positive: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    val tone = if (positive) colors.stateDone else colors.warning
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(tone.copy(alpha = if (colors.isDark) 0.14f else 0.40f))
            .border(1.dp, tone.copy(alpha = if (colors.isDark) 0.28f else 0.70f), shape)
            .padding(start = Spacing.sm, end = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(20.dp)) {
            if (positive) drawCheckedCircleIcon(tone, inkOn(tone), IconStroke.toPx()) else drawWarningIcon(tone, inkOn(tone), IconStroke.toPx() * 0.8f)
        }
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = if (colors.isDark) tone else colors.textPrimary)
    }
}

/**
 * An amber notice (spec 15 section 4.1): a translucent `warning` box with its warning icon, [text] and a pill button
 * [actionLabel] that calls [onAction]. In the light theme its text is dark (spec 01 section 4.3).
 */
@Composable
fun AmberNotice(text: String, actionLabel: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    val shape = RoundedCornerShape(Radii.surface)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.warning.copy(alpha = if (colors.isDark) 0.18f else 0.38f))
            .border(1.dp, colors.warning.copy(alpha = if (colors.isDark) 0.45f else 0.75f), shape)
            .padding(start = Spacing.md, end = Spacing.sm, top = Spacing.xs, bottom = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(24.dp)) { drawWarningIcon(colors.warning, inkOn(colors.warning), IconStroke.toPx()) }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (colors.isDark) colors.warning else colors.textPrimary,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.sm),
        )
        GlassPillButton(label = actionLabel, onClick = onAction)
    }
}

/**
 * A glass segmented selector (spec 15 section 4.1): a track one level darker than the card, drawn 40 dp high in a 48 dp row,
 * with the pill of the sections (`LiquidPill`, spec 17) under the [selected] one of the [options], which slides to the one
 * chosen with `spring.snappy`; with reduce motion it fades out and in where it goes (`motion.fade.reduced`). Each option is a
 * radio button, with [segmentModifier] on it. With [icons] each option has its icon at the left of its label, in the colour
 * of the label, and some room at its ends, so a selector as wide as its options (`IntrinsicSize.Max`) has air (spec 07
 * section 4.1).
 */
@Composable
fun GlassSegmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    segmentModifier: (Int) -> Modifier = { Modifier },
    icons: List<PanelIcon>? = null,
) {
    val colors = LocalDotmarkColors.current
    val pill = liquidPillColors()
    val reduce = LocalReduceMotion.current
    val travel = motionSpring<Float>(Springs.snappy)
    val position = remember { Animatable(selected.toFloat()) }
    val seen = remember { Animatable(1f) }
    LaunchedEffect(selected, reduce) {
        val target = selected.toFloat()
        if (position.targetValue == target && position.value == target) return@LaunchedEffect
        if (reduce) {
            seen.animateTo(0f, tween(MotionTokens.FADE_REDUCED_MS / 2))
            position.snapTo(target)
            seen.animateTo(1f, tween(MotionTokens.FADE_REDUCED_MS / 2))
        } else {
            position.animateTo(target, travel)
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = Target)
            .selectableGroup()
            .drawBehind {
                val (at, box) = pillBounds(PillVisualHeight + 4.dp)
                drawFilledPill(at, box, innerFill(colors), innerEdge(colors))
                val inset = 3.dp.toPx()
                val width = (box.width - 2 * inset) / options.size
                val height = box.height - 2 * inset
                drawLiquidPill(
                    topLeft = Offset(at.x + inset + width * position.value, at.y + inset),
                    size = Size(width, height),
                    cornerRadius = height / 2f,
                    fill = pill.fill,
                    rimTop = pill.rimTop,
                    rimSide = pill.rimSide,
                    alpha = seen.value,
                )
            },
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = Target)) {
            options.forEachIndexed { index, label ->
                val chosen = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Target)
                        .fillMaxHeight()
                        .then(segmentModifier(index))
                        .selectable(selected = chosen, role = Role.RadioButton, onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center,
                ) {
                    val ink = if (chosen) colors.textPrimary else colors.textSecondary
                    val icon = icons?.getOrNull(index)
                    Row(
                        modifier = if (icon == null) Modifier else Modifier.padding(horizontal = Spacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (icon != null) Canvas(Modifier.size(SegmentIconSize)) { icon(ink, IconStroke.toPx() * 0.85f) }
                        Text(text = label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
                    }
                }
            }
        }
    }
}
