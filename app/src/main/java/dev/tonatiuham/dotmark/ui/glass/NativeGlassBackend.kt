package dev.tonatiuham.dotmark.ui.glass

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
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/**
 * Native backdrop (`RenderEffect`, `glass.backend.default`). The list records its content into a `GraphicsLayer`;
 * each surface records a translated copy of that layer through a `BlurEffect` and draws underlay, blur, tint, noise
 * and, outermost, the rim.
 *
 * Caveats: the surface position is read in the draw phase through a state, so a MOVING surface invalidates its draw
 * every frame (fine for the static capsule, "+" and sheets; revisit for animated ones). API 31 and 32 do not invalidate
 * the recorded layer reliably, which is why [glassBackendFor] maps this backend to [NoBlurGlassBackend] below
 * API 33. `Modifier.blur` is not used: it blurs the surface's own content, not the backdrop.
 */
object NativeGlassBackend : GlassBackend {
    @Composable
    override fun rememberSource(): GlassSource = GlassSource(layer = rememberGraphicsLayer())

    override fun Modifier.glassSource(source: GlassSource): Modifier {
        val layer = source.layer ?: return this
        // The list in its own layer: a frame that redraws only what is over it (a flight, the scrim) does not record
        // the list again (ADR-257 (d)).
        return this
            .graphicsLayer {}
            .onGloballyPositioned { source.origin = it.positionInRoot() }
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }
    }

    override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
        val sourceLayer = source.layer ?: return with(NoBlurGlassBackend) { glassSurface(source, params) }
        val self = this
        // `Modifier.composed`, not `composed`: the receiver is chained once, inside (a caller's padding or scale applies once).
        return Modifier.composed {
            val blurLayer = rememberGraphicsLayer()
            val noiseBrush = rememberNoiseBrush()
            var pos by remember { mutableStateOf(Offset.Zero) }
            self
                .onGloballyPositioned { pos = it.positionInRoot() }
                .glassRim(params.shape, params.effectiveRim)
                .clip(params.shape)
                .drawWithContent {
                    val radius = params.blur.toPx()
                    val offset = pos - source.origin
                    blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                    blurLayer.record { translate(-offset.x, -offset.y) { drawLayer(sourceLayer) } }
                    // underlay, blur, tint, noise; the rim is the outermost modifier
                    drawRect(params.underlay)
                    drawLayer(blurLayer)
                    drawRect(params.effectiveTint)
                    if (params.noise > 0f) drawRect(noiseBrush, alpha = params.noise)
                    drawContent()
                }
        }
    }
}
