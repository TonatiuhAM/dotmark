package dev.tonatiuham.dotmark.ui.glass

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

// RED skeleton: renders content, draws no glass.
enum class GlassLevel { RAIL, SHEET }

val LocalGlassBackend = staticCompositionLocalOf { glassBackendFor(DEFAULT_GLASS_BACKEND, Build.VERSION.SDK_INT) }

val LocalGlassSource = staticCompositionLocalOf<GlassSource?> { null }

@Composable
fun GlassScreen(
    modifier: Modifier = Modifier,
    list: @Composable (Modifier) -> Unit,
    overlays: @Composable () -> Unit,
) {
    Box(modifier) {
        list(Modifier)
        overlays()
    }
}

@Composable
fun GlassSurface(
    level: GlassLevel,
    modifier: Modifier = Modifier,
    shape: Shape = androidx.compose.ui.graphics.RectangleShape,
    accentTint: Boolean = false,
    brighten: Float = 0f,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier, content = content)
}
