package dev.tonatiuham.dotmark.spike

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.random.Random

// Spike-local seam. NOT the real GlassBackend of ADR-076 (that one is built in Phase 8).
// Draw order for every backend: underlay, blur, tint, noise, rim (RESEARCH Pitfall 5).

enum class RimStyle { Vertical, Sweep }

data class RimParams(
    val style: RimStyle = RimStyle.Vertical,
    val topAlpha: Float = 0.35f,
    val sideAlpha: Float = 0.10f,
    val width: Dp = 1.dp,
)

data class GlassParams(
    val blur: Dp,
    val tint: Color,
    val underlay: Color,
    val noise: Float,
    val shape: Shape,
    val rim: RimParams = RimParams(),
)

/** What a backend needs to know about the scrolling content that lies behind the glass. */
class GlassSource(val hazeState: HazeState? = null, val layer: GraphicsLayer? = null)

interface SpikeGlassBackend {
    @Composable
    fun rememberSource(): GlassSource

    fun Modifier.glassSource(source: GlassSource): Modifier

    fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier
}

/**
 * Rim light, identical for every backend: white gradient stroked on the same shape.
 * Applied as the OUTERMOST modifier of a surface so it draws after (over) the blur and is not clipped.
 */
fun Modifier.glassRim(shape: Shape, rim: RimParams): Modifier = drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val top = Color.White.copy(alpha = rim.topAlpha)
    val side = Color.White.copy(alpha = rim.sideAlpha)
    val brush = when (rim.style) {
        RimStyle.Vertical -> Brush.verticalGradient(
            0f to top,
            0.5f to side,
            1f to side,
            startY = 0f,
            endY = size.height,
        )
        RimStyle.Sweep -> Brush.sweepGradient(
            0f to side,
            0.25f to top,
            0.5f to side,
            0.75f to top,
            1f to side,
            center = Offset(size.width / 2f, size.height / 2f),
        )
    }
    drawOutline(outline, brush, style = Stroke(width = rim.width.toPx()))
}

/**
 * One 128x128 tile of grey noise (seeded Random(7)), tiled with an ImageShader. Used by the native and no-blur
 * arms so every arm adds the same layers except the blur itself (Haze draws its own noise via noiseFactor).
 */
@Composable
fun rememberNoiseBrush(): Brush = remember {
    val size = 128
    val rnd = Random(7)
    val pixels = IntArray(size * size) {
        val g = rnd.nextInt(256)
        (0xFF shl 24) or (g shl 16) or (g shl 8) or g
    }
    val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
}

/** "Sin blur" baseline: the tint over the live content, the same noise tile and the rim; no blur at all. */
object NoGlassBackend : SpikeGlassBackend {
    @Composable
    override fun rememberSource(): GlassSource = GlassSource()

    override fun Modifier.glassSource(source: GlassSource): Modifier = this

    override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
        val self = this
        return composed {
            val noiseBrush = rememberNoiseBrush()
            self
                .glassRim(params.shape, params.rim)
                .clip(params.shape)
                .drawWithContent {
                    drawRect(params.tint)
                    if (params.noise > 0f) drawRect(noiseBrush, alpha = params.noise)
                    drawContent()
                }
        }
    }
}

object HazeGlassBackend : SpikeGlassBackend {
    @Composable
    override fun rememberSource(): GlassSource = GlassSource(hazeState = rememberHazeState())

    override fun Modifier.glassSource(source: GlassSource): Modifier =
        source.hazeState?.let { this.hazeSource(it) } ?: this

    override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
        val state = source.hazeState ?: return NoGlassBackend.run { glassSurface(source, params) }
        return this
            .glassRim(params.shape, params.rim)
            .clip(params.shape)
            .hazeEffect(
                state = state,
                style = HazeStyle(
                    backgroundColor = params.underlay,
                    tint = HazeTint(params.tint),
                    blurRadius = params.blur,
                    noiseFactor = params.noise,
                ),
            )
    }
}

/**
 * Native backdrop (RenderEffect). Caveats the research doc must state:
 *  1. The surface position is read in the draw phase through a state, so a MOVING glass surface invalidates
 *     its draw every frame (fine for the static rail/"+"/sheet of the spike, to be revisited for animated ones).
 *  2. API 31/32 RenderNode invalidation is NOT handled here (Haze has a pre-draw workaround); the Z Fold 8 never
 *     runs those APIs, so this arm is only valid as a measurement of newer Android (RESEARCH Pitfall 4).
 * `Modifier.blur` is NOT used: it blurs the panel's own content, not the backdrop.
 */
class NativeGlassBackend : SpikeGlassBackend {
    @Composable
    override fun rememberSource(): GlassSource = GlassSource(layer = rememberGraphicsLayer())

    override fun Modifier.glassSource(source: GlassSource): Modifier {
        val layer = source.layer ?: return this
        return this.drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
    }

    override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
        val sourceLayer = source.layer ?: return NoGlassBackend.run { glassSurface(source, params) }
        val self = this
        return composed {
            val blurLayer = rememberGraphicsLayer()
            val noiseBrush = rememberNoiseBrush()
            var pos by remember { mutableStateOf(Offset.Zero) }
            self
                .onGloballyPositioned { pos = it.positionInRoot() }
                .glassRim(params.shape, params.rim)
                .clip(params.shape)
                .drawWithContent {
                    val radius = params.blur.toPx()
                    blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                    blurLayer.record { translate(-pos.x, -pos.y) { drawLayer(sourceLayer) } }
                    // underlay, blur, tint, noise, rim (the rim is the outermost modifier)
                    drawRect(params.underlay)
                    drawLayer(blurLayer)
                    drawRect(params.tint)
                    if (params.noise > 0f) drawRect(noiseBrush, alpha = params.noise)
                    drawContent()
                }
        }
    }
}

/** none -> no blur, haze -> Haze 1.7.2, native -> RenderEffect; unknown -> haze. */
fun backendFor(name: String): SpikeGlassBackend = when (name) {
    "none" -> NoGlassBackend
    "haze" -> HazeGlassBackend
    "native" -> NativeGlassBackend()
    else -> HazeGlassBackend
}
