package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.morph.windowPixels
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.ComposerMode
import dev.tonatiuham.dotmark.ui.sheets.EntryComposer
import dev.tonatiuham.dotmark.ui.sheets.TAG_FIELD_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_ROW_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The tag of the drag handle of the panel "Crear". */
private const val HANDLE = "composerHandle"

/**
 * The panel "Crear" of spec 07 section 4.1 (ADR-252): its parts in the order of the mockup, the segmented selector Tarea / Nota,
 * the primary button that is dimmed and inert while there is nothing to create, and the three ways of the panel itself to
 * close ("×" and the drag handle) that write nothing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class CreatePanelTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private data class Confirmed(val kind: NewEntryKind, val text: String, val tags: List<String>)

    private val confirmed = mutableListOf<Confirmed>()
    private var dismissed = 0

    private fun show(
        mode: ComposerMode = ComposerMode.NEW,
        startKind: NewEntryKind = NewEntryKind.TASK,
        theme: ThemeMode = ThemeMode.DARK,
    ) {
        rule.setContent {
            DotmarkTheme(themeMode = theme) {
                EntryComposer(
                    mode = mode,
                    startKind = startKind,
                    suggestions = listOf("CASA", "PSICO"),
                    busy = false,
                    onConfirm = { kind, text, tags -> confirmed += Confirmed(kind, text, tags) },
                    onDismiss = { dismissed++ },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun option(label: String) = rule.onNode(hasText(label) and isSelectable())

    private fun close() = rule.onNode(hasContentDescription("Cerrar") and hasClickAction())

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    // --- The parts and their order ----------------------------------------------------------------------------------

    @Test
    fun thePanelHasItsPartsInTheOrderOfTheMockup() {
        show()
        val handle = bounds(HANDLE)
        val title = rule.onNodeWithText("Crear").fetchSemanticsNode().boundsInRoot
        val text = bounds(COMPOSER_TEXT_TAG)
        val tags = bounds(TAG_FIELD_TAG)
        val row = bounds(TAG_ROW_TAG)
        val selector = option("Tarea").fetchSemanticsNode().boundsInRoot
        val confirm = bounds(COMPOSER_CONFIRM_TAG)
        val cross = close().fetchSemanticsNode().boundsInRoot

        assertEquals("the handle is in the middle", text.center.x, handle.center.x, 1f)
        assertTrue("the handle is small", handle.width < text.width / 4f)
        assertTrue("the handle is above the title", handle.bottom <= title.top)
        assertEquals("the title starts with the fields", text.left, title.left, 2f)
        assertTrue("the title is above the text", title.bottom <= text.top)
        assertTrue("the text is above the tags", text.bottom <= tags.top)
        assertTrue("the tags are above their row", tags.bottom <= row.top)
        assertTrue("the row is above the selector", row.bottom <= selector.top)
        assertTrue("the selector is above the button", selector.bottom <= confirm.top)
        assertEquals("the selector is at the end", text.right, option("Nota").fetchSemanticsNode().boundsInRoot.right, 1f)
        assertTrue("the selector is at the end", selector.left > text.center.x)
        assertEquals("the button is at the end", text.right, confirm.right, 1f)
        assertEquals("the × is on the row of the button", confirm.center.y, cross.center.y, 1f)
        assertTrue("the × is at the start", cross.right < text.center.x && cross.left < text.left + 8f)
    }

    @Test
    fun theChildComposerHasTheSameDesignWithTheTitleCrearAndNoSelector() {
        show(mode = ComposerMode.CHILD, startKind = NewEntryKind.NOTE)

        rule.onNodeWithText("Crear").assertExists()
        rule.onNodeWithTag(HANDLE, useUnmergedTree = true).assertExists()
        close().assertExists()
        rule.onAllNodesWithText("Tarea").assertCountEquals(0)
        rule.onAllNodesWithText("Nota").assertCountEquals(0)
        rule.onNodeWithText("Agregar nota").assertExists()
        rule.onNodeWithText("Escribe una nota").assertExists()
    }

    // --- The segmented selector Tarea / Nota ---------------------------------------------------------------------------

    @Test
    fun theSelectorIsAPairOfOptionsThatSwitchesTheKindAndTheLabels() {
        show()
        option("Tarea").assert(hasRole(Role.RadioButton)).assertIsSelected()
        option("Nota").assert(hasRole(Role.RadioButton)).assertIsNotSelected()
        rule.onNodeWithText("Escribe una tarea").assertExists()

        option("Nota").performClick()

        option("Nota").assertIsSelected()
        option("Tarea").assertIsNotSelected()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assert(hasText("Agregar nota"))
        rule.onNodeWithText("Escribe una nota").assertExists()
        rule.onAllNodesWithText("Agregar tarea").assertCountEquals(0)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("idea")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        assertEquals(listOf(Confirmed(NewEntryKind.NOTE, "idea", emptyList())), confirmed)

        option("Tarea").performClick()
        option("Tarea").assertIsSelected()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assert(hasText("Agregar tarea"))
    }

    @Test
    fun theLabelsChangeWithAShortTransition() {
        show()
        rule.mainClock.autoAdvance = false
        option("Nota").performClick()
        fun shown(text: String) = rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().size
        var frames = 0
        while (shown("Agregar nota") == 0 && frames++ < 20) rule.mainClock.advanceTimeByFrame()

        for (both in listOf("Agregar tarea", "Agregar nota", "Escribe una tarea", "Escribe una nota")) {
            rule.onAllNodesWithText(both, useUnmergedTree = true).assertCountEquals(1)
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.mainClock.autoAdvance = true
        rule.onAllNodesWithText("Agregar tarea", useUnmergedTree = true).assertCountEquals(0)
        rule.onAllNodesWithText("Escribe una tarea", useUnmergedTree = true).assertCountEquals(0)
    }

    // --- The primary button ------------------------------------------------------------------------------------------

    @Test
    fun theDisabledButtonCannotBePressedAndTurnsOnAtTheFirstCharacter() {
        show()
        val button = rule.onNodeWithTag(COMPOSER_CONFIRM_TAG)

        button.assertIsNotEnabled()
        button.performClick()
        assertEquals(emptyList<Confirmed>(), confirmed)

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("l")
        button.assertIsEnabled()
        button.performClick()
        assertEquals(listOf(Confirmed(NewEntryKind.TASK, "l", emptyList())), confirmed)
    }

    private fun pixel(at: Offset): Color = Color(windowPixels(rule.activity).getPixel(at.x.toInt(), at.y.toInt()))

    private fun assertNear(message: String, expected: Color, actual: Color) {
        val far = maxOf(abs(expected.red - actual.red), abs(expected.green - actual.green), abs(expected.blue - actual.blue))
        assertTrue("$message: $expected and $actual", far < 0.04f)
    }

    private fun assertDimmedAt40(theme: ThemeMode) {
        show(theme = theme)
        val shape = bounds(COMPOSER_CONFIRM_TAG)
        val cross = close().fetchSemanticsNode().boundsInRoot
        val inside = Offset(shape.center.x, shape.top + with(rule.density) { 6.dp.toPx() })
        val behind = Offset((cross.right + shape.left) / 2f, inside.y)
        val panel = pixel(behind)
        val dimmed = pixel(inside)

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("l")
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        val lit = pixel(inside)

        assertEquals("it keeps its shape", shape.height, bounds(COMPOSER_CONFIRM_TAG).height, 0.5f)
        assertEquals("it keeps its place", shape.right, bounds(COMPOSER_CONFIRM_TAG).right, 0.5f)
        assertTrue("lit it is not the panel", abs(lit.blue - panel.blue) + abs(lit.red - panel.red) > 0.1f)
        assertNear("dimmed it is its face at 40 %", lit.copy(alpha = 0.4f).compositeOver(panel), dimmed)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun disabledTheButtonKeepsItsShapeAndAccentAt40PercentInTheDarkTheme() = assertDimmedAt40(ThemeMode.DARK)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun disabledTheButtonKeepsItsShapeAndAccentAt40PercentInTheLightTheme() = assertDimmedAt40(ThemeMode.LIGHT)

    // --- Closing: "×" and the drag handle ----------------------------------------------------------------------------

    @Test
    fun theCrossIsAButtonThatSaysCerrarAndClosesWithoutCreating() {
        show()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        close().assert(hasRole(Role.Button))
        close().performClick()

        assertEquals(1, dismissed)
        assertEquals(emptyList<Confirmed>(), confirmed)
    }

    private fun dragHandle(by: Float, millis: Long) {
        val px = with(rule.density) { by.dp.toPx() }
        rule.onNodeWithTag(HANDLE, useUnmergedTree = true).performTouchInput {
            if (px >= 0f) {
                swipeDown(startY = center.y, endY = center.y + px, durationMillis = millis)
            } else {
                swipeUp(startY = center.y, endY = center.y + px, durationMillis = millis)
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun draggingTheHandleDownFarClosesWithoutCreating() {
        show()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        dragHandle(by = 200f, millis = 2_000)

        assertEquals(1, dismissed)
        assertEquals(emptyList<Confirmed>(), confirmed)
    }

    @Test
    fun aFlingOfTheHandleCloses() {
        show()
        dragHandle(by = 60f, millis = 40)
        assertEquals(1, dismissed)
    }

    @Test
    fun aShortSlowDragOrOneUpDoesNotClose() {
        show()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        dragHandle(by = 30f, millis = 1_500)
        dragHandle(by = -200f, millis = 300)

        assertEquals(0, dismissed)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assert(hasText("llamar"))
        assertEquals(emptyList<Confirmed>(), confirmed)
    }
}
