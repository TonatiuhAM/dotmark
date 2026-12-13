package dev.tonatiuham.dotmark.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.InspectableValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.ui.theme.GlassTokens
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        val receivers = mutableListOf<Modifier>()
        var sourcesMarked = 0

        @Composable
        override fun rememberSource(): GlassSource = GlassSource()

        override fun Modifier.glassSource(source: GlassSource): Modifier {
            sourcesMarked++
            return this
        }

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
            surfaces += params
            receivers += this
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

    /** A 52 dp [GlassSurface] in a circle, with [shadow], over a list, drawn by [backend]. */
    private fun renderShadowed(backend: GlassBackend, shadow: Boolean = true) {
        rule.setContent {
            CompositionLocalProvider(LocalGlassBackend provides backend) {
                DotmarkTheme(themeMode = ThemeMode.DARK) {
                    GlassScreen(
                        list = { modifier ->
                            LazyColumn(modifier) { items((0 until 30).toList()) { Text("fila $it") } }
                        },
                        overlays = {
                            GlassSurface(
                                level = GlassLevel.RAIL,
                                shape = CircleShape,
                                modifier = Modifier.size(52.dp).testTag("shadowed"),
                                shadow = shadow,
                            ) { Text("vidrio") }
                        },
                    )
                }
            }
        }
        rule.onNodeWithText("vidrio").assertIsDisplayed()
    }

    /** The shadow adds no layout size: the surface keeps the 52 dp its modifier gives it. */
    private fun assertShadowedSurfaceKeepsItsSize(backend: GlassBackend) {
        renderShadowed(backend)
        rule.onNodeWithTag("shadowed").assertWidthIsEqualTo(52.dp).assertHeightIsEqualTo(52.dp)
    }

    /**
     * A surface given a 16 dp start padding by its caller, drawn by [backend]: the padding is applied once, so the content
     * starts 16 dp in and the surface is 16 dp wider than its 10 dp content. A backend that chains the caller's modifier
     * twice puts the content 32 dp in (and doubles a caller's scale, semantics and click handling).
     */
    private fun assertTheCallersModifierIsAppliedOnce(backend: GlassBackend) {
        rule.setContent {
            CompositionLocalProvider(LocalGlassBackend provides backend) {
                DotmarkTheme(themeMode = ThemeMode.DARK) {
                    GlassScreen(
                        list = { modifier -> LazyColumn(modifier) { items((0 until 3).toList()) { Text("fila $it") } } },
                        overlays = {
                            GlassSurface(level = GlassLevel.RAIL, modifier = Modifier.padding(start = 16.dp)) {
                                Box(Modifier.size(10.dp).testTag("inner"))
                            }
                        },
                    )
                }
            }
        }
        val inner = rule.onNodeWithTag("inner").fetchSemanticsNode().boundsInRoot
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        assertEquals("the caller's padding is applied once", with(rule.density) { 16.dp.toPx() }, inner.left - root.left, 0.5f)
    }

    /** Whether [modifier] carries a `dropShadow` element, by its inspector name. */
    /** Whether [modifier] draws a drop shadow: `dropShadow`, or `glassShadow`, which draws the same (ADR-257 (h)). */
    private fun hasDropShadow(modifier: Modifier): Boolean = modifier.foldIn(false) { found, element ->
        found || (element as? InspectableValue)?.nameFallback in setOf("dropShadow", "glassShadow")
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
    fun shadowTokensAreWhatTheUserChoseOnTheFold() {
        assertEquals(0.25f, GlassTokens.shadowAlphaDark, 0f)
        assertEquals(0.12f, GlassTokens.shadowAlphaLight, 0f)
        assertEquals(12.dp, GlassTokens.shadowElevation)
    }

    @Test
    fun shadowAlphaFollowsTheTheme() {
        assertEquals(0.25f, glassShadowAlpha(dotmarkColors(dark = true, accent = Accent.MAUVE)), 0f)
        assertEquals(0.12f, glassShadowAlpha(dotmarkColors(dark = false, accent = Accent.MAUVE)), 0f)
    }

    @Test
    fun nativeBackendComposesAShadowedSurfaceAtItsSize() = assertShadowedSurfaceKeepsItsSize(NativeGlassBackend)

    @Test
    fun hazeBackendComposesAShadowedSurfaceAtItsSize() = assertShadowedSurfaceKeepsItsSize(HazeGlassBackend)

    @Test
    fun noBlurBackendComposesAShadowedSurfaceAtItsSize() = assertShadowedSurfaceKeepsItsSize(NoBlurGlassBackend)

    @Test
    fun nativeBackendAppliesTheCallersModifierOnce() = assertTheCallersModifierIsAppliedOnce(NativeGlassBackend)

    @Test
    fun hazeBackendAppliesTheCallersModifierOnce() = assertTheCallersModifierIsAppliedOnce(HazeGlassBackend)

    @Test
    fun noBlurBackendAppliesTheCallersModifierOnce() = assertTheCallersModifierIsAppliedOnce(NoBlurGlassBackend)

    @Test
    fun theShadowIsChainedBeforeTheBackendModifier() {
        val backend = RecordingBackend()
        renderShadowed(backend, shadow = true)
        assertTrue("the backend did not receive the dropShadow", hasDropShadow(backend.receivers.last()))
    }

    @Test
    fun aSurfaceThatDoesNotOptInHasNoShadow() {
        val backend = RecordingBackend()
        renderShadowed(backend, shadow = false)
        assertFalse("a surface without shadow = true got a dropShadow", hasDropShadow(backend.receivers.last()))
    }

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
