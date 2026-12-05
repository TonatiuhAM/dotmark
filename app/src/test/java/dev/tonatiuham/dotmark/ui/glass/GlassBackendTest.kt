package dev.tonatiuham.dotmark.ui.glass

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.ui.theme.GlassTokens
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Backend choice by API level, and every backend composes a glass surface over a list under Robolectric SDK 36. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlassBackendTest {
    @get:Rule val rule = createComposeRule()

    /** Records what [GlassSurface] hands to the backend, and draws nothing. */
    private class RecordingBackend : GlassBackend {
        val surfaces = mutableListOf<GlassParams>()
        var sourcesMarked = 0

        @Composable
        override fun rememberSource(): GlassSource = GlassSource()

        override fun Modifier.glassSource(source: GlassSource): Modifier {
            sourcesMarked++
            return this
        }

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
            surfaces += params
            return this
        }
    }

    private fun renderWith(backend: GlassBackend) {
        rule.setContent {
            CompositionLocalProvider(LocalGlassBackend provides backend) {
                DotmarkTheme(themeMode = ThemeMode.DARK) {
                    GlassScreen(
                        list = { modifier ->
                            LazyColumn(modifier) { items((0 until 30).toList()) { Text("fila $it") } }
                        },
                        overlays = {
                            GlassSurface(level = GlassLevel.RAIL) { Text("vidrio") }
                        },
                    )
                }
            }
        }
        rule.onNodeWithText("vidrio").assertIsDisplayed()
    }

    private fun hex(color: Color): String = "#%06x".format(color.toArgb() and 0xFFFFFF)

    @Test
    fun nativeResolvesToNativeFromApi33() {
        assertTrue(glassBackendFor(GlassBackendKind.NATIVE, 36) === NativeGlassBackend)
        assertTrue(glassBackendFor(GlassBackendKind.NATIVE, 33) === NativeGlassBackend)
    }

    @Test
    fun nativeFallsBackToNoBlurOnApi31And32() {
        assertTrue(glassBackendFor(GlassBackendKind.NATIVE, 32) === NoBlurGlassBackend)
        assertTrue(glassBackendFor(GlassBackendKind.NATIVE, 31) === NoBlurGlassBackend)
    }

    @Test
    fun hazeAndNoBlurAreChosenByKind() {
        assertTrue(glassBackendFor(GlassBackendKind.HAZE, 36) === HazeGlassBackend)
        assertTrue(glassBackendFor(GlassBackendKind.NO_BLUR, 36) === NoBlurGlassBackend)
        assertTrue(glassBackendFor(GlassBackendKind.HAZE, 31) === HazeGlassBackend)
    }

    @Test
    fun defaultBackendIsNative() {
        assertEquals(GlassBackendKind.NATIVE, DEFAULT_GLASS_BACKEND)
    }

    @Test
    fun nativeBackendComposesAGlassSurfaceOverAList() = renderWith(NativeGlassBackend)

    @Test
    fun hazeBackendComposesAGlassSurfaceOverAList() = renderWith(HazeGlassBackend)

    @Test
    fun noBlurBackendComposesAGlassSurfaceOverAList() = renderWith(NoBlurGlassBackend)

    @Test
    fun surfaceUsesRailBlurAndTheDarkTintOverSurface0() {
        val backend = RecordingBackend()
        renderWith(backend)
        assertTrue("the list was not marked as the glass source", backend.sourcesMarked > 0)
        val params = backend.surfaces.last()
        assertEquals(GlassTokens.blurRail, params.blur)
        assertEquals("#313244", hex(params.underlay))
        assertEquals("#313244", hex(params.tint))
        assertEquals(GlassTokens.tintDarkAlpha, params.tint.alpha, 0.005f)
        assertEquals(0f, params.noise, 0f)
    }

    @Test
    fun accentTintUsesTheAccentWithTheThemeTintAlpha() {
        val backend = RecordingBackend()
        rule.setContent {
            CompositionLocalProvider(LocalGlassBackend provides backend) {
                DotmarkTheme(themeMode = ThemeMode.LIGHT, accent = Accent.SAPPHIRE) {
                    GlassScreen(
                        list = { modifier -> LazyColumn(modifier) { items(3) { Text("fila $it") } } },
                        overlays = { GlassSurface(level = GlassLevel.SHEET, accentTint = true) { Text("mas") } },
                    )
                }
            }
        }
        rule.onNodeWithText("mas").assertIsDisplayed()
        val params = backend.surfaces.last()
        assertEquals("#74c7ec", hex(params.tint))
        assertEquals(GlassTokens.tintLightAlpha, params.tint.alpha, 0.005f)
        assertEquals(hex(dotmarkColors(dark = false, accent = Accent.SAPPHIRE).glassUnderlay), hex(params.underlay))
        assertEquals(GlassTokens.blurSheet, params.blur)
    }

    @Test
    fun brightenRaisesTintAndRimAlpha() {
        val params = GlassParams(
            blur = GlassTokens.blurRail,
            tint = Color(0xFF313244).copy(alpha = 0.72f),
            underlay = Color(0xFF313244),
            shape = androidx.compose.ui.graphics.RectangleShape,
            brighten = 0.10f,
        )
        assertEquals(0.82f, params.effectiveTint.alpha, 0.005f)
        assertEquals(0.45f, params.effectiveRim.topAlpha, 0.005f)
        assertEquals(0.20f, params.effectiveRim.sideAlpha, 0.005f)
    }
}
