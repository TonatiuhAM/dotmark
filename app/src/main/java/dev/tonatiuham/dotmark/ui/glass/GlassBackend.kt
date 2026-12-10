package dev.tonatiuham.dotmark.ui.glass

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.HazeState
import dev.tonatiuham.dotmark.ui.theme.GlassTokens
import kotlin.random.Random

// Every glass surface is drawn by one GlassBackend, chosen at DEFAULT_GLASS_BACKEND (ADR-076, D-02). Draw order in
// every backend (spec 01 section 3.1, ADR-103): opaque underlay, blur, tint, noise, rim.

/** Rim light: a white vertical gradient stroke, strongest at the top and fading to the sides (`glass.rim.*`). */
data class RimParams(
    val topAlpha: Float = GlassTokens.rimTopAlpha,
    val sideAlpha: Float = GlassTokens.rimSideAlpha,
    val width: Dp = GlassTokens.rimWidth,
    val color: Color = Color.White,
)

/** This rim with the `press.brighten` response [by] added to both its alphas. */
internal fun RimParams.brightened(by: Float): RimParams =
    if (by == 0f) this else copy(topAlpha = (topAlpha + by).coerceIn(0f, 1f), sideAlpha = (sideAlpha + by).coerceIn(0f, 1f))

/**
 * Everything a backend needs to draw one surface. [brighten] is the `press.brighten` response: it is added to the
 * tint alpha and to both rim alphas.
 */
data class GlassParams(
    val blur: Dp,
    val tint: Color,
    val underlay: Color,
    val noise: Float = GlassTokens.noise,
    val shape: Shape,
    val rim: RimParams = RimParams(),
    val brighten: Float = 0f,
) {
    /** [tint] with [brighten] added to its alpha. */
    val effectiveTint: Color
        get() = if (brighten == 0f) tint else tint.copy(alpha = (tint.alpha + brighten).coerceIn(0f, 1f))

    /** [rim] with [brighten] added to both alphas. */
    val effectiveRim: RimParams
        get() = rim.brightened(brighten)
}

/**
 * What a backend needs to know about the scrolling content that lies behind the glass. [origin] is the position of
 * the source in the root, written by the native backend so a surface can find itself inside the recorded layer.
 */
class GlassSource(val hazeState: HazeState? = null, val layer: GraphicsLayer? = null) {
    internal var origin: Offset by mutableStateOf(Offset.Zero)
}

interface GlassBackend {
    @Composable
    fun rememberSource(): GlassSource

    /** Marks the node that is the content behind the glass (the list). */
    fun Modifier.glassSource(source: GlassSource): Modifier

    /** Draws a glass surface: underlay, blur of [source], tint, noise, then the rim as the outermost modifier. */
    fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier
}

enum class GlassBackendKind { NATIVE, HAZE, NO_BLUR }

/** The single switch point of the glass backend (D-02, ADR-076). Change this one value to use Haze or no blur. */
val DEFAULT_GLASS_BACKEND = GlassBackendKind.NATIVE

/** First API level where the native backend invalidates its recorded layer correctly (spike caveat 2). */
private const val NATIVE_MIN_SDK = 33

/**
 * Resolves [kind] for the running API level. NATIVE on API 31 and 32 resolves to the no-blur arm, which keeps text
 * legible with a tint over an opaque underlay (D-02 fallback, T-04-06).
 */
fun glassBackendFor(kind: GlassBackendKind, sdkInt: Int): GlassBackend = when (kind) {
    GlassBackendKind.NO_BLUR -> NoBlurGlassBackend
    GlassBackendKind.HAZE -> HazeGlassBackend
    GlassBackendKind.NATIVE -> if (sdkInt < NATIVE_MIN_SDK) NoBlurGlassBackend else NativeGlassBackend
}

/**
 * Rim light, identical for every backend. Applied as the OUTERMOST modifier of a surface so it draws after (over) the
 * blur and is not clipped.
 */
internal fun Modifier.glassRim(shape: Shape, rim: RimParams): Modifier = drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val top = rim.color.copy(alpha = rim.topAlpha)
    val side = rim.color.copy(alpha = rim.sideAlpha)
    val brush = Brush.verticalGradient(
        0f to top,
        0.5f to side,
        1f to side,
        startY = 0f,
        endY = size.height,
    )
    drawOutline(outline, brush, style = Stroke(width = rim.width.toPx()))
}

/**
 * One 128x128 tile of grey noise (seeded), tiled with an ImageShader. Only drawn when `glass.noise` is above zero,
 * which the approved token (0,00) never is; it stays so the draw order of the spec is honoured by every arm.
 */
@Composable
internal fun rememberNoiseBrush(): Brush = remember {
    val size = 128
    val rnd = Random(7)
    val pixels = IntArray(size * size) {
        val g = rnd.nextInt(256)
        (0xFF shl 24) or (g shl 16) or (g shl 8) or g
    }
    val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
}
