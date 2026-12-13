package dev.tonatiuham.dotmark.ui.glass

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.GlassTokens
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii

/** Blur level of a surface: `glass.blur.rail` for the capsule, the circles, "+" and notices, `glass.blur.sheet` for sheets and menus. */
enum class GlassLevel(val blur: Dp) {
    RAIL(GlassTokens.blurRail),
    SHEET(GlassTokens.blurSheet),
}

/** The backend every surface in the tree draws with. The default is the single switch point DEFAULT_GLASS_BACKEND. */
val LocalGlassBackend = staticCompositionLocalOf { glassBackendFor(DEFAULT_GLASS_BACKEND, Build.VERSION.SDK_INT) }

/** The content behind the glass, provided by [GlassScreen]. Null outside one: surfaces then draw without blur. */
val LocalGlassSource = staticCompositionLocalOf<GlassSource?> { null }

/**
 * Marks a node as the content behind the glass. [GlassScreen] applies it to the list; use it directly for a scrolling
 * node that lives in a custom shell. A no-op outside a [GlassScreen].
 */
@Composable
fun Modifier.glassListSource(): Modifier {
    val backend = LocalGlassBackend.current
    val source = LocalGlassSource.current ?: return this
    return with(backend) { glassSource(source) }
}

/**
 * Shell of a screen with glass: the list is the glass source and the overlays (capsule, circles, "+", notices, scrim, menus and
 * sheets) are drawn after it as siblings in one Box. Overlays never live inside the list or its overscroll node, so
 * the list can deform without moving them (spec 01 section 3.1, UI-SPEC "Shell").
 */
@Composable
fun GlassScreen(
    modifier: Modifier = Modifier,
    list: @Composable (Modifier) -> Unit,
    overlays: @Composable () -> Unit,
) {
    val backend = LocalGlassBackend.current
    val source = backend.rememberSource()
    CompositionLocalProvider(LocalGlassSource provides source) {
        Box(modifier) {
            list(Modifier.fillMaxSize().glassListSource())
            overlays()
        }
    }
}

/**
 * A glass surface in the window (never a separate window). The tint is the theme's glass underlay (Surface0 in dark,
 * Latte Base in light) at `glass.tint.dark` or `glass.tint.light`; with [accentTint] it is the accent at the same alpha
 * (`glass.tint.accent`, the "+" only). [brighten] is the `press.brighten` response of plan 04-04.
 *
 * With [shadow] the surface draws `glass.shadow` (ADR-229): a black `dropShadow` in [shape] with the radius
 * [GlassTokens.shadowElevation] and the alpha of [glassShadowAlpha]. It is chained before the backend's modifier, so
 * the backend's clip never removes it and its opaque underlay hides it inside the outline: the shadow shows only outside
 * the shape, the same in the native, Haze and no-blur backends (UI-SPEC "Material", RESEARCH Pattern 8). It is drawn by
 * [glassShadow], which draws what `dropShadow` draws but keeps the shadow of one size only, where `dropShadow` kept one per
 * size forever and a surface in flight left one per frame (ADR-257 (h), review CR-01). It adds no graphics layer. The
 * documented one-edit alternative is
 * `Modifier.shadow(GlassTokens.shadowElevation, shape, clip = false, ambientColor = black, spotColor = black)` with the
 * same alpha on both colors (RESEARCH Pattern 8 (A)). Surfaces that leave [shadow] false draw exactly as before.
 */
@Composable
fun GlassSurface(
    level: GlassLevel,
    shape: Shape = defaultGlassShape(level),
    modifier: Modifier = Modifier,
    accentTint: Boolean = false,
    brighten: Float = 0f,
    shadow: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val backend = LocalGlassBackend.current
    val source = LocalGlassSource.current ?: remember { GlassSource() }
    val colors = LocalDotmarkColors.current
    val params = remember(level, shape, colors, accentTint, brighten) {
        glassParamsFor(level, shape, colors, accentTint, brighten)
    }
    val shadowModifier = if (shadow) {
        Modifier.glassShadow(
            shape,
            glassShadow(colors),
        )
    } else {
        Modifier
    }
    Box(with(backend) { modifier.then(shadowModifier).glassSurface(source, params) }, content = content)
}

private fun defaultGlassShape(level: GlassLevel): Shape =
    RoundedCornerShape(if (level == GlassLevel.SHEET) Radii.sheet else Radii.surface)

internal fun glassTintFor(colors: DotmarkColors, accentTint: Boolean): Color {
    val alpha = if (colors.isDark) GlassTokens.tintDarkAlpha else GlassTokens.tintLightAlpha
    return (if (accentTint) colors.accent else colors.glassUnderlay).copy(alpha = alpha)
}

/** The `glass.shadow` alpha of the theme: [GlassTokens.shadowAlphaDark] in dark, [GlassTokens.shadowAlphaLight] in light. */
internal fun glassShadowAlpha(colors: DotmarkColors): Float =
    if (colors.isDark) GlassTokens.shadowAlphaDark else GlassTokens.shadowAlphaLight

/** The `glass.shadow` of the theme. */
internal fun glassShadow(colors: DotmarkColors): Shadow =
    Shadow(radius = GlassTokens.shadowElevation, color = Color.Black, alpha = glassShadowAlpha(colors))

internal fun glassParamsFor(
    level: GlassLevel,
    shape: Shape,
    colors: DotmarkColors,
    accentTint: Boolean,
    brighten: Float,
): GlassParams = GlassParams(
    blur = level.blur,
    tint = glassTintFor(colors, accentTint),
    underlay = colors.glassUnderlay,
    noise = GlassTokens.noise,
    shape = shape,
    brighten = brighten,
)
