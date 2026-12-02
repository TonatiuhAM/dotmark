package dev.tonatiuham.dotmark.spike

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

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
class GlassSource(val hazeState: HazeState? = null)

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

/** "Sin blur" baseline: the tint over the live content plus the rim; no blur at all. */
object NoGlassBackend : SpikeGlassBackend {
    @Composable
    override fun rememberSource(): GlassSource = GlassSource()

    override fun Modifier.glassSource(source: GlassSource): Modifier = this

    override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier =
        this
            .glassRim(params.shape, params.rim)
            .clip(params.shape)
            .drawWithContent {
                drawRect(params.tint)
                drawContent()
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

/** none -> no blur, haze -> Haze 1.7.2, native -> RenderEffect (added in Task 2); unknown -> haze. */
fun backendFor(name: String): SpikeGlassBackend = when (name) {
    "none" -> NoGlassBackend
    "haze" -> HazeGlassBackend
    "native" -> HazeGlassBackend
    else -> HazeGlassBackend
}
