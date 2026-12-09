package dev.tonatiuham.dotmark.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent

/**
 * No blur: the tint over an opaque underlay, then noise and the rim. This is the legible fallback of D-02 (API 31 and
 * 32 for the native backend, and the `NO_BLUR` choice): the underlay is opaque, so nothing behind the surface shows
 * through and text keeps its contrast.
 */
object NoBlurGlassBackend : GlassBackend {
    @Composable
    override fun rememberSource(): GlassSource = GlassSource()

    override fun Modifier.glassSource(source: GlassSource): Modifier = this

    override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
        val self = this
        // `Modifier.composed`, not `composed`: the receiver is chained once, inside (a caller's padding or scale applies once).
        return Modifier.composed {
            val noiseBrush = rememberNoiseBrush()
            self
                .glassRim(params.shape, params.effectiveRim)
                .clip(params.shape)
                .drawWithContent {
                    drawRect(params.underlay)
                    drawRect(params.effectiveTint)
                    if (params.noise > 0f) drawRect(noiseBrush, alpha = params.noise)
                    drawContent()
                }
        }
    }
}
