package dev.tonatiuham.dotmark.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.ui.components.TagPillKind
import dev.tonatiuham.dotmark.ui.components.pillFill
import dev.tonatiuham.dotmark.ui.components.pillInk
import dev.tonatiuham.dotmark.ui.filter.rangeEndLayer
import dev.tonatiuham.dotmark.ui.glass.glassTintFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spec 01 tokens (ADR-103..105) and roles (section 4.2, 4.3) checked by value on the JVM. */
class ThemeTokensTest {
    private fun hex(argb: Int): String = "#%06x".format(argb and 0xFFFFFF)

    private fun assertRgb(expected: String, actual: Color) {
        assertEquals(expected, hex(actual.toArgb()))
    }

    @Test
    fun accentOrderIsTagColorsOrder() {
        assertEquals(
            listOf(
                "ROSEWATER", "FLAMINGO", "PINK", "MAUVE", "RED", "MAROON", "PEACH",
                "YELLOW", "GREEN", "TEAL", "SKY", "SAPPHIRE", "BLUE", "LAVENDER",
            ),
            Accent.entries.map { it.name },
        )
    }

    @Test
    fun accentColorsAreTheMochaHex() {
        val expected = listOf(
            "#f5e0dc", "#f2cdcd", "#f5c2e7", "#cba6f7", "#f38ba8", "#eba0ac", "#fab387",
            "#f9e2af", "#a6e3a1", "#94e2d5", "#89dceb", "#74c7ec", "#89b4fa", "#b4befe",
        )
        assertEquals(expected, Accent.entries.map { hex(it.color().toArgb()) })
        Accent.entries.forEach { assertEquals(1f, it.color().alpha, 0f) }
    }

    @Test
    fun spacingAndRadiiMatchSpec() {
        assertEquals(listOf(4.dp, 8.dp, 12.dp, 16.dp, 24.dp, 32.dp), listOf(Spacing.xs, Spacing.sm, Spacing.md, Spacing.lg, Spacing.xl, Spacing.xxl))
        assertEquals(listOf(8.dp, 12.dp, 16.dp, 28.dp), listOf(Radii.chip, Radii.row, Radii.surface, Radii.sheet))
    }

    @Test
    fun glassTokensMatchSpec() {
        assertEquals(12.dp, GlassTokens.blurRail)
        assertEquals(28.dp, GlassTokens.blurSheet)
        assertEquals(0.72f, GlassTokens.tintDarkAlpha, 0f)
        assertEquals(0.80f, GlassTokens.tintLightAlpha, 0f)
        assertEquals(0f, GlassTokens.noise, 0f)
        assertEquals(0.35f, GlassTokens.rimTopAlpha, 0f)
        assertEquals(0.10f, GlassTokens.rimSideAlpha, 0f)
        assertEquals(1.dp, GlassTokens.rimWidth)
    }

    @Test
    fun darkRolesAreMocha() {
        val c = dotmarkColors(dark = true, accent = Accent.MAUVE)
        assertRgb("#1e1e2e", c.background)
        assertRgb("#313244", c.surface)
        assertRgb("#cdd6f4", c.textPrimary)
        assertRgb("#a6adc8", c.textSecondary)
        assertRgb("#7f849c", c.textDim)
        assertRgb("#a6e3a1", c.stateDone)
        assertRgb("#89b4fa", c.stateMigrated)
        assertRgb("#eba0ac", c.stateCancelled)
        assertRgb("#7f849c", c.stateUnknown)
        assertRgb("#f9e2af", c.warning)
        assertRgb("#f38ba8", c.error)
        assertRgb("#cba6f7", c.accent)
        assertRgb("#1e1e2e", c.onAccent)
    }

    @Test
    fun selectionIsOverlay2AtQuarterOpacity() {
        val c = dotmarkColors(dark = true, accent = Accent.MAUVE)
        assertRgb("#9399b2", c.selection.copy(alpha = 1f))
        assertEquals(0.25f, c.selection.alpha, 0.005f)
    }

    @Test
    fun lightRolesAreLatteNeutralsWithMochaAccentFills() {
        val c = dotmarkColors(dark = false, accent = Accent.MAUVE)
        assertRgb("#eff1f5", c.background)
        assertRgb("#ccd0da", c.surface)
        assertRgb("#4c4f69", c.textPrimary)
        assertRgb("#6c6f85", c.textSecondary)
        assertRgb("#8c8fa1", c.textDim)
        assertRgb("#cba6f7", c.accent)
        assertRgb("#1e1e2e", c.onAccent)
        assertRgb("#a6e3a1", c.stateDone)
    }

    @Test
    fun accentFollowsTheChoice() {
        assertRgb("#74c7ec", dotmarkColors(dark = true, accent = Accent.SAPPHIRE).accent)
        assertRgb("#74c7ec", dotmarkColors(dark = false, accent = Accent.SAPPHIRE).accent)
    }

    @Test
    fun glassUnderlayIsSurface0InDarkAndLatteBaseInLight() {
        assertRgb("#313244", dotmarkColors(dark = true, accent = Accent.MAUVE).glassUnderlay)
        assertRgb("#eff1f5", dotmarkColors(dark = false, accent = Accent.MAUVE).glassUnderlay)
    }

    /** ADR-242 (d): Surface1 in the dark theme and white in the light one. */
    @Test
    fun theFillOfAnActionButtonIsSurface1InDarkAndWhiteInLight() {
        assertRgb("#45475a", dotmarkColors(dark = true, accent = Accent.MAUVE).tonal)
        assertRgb("#ffffff", dotmarkColors(dark = false, accent = Accent.MAUVE).tonal)
    }

    @Test
    fun typographyMatchesSpec() {
        val t = DotmarkTypography
        assertEquals(22.sp, t.titleLarge.fontSize)
        assertEquals(28.sp, t.titleLarge.lineHeight)
        assertEquals(400, t.titleLarge.fontWeight?.weight)
        assertEquals(16.sp, t.bodyLarge.fontSize)
        assertEquals(24.sp, t.bodyLarge.lineHeight)
        assertEquals(400, t.bodyLarge.fontWeight?.weight)
        assertEquals(14.sp, t.labelLarge.fontSize)
        assertEquals(20.sp, t.labelLarge.lineHeight)
        assertEquals(500, t.labelLarge.fontWeight?.weight)
        assertEquals(12.sp, t.bodySmall.fontSize)
        assertEquals(16.sp, t.bodySmall.lineHeight)
        assertEquals(400, t.bodySmall.fontWeight?.weight)
        assertEquals(12.sp, t.labelMedium.fontSize)
        assertEquals(16.sp, t.labelMedium.lineHeight)
        assertEquals(500, t.labelMedium.fontWeight?.weight)
    }

    /** Spec 01 section 7.2: on every pill the dark or the light, whichever is easier to read, and easy enough. */
    @Test
    fun whatIsWrittenOnAPillIsTheMoreReadableOfTheDarkAndTheLight() {
        val (darkInk, lightInk) = Color(0xFF1E1E2E) to Color(0xFFCDD6F4)
        for (theme in listOf(true, false)) for (accent in Accent.entries) for (kind in TagPillKind.entries) {
            val colors = dotmarkColors(dark = theme, accent = Accent.MAUVE)
            val seen = pillFill(accent.color(), kind).compositeOver(colors.glassUnderlay)
            val ink = pillInk(accent.color(), kind, colors)
            val other = if (ink == darkInk) lightInk else darkInk
            val pill = "$accent $kind, dark theme $theme"
            assertTrue("$pill: $ink", ink == darkInk || ink == lightInk)
            assertTrue("$pill: the other reads better", contrast(ink, seen) >= contrast(other, seen))
            assertTrue("$pill: ${contrast(ink, seen)}", contrast(ink, seen) > 4.4f)
        }
        assertEquals(lightInk, inkOn(Color.Black))
        assertEquals(darkInk, inkOn(Color.White))
    }

    /**
     * The corrected P-5 of ADR-264: the number over the first and the last day of a range, which have the band of `selection`
     * and a second layer of half its strength, over the glass of the popover over each of the three backgrounds, is at least
     * 4.5 to 1 in both themes. The numbers are printed for the SUMMARY, with the full-strength layer the first P-5 had.
     */
    @Test
    fun theNumberOverTheEndsOfARangeHasAtLeastFourPointFiveToOneOverTheGlassOfThePopoverInBothThemes() {
        for (dark in listOf(true, false)) {
            val colors = dotmarkColors(dark = dark, accent = Accent.MAUVE)
            val backdrops = listOf("background" to colors.background, "surface" to colors.surface, "backgroundSecondary" to colors.backgroundSecondary)
            for ((name, backdrop) in backdrops) {
                val glass = glassTintFor(colors, accentTint = false).compositeOver(backdrop)
                val band = colors.selection.compositeOver(glass)
                val end = rangeEndLayer(colors).compositeOver(band)
                val full = colors.selection.compositeOver(band)
                val ratio = contrast(colors.textPrimary, end)
                println("CONTRAST dark=$dark over $name: end ${"%.2f".format(ratio)}, band only ${"%.2f".format(contrast(colors.textPrimary, band))}, full-strength end ${"%.2f".format(contrast(colors.textPrimary, full))}")
                assertTrue("dark=$dark over $name: $ratio", ratio >= 4.5f)
            }
        }
    }

    @Test
    fun theContrastOfTwoColorsIsThatOfWcag() {
        assertEquals(21f, contrast(Color.Black, Color.White), 0.01f)
        assertEquals(21f, contrast(Color.White, Color.Black), 0.01f)
        assertEquals(1f, contrast(Color.Red, Color.Red), 0f)
        assertEquals(4f, contrast(Color.Red, Color.White), 0.01f)
    }
}
