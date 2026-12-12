package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.components.ActionPill
import dev.tonatiuham.dotmark.ui.components.ActionPillFace
import dev.tonatiuham.dotmark.ui.components.ActionPillLook
import dev.tonatiuham.dotmark.ui.components.PanelIcon
import dev.tonatiuham.dotmark.ui.components.actionPillFace
import dev.tonatiuham.dotmark.ui.components.drawBinIcon
import dev.tonatiuham.dotmark.ui.components.drawChecklistIcon
import dev.tonatiuham.dotmark.ui.components.drawNoteIcon
import dev.tonatiuham.dotmark.ui.components.drawSwapIcon
import dev.tonatiuham.dotmark.ui.glass.RimParams
import dev.tonatiuham.dotmark.ui.glass.glassShadow
import dev.tonatiuham.dotmark.ui.morph.windowPixels
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.sheets.EditSheet
import dev.tonatiuham.dotmark.ui.sheets.FIX_CHILD
import dev.tonatiuham.dotmark.ui.sheets.MalformedFixSheet
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import java.time.LocalDate
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The buttons of the create and edit panel (spec 01 section 7.2, ADR-239, ADR-242 (d)). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ActionPillTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var taps = 0

    /** What a panel of glass looks like over nothing. */
    private val panels = mapOf(ThemeMode.DARK to Color(0xFF313244), ThemeMode.LIGHT to Color(0xFFEFF1F5))

    private fun show(theme: ThemeMode = ThemeMode.DARK, fontScale: Float = 1f, content: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                DotmarkTheme(themeMode = theme) {
                    Box(Modifier.fillMaxSize().background(panels.getValue(theme))) { content() }
                }
            }
        }
        rule.waitForIdle()
    }

    /** One pill, [wide] if it is told. */
    @Composable
    private fun One(
        label: String = LABEL,
        look: ActionPillLook = ActionPillLook.TONAL,
        icon: PanelIcon? = { color, stroke -> drawSwapIcon(color, stroke) },
        enabled: Boolean = true,
        wide: Dp? = null,
    ) {
        val size = if (wide == null) Modifier else Modifier.width(wide)
        ActionPill(label, onClick = { taps++ }, modifier = size.testTag(PILL), look = look, icon = icon, enabled = enabled)
    }

    private fun SemanticsNode.place(): Rect = Rect(positionInRoot, size.toSize())

    private fun pill(label: String): Rect = rule.onNodeWithText(label).fetchSemanticsNode().place()

    private fun label(text: String): SemanticsNode = rule.onNode(hasText(text), useUnmergedTree = true).fetchSemanticsNode()

    private fun icon(): SemanticsNode = rule.onNodeWithTag("actionPillIcon", useUnmergedTree = true).fetchSemanticsNode()

    /** The lines [text] is written in, after checking that the whole of it can be read. */
    private fun lines(text: String): List<String> {
        val found = mutableListOf<TextLayoutResult>()
        label(text).config[SemanticsActions.GetTextLayoutResult].action!!(found)
        val layout = found.single()
        val cut = layout.didOverflowHeight || (0 until layout.lineCount).any { layout.getLineRight(it) - layout.getLineLeft(it) > layout.size.width + 0.5f }
        assertTrue("«$text» is cut", !cut)
        return List(layout.lineCount) { text.substring(layout.getLineStart(it), layout.getLineEnd(it)).trim() }
    }

    /** [text] is whole in its pill: no word is broken and it does not come out of it. */
    private fun assertWhole(text: String) {
        assertEquals("the words of «$text»", text.split(" "), lines(text).flatMap { it.split(" ") })
        val (inside, outside) = label(text).place() to pill(text)
        assertTrue("$text: $inside in $outside", inside.left >= outside.left && inside.right <= outside.right)
        assertTrue("$text: $inside in $outside", inside.top >= outside.top && inside.bottom <= outside.bottom)
    }

    // ---- Its size ----

    @Test
    fun itIs52DpHighAndItsIconIsAtTheLeftOfItsLabel() {
        show { One(wide = 200.dp) }
        assertEquals(52f, pill(LABEL).height, 0f)
        rule.onNodeWithTag(PILL).assertHasClickAction()
        assertTrue("to the touch", rule.onNodeWithTag(PILL).fetchSemanticsNode().touchBoundsInRoot.height >= 48f)
        val (icon, label) = icon().place() to label(LABEL).place()
        assertTrue("$icon, $label", pill(LABEL).left < icon.left && icon.right < label.left)
        assertEquals("on one line", icon.center.y, label.center.y, 1f)
        assertEquals("both at the left", 16f, icon.left - pill(LABEL).left, 0f)
    }

    @Test
    fun aLabelThatDoesNotFitGoesToASecondLineAndIsNotCut() {
        show { One(wide = 136.dp) }
        assertEquals(listOf("Convertir", "en nota"), lines(LABEL))
        assertWhole(LABEL)
        assertTrue(pill(LABEL).height >= 52f)
    }

    @Test
    fun withTheLargestFontThePillGrowsToHoldItsLabel() {
        show(fontScale = 2f) { One(wide = 200.dp) }
        assertEquals(listOf("Convertir", "en nota"), lines(LABEL))
        assertWhole(LABEL)
        assertTrue("${pill(LABEL)}", pill(LABEL).height > 52f)
    }

    // ---- In the panel ----

    private val buttons = listOf("Añadir subtarea", "Añadir subnota", "Convertir en nota", "Borrar", "Guardar cambios")

    private fun showPanel(wide: Dp, fontScale: Float) {
        val row = EntryRow(
            "k", 3, 0, RowKind.Task(TaskState.PENDING), "llamar", emptyList(), LocalDate.of(2026, 12, 1),
            isContext = false, firstLevel = true,
        )
        show(fontScale = fontScale) {
            Box(Modifier.width(wide).fillMaxHeight()) {
                EditSheet(
                    row = row,
                    suggestions = emptyList(),
                    busy = false,
                    canMakeChild = true,
                    onSave = { _, _ -> },
                    onAddChild = { _, _, _ -> },
                    onConvert = { _, _ -> },
                    onFixHoist = {},
                    onFixChild = {},
                    onDelete = {},
                    onDismiss = {},
                )
            }
        }
    }

    private fun assertApart(wide: Float) {
        val (subtask, subnote) = pill("Añadir subtarea") to pill("Añadir subnota")
        assertTrue("side by side: $subtask, $subnote", subtask.right + 8f <= subnote.left)
        assertEquals("as high one as the other", subtask.size, subnote.size)
        val (delete, save) = pill("Borrar") to pill("Guardar cambios")
        assertTrue("apart: $delete, $save", delete.right + 8f <= save.left)
        assertEquals("on one line", delete.center.y, save.center.y, 1f)
        assertEquals("at the edges of the panel", 16f to wide - 16f, delete.left to save.right)
    }

    @Test
    fun inTheNarrowestPanelEveryButtonIsWholeAndApart() {
        showPanel(320.dp, fontScale = 1f)
        buttons.forEach(::assertWhole)
        assertApart(320f)
        assertEquals(listOf("Añadir", "subtarea"), lines("Añadir subtarea"))
    }

    @Test
    @Config(qualifiers = "w480dp-h960dp")
    fun withTheLargestFontEveryButtonIsWholeAndApart() {
        showPanel(480.dp, fontScale = 2f)
        buttons.forEach(::assertWhole)
        assertApart(480f)
    }

    @Test
    fun withTheLargestFontInTheNarrowestPanelNothingIsCut() {
        showPanel(320.dp, fontScale = 2f)
        buttons.forEach(::lines)
        assertApart(320f)
        assertWhole("Borrar")
    }

    // ---- What it feels and sounds like ----

    @Test
    fun pressedItShrinksAndComesBack() {
        show { One(wide = 200.dp) }
        val rest = label(LABEL).boundsInRoot.width
        rule.onNodeWithTag(PILL).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals(rest * MotionTokens.PRESS_SCALE, label(LABEL).boundsInRoot.width, 0.5f)
        assertEquals("not yet", 0, taps)

        rule.onNodeWithTag(PILL).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assertEquals(rest, label(LABEL).boundsInRoot.width, 0f)
        assertEquals(1, taps)
    }

    @Test
    fun disabledItNeitherPressesNorAnswers() {
        show { One(wide = 200.dp, enabled = false) }
        val rest = label(LABEL).boundsInRoot.width
        rule.onNodeWithTag(PILL).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals(rest, label(LABEL).boundsInRoot.width, 0f)
        rule.onNodeWithTag(PILL).performTouchInput { up() }
        rule.onNodeWithTag(PILL).performClick()
        assertEquals(0, taps)
        rule.onNodeWithTag(PILL).assertIsNotEnabled()
    }

    @Test
    fun talkBackHearsItsLabelOnceAsAButtonAndNotItsIcon() {
        show { One() }
        val spoken = rule.onAllNodes(
            SemanticsMatcher("says something") {
                it.config.getOrNull(SemanticsProperties.Text) != null ||
                    it.config.getOrNull(SemanticsProperties.ContentDescription) != null
            },
        ).fetchSemanticsNodes().single()
        assertEquals(LABEL, spoken.config[SemanticsProperties.Text].joinToString(" "))
        assertNull(spoken.config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals(Role.Button, spoken.config.getOrNull(SemanticsProperties.Role))
        assertNull(icon().config.getOrNull(SemanticsProperties.ContentDescription))
    }

    // ---- What it looks like ----

    private fun pixel(x: Int, y: Int): Color = Color(windowPixels(rule.activity).getPixel(x, y))

    private fun far(a: Color, b: Color): Float = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    private fun assertColour(message: String, expected: Color, actual: Color) =
        assertTrue("$message: ${actual.hex()} and not ${expected.hex()}", far(expected, actual) < 0.012f)

    private fun Color.hex() = "#%02x%02x%02x".format((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

    private fun light(color: Color): Float = color.red + color.green + color.blue

    /** The fills of ADR-242 (d) on the panel of [theme]. */
    private fun assertLooks(theme: ThemeMode, tonal: Color, delete: Color, accent: Color) {
        var look by mutableStateOf(ActionPillLook.TONAL)
        val panel = panels.getValue(theme)
        show(theme) { One(look = look, wide = 200.dp) }

        /** Where nothing is written and there is no light. */
        fun fill(): Color = pixel(110, 41)

        assertColour("the tonal one", tonal.compositeOver(panel), fill())
        assertTrue("it is lighter than the panel", light(fill()) > light(panel) + 0.02f)
        assertTrue("its edge is lighter at the top", light(pixel(170, 0)) >= light(fill()))
        assertTrue("it is round", listOf(pixel(1, 1), pixel(198, 50)).all { light(it) <= light(panel) })

        look = ActionPillLook.DELETE
        rule.waitForIdle()
        assertColour("the delete one", delete.compositeOver(panel), fill())

        look = ActionPillLook.ACCENT
        rule.waitForIdle()
        assertColour("the accent one", accent, fill())
    }

    @Test
    fun theThreeLooksInTheDarkTheme() = assertLooks(
        ThemeMode.DARK,
        tonal = Color(0xFF45475A).copy(alpha = 0.60f),
        delete = RED.copy(alpha = 0.15f),
        accent = Color(0xFFCBA6F7),
    )

    @Test
    fun theThreeLooksInTheLightTheme() = assertLooks(
        ThemeMode.LIGHT,
        tonal = Color.White.copy(alpha = 0.60f),
        delete = RED,
        accent = Color(0xFFCBA6F7),
    )

    @Test
    fun theDeleteOneHasAnEdgeOfItsColourInTheDarkTheme() {
        show { One(look = ActionPillLook.DELETE, wide = 200.dp) }
        for (y in listOf(0, 51)) {
            val (edge, inside) = pixel(100, y) to pixel(100, if (y == 0) 4 else 47)
            assertTrue("$y: ${edge.hex()}, ${inside.hex()}", edge.red - edge.green > inside.red - inside.green + 0.03f)
        }
    }

    // ---- Its light and its shadow ----

    private val pills = panels.keys.flatMap { theme -> ActionPillLook.entries.map { theme to it } }

    /** Whether the button of this theme and look is of glass: the red one of the light theme and the accent one are not. */
    private fun Pair<ThemeMode, ActionPillLook>.isGlass() =
        second == ActionPillLook.TONAL || second == ActionPillLook.DELETE && first == ThemeMode.DARK

    /** Runs [check] for a pill of 200 × 52 in each theme and look. */
    private fun forEachPill(enabled: Boolean = true, check: (Pair<ThemeMode, ActionPillLook>) -> Unit) {
        var shown by mutableStateOf(pills.first())
        rule.setContent {
            DotmarkTheme(themeMode = shown.first) {
                Box(Modifier.fillMaxSize().background(panels.getValue(shown.first))) {
                    One(look = shown.second, enabled = enabled, wide = 200.dp)
                }
            }
        }
        for (pill in pills) {
            shown = pill
            rule.waitForIdle()
            check(pill)
        }
    }

    @Test
    fun theGlassHasALightInItsCornersAtTheTopLeftAndTheBottomRight() = forEachPill { pill ->
        val (fill, name) = pixel(110, 41) to "$pill"
        for ((x, y) in listOf(175 to 5, 24 to 46)) assertColour("$name, $x, $y", fill, pixel(x, y))
        for ((x, y) in listOf(24 to 5, 175 to 46)) {
            val corner = pixel(x, y)
            // White on the white of the light theme is not seen, and there is nothing to see on a solid button.
            if (pill.isGlass() && pill.first == ThemeMode.DARK) {
                assertTrue("$name, $x, $y: ${corner.hex()} on ${fill.hex()}", light(corner) > light(fill) + 0.1f)
            } else {
                assertColour("$name, $x, $y", fill, corner)
            }
        }
    }

    @Test
    fun theLightOfTheDeleteOneIsOfItsColour() {
        show { One(look = ActionPillLook.DELETE, wide = 200.dp) }
        val (corner, fill) = pixel(24, 5) to pixel(110, 41)
        assertTrue("${corner.hex()} on ${fill.hex()}", light(corner) > light(fill) + 0.1f)
        assertTrue("${corner.hex()} on ${fill.hex()}", corner.red - corner.green > fill.red - fill.green + 0.04f)
    }

    @Test
    fun theLightFadesTowardsTheMiddle() {
        show { One(wide = 200.dp) }
        val along = listOf(24, 60, 100, 130).map { light(pixel(it, 4)) }
        val down = listOf(4, 8, 12).map { light(pixel(50, it)) }
        for (lights in listOf(along, down)) assertTrue("$lights", lights.zipWithNext().all { (near, far) -> near > far })
    }

    @Test
    fun eachHasASoftShadowAroundItAndNotUnderIt() = forEachPill { pill ->
        val panel = panels.getValue(pill.first)
        val below = listOf(54, 57, 59).map { light(pixel(100, it)) }
        assertTrue("$pill: $below on ${light(panel)}", below.first() < light(panel) - 0.015f)
        assertEquals("$pill: it fades", below.sorted(), below)
        assertColour("$pill: it ends", panel, pixel(100, 72))
        assertTrue("$pill: at its sides too", light(pixel(203, 26)) < light(panel) - 0.015f)
        // That the fill is what the spec says, with nothing dark under it, is what `assertLooks` checks.
    }

    @Test
    fun aDisabledOneHasNeither() = forEachPill(enabled = false) { pill ->
        for ((x, y) in listOf(100 to 54, 203 to 26)) assertColour("$pill", panels.getValue(pill.first), pixel(x, y))
        for ((x, y) in listOf(24 to 5, 175 to 46)) assertColour("$pill", pixel(110, 41), pixel(x, y))
    }

    /** The shadow under the button [label], the last thing of a sheet, is whole: the sheet does not cut it. */
    private fun assertShadowUnder(label: String) {
        val place = pill(label)
        val below = (2..6).map { light(pixel(place.center.x.toInt(), place.bottom.toInt() + it)) }
        val sheet = light(pixel(place.center.x.toInt(), place.bottom.toInt() + 13))
        assertTrue("$below on $sheet", below.all { it < sheet - 0.004f })
        assertEquals("$below", below.sorted(), below)
    }

    @Test
    fun theFootOfThePanelDoesNotCutTheShadow() {
        showPanel(320.dp, fontScale = 1f)
        assertShadowUnder("Borrar")
    }

    @Test
    fun theSheetOfTheFixesDoesNotCutTheShadow() {
        show { MalformedFixSheet(canMakeChild = true, busy = false, onHoist = {}, onChild = {}, onDismiss = {}) }
        rule.waitForIdle()
        assertShadowUnder(FIX_CHILD)
    }

    @Test
    fun whatIsWrittenOnEachIsWhatTheSpecSays() {
        val (dark, light) = listOf(true, false).map { dotmarkColors(dark = it, accent = Accent.MAUVE) }
        val darkText = Color(0xFF1E1E2E)
        for (colors in listOf(dark, light)) {
            assertEquals(colors.textPrimary, actionPillFace(ActionPillLook.TONAL, enabled = true, colors).ink)
            assertEquals(darkText, actionPillFace(ActionPillLook.ACCENT, enabled = true, colors).ink)
            for (look in ActionPillLook.entries) {
                val off = actionPillFace(look, enabled = false, colors)
                assertEquals("as a disabled button of today", colors.textDim, off.ink)
                assertEquals("as a disabled button of today", colors.surface, off.fill)
            }
        }
        assertEquals(RED, actionPillFace(ActionPillLook.DELETE, enabled = true, dark).ink)
        assertEquals("dark on the solid red", darkText, actionPillFace(ActionPillLook.DELETE, enabled = true, light).ink)
    }

    @Test
    fun whatIsUnderItIsNotBlurred() {
        val (left, right) = Color(0xFF202020) to Color(0xFF808080)
        rule.setContent {
            DotmarkTheme(themeMode = ThemeMode.DARK) {
                Box {
                    Row {
                        Box(Modifier.width(100.dp).fillMaxHeight().background(left))
                        Box(Modifier.width(100.dp).fillMaxHeight().background(right))
                    }
                    One(label = "a", icon = null, wide = 200.dp)
                }
            }
        }
        rule.waitForIdle()
        val tonal = Color(0xFF45475A).copy(alpha = 0.60f)
        assertColour("up to the line", tonal.compositeOver(left), pixel(99, 40))
        assertColour("from the line", tonal.compositeOver(right), pixel(100, 40))
    }

    @Test
    fun everyIconIsDrawnInTheColourOfTheLabel() {
        val icons = mapOf<String, PanelIcon>(
            "list" to { color, stroke -> drawChecklistIcon(color, stroke) },
            "note" to { color, stroke -> drawNoteIcon(color, stroke) },
            "swap" to { color, stroke -> drawSwapIcon(color, stroke) },
            "bin" to { color, stroke -> drawBinIcon(color, stroke) },
        )
        var name by mutableStateOf(icons.keys.first())
        show { One(icon = icons.getValue(name), wide = 200.dp) }
        val ink = dotmarkColors(dark = true, accent = Accent.MAUVE).textPrimary
        val drawn = icons.keys.map { key ->
            name = key
            rule.waitForIdle()
            val place = icon().place()
            assertEquals("$key: $place", 24f, place.width, 0f)
            val pixels = windowPixels(rule.activity)
            val inked = (place.left.toInt() until place.right.toInt()).flatMap { x ->
                (place.top.toInt() until place.bottom.toInt())
                    .filter { y -> far(Color(pixels.getPixel(x, y)), ink) < 0.05f }
                    .map { y -> x to y }
            }
            assertTrue("$key is drawn: ${inked.size}", inked.size in 20..300)
            inked.toSet()
        }
        assertEquals("they are four icons", 4, drawn.distinct().size)
    }

    // ---- The values of the user ----

    /** Those of ADR-242 (d), which the user accepted as built on the Z Fold on 2026-12-09. */
    @Test
    fun theValuesTheUserChoseOnTheFold() {
        for (dark in listOf(true, false)) {
            val colors = dotmarkColors(dark, Accent.MAUVE)
            // The shadow is glass.shadow whatever it is: its value is chosen in plan 05.1-13.
            val shadow = glassShadow(colors)
            val tonal = if (dark) Color(0xFF45475A) else Color.White
            assertEquals(
                "an action, dark: $dark",
                ActionPillFace(tonal.copy(alpha = 0.60f), colors.textPrimary, RimParams(), Color.White.copy(alpha = 0.21f), shadow),
                actionPillFace(ActionPillLook.TONAL, enabled = true, colors),
            )
            val delete = if (dark) {
                val edge = RimParams(topAlpha = 0.35f, sideAlpha = 0.35f, color = RED)
                ActionPillFace(RED.copy(alpha = 0.15f), RED, edge, RED.copy(alpha = 0.21f), shadow)
            } else {
                ActionPillFace(RED, Color(0xFF1E1E2E), shadow = shadow)
            }
            assertEquals("Borrar, dark: $dark", delete, actionPillFace(ActionPillLook.DELETE, enabled = true, colors))
        }

        showPanel(320.dp, fontScale = 1f)
        val (subtask, subnote) = pill("Añadir subtarea") to pill("Añadir subnota")
        val convert = pill("Convertir en nota")
        assertEquals("between the columns", 16f, subnote.left - subtask.right, 0.5f)
        assertEquals("between the rows", 16f, convert.top - subtask.bottom, 0.5f)
        assertEquals("over the foot", 32f, minOf(pill("Borrar").top, pill("Guardar cambios").top) - convert.bottom, 0.5f)
    }

    private companion object {
        const val PILL = "pill"
        const val LABEL = "Convertir en nota"
        val RED = Color(0xFFF38BA8)
    }
}
