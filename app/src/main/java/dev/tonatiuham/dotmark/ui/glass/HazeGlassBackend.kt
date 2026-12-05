package dev.tonatiuham.dotmark.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Haze 1.7.2 backend (ADR-076): the list is a `hazeSource` and each surface a `hazeEffect` over it. */
object HazeGlassBackend : GlassBackend {
    @Composable
    override fun rememberSource(): GlassSource = GlassSource(hazeState = rememberHazeState())

    override fun Modifier.glassSource(source: GlassSource): Modifier =
        source.hazeState?.let { this.hazeSource(it) } ?: this

    override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
        val state = source.hazeState ?: return with(NoBlurGlassBackend) { glassSurface(source, params) }
        return this
            .glassRim(params.shape, params.effectiveRim)
            .clip(params.shape)
            .hazeEffect(
                state = state,
                style = HazeStyle(
                    backgroundColor = params.underlay,
                    tint = HazeTint(params.effectiveTint),
                    blurRadius = params.blur,
                    noiseFactor = params.noise,
                ),
            )
    }
}
