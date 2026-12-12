package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val OUTER_SCREEN = "w411dp-h891dp"
private const val INNER_SCREEN = "w933dp-h704dp"
private const val COMPOSER = "Agregar tarea"
private const val PLUS = "Agregar"
private const val HANDLE = "composerHandle"

/**
 * The ways out of the panel "Crear" (spec 07 section 4.1, ADR-252) in the real app: the "×" and the drag handle go back into
 * the "+" as the scrim does, the handle follows the finger and a short drag springs back, and nothing that closes it writes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MorphCreatePanelTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var app: LaunchedApp
    private lateinit var plus: Rect
    private lateinit var rest: Rect

    private fun launch(layout: PaneLayout = PaneLayout.ONE) {
        app = rule.launchApp(folder, layout)
        plus = rule.onNodeWithContentDescription(PLUS).fetchSemanticsNode().boundsInRoot
    }

    private fun openComposer() {
        rule.onNodeWithContentDescription(PLUS).performClick()
        rule.waitForIdle()
        rest = checkNotNull(rule.surfaceBounds(COMPOSER))
    }

    private fun cross() = rule.onNode(hasContentDescription("Cerrar") and hasClickAction())

    private fun px(dp: Float): Float = with(rule.density) { dp.dp.toPx() }

    /** Puts a finger on the handle and moves it [by] dp down, slowly, without lifting it. */
    private fun holdTheHandle(by: Float) {
        rule.onNodeWithTag(HANDLE, useUnmergedTree = true).performTouchInput {
            down(center)
            val steps = 10
            repeat(steps) {
                advanceEventTime(60)
                moveBy(Offset(0f, px(by) / steps))
            }
        }
        rule.waitForIdle()
    }

    private fun lift() {
        rule.onNodeWithTag(HANDLE, useUnmergedTree = true).performTouchInput {
            advanceEventTime(60)
            up()
        }
        rule.waitForIdle()
    }

    private fun assertBackInThePlus(how: String) {
        assertNull("$how: the composer is gone", rule.surfaceBounds(COMPOSER))
        assertNull("$how: the composer is closed", app.viewModel.composer.value)
        assertBounds("$how: the + is back in its place", plus, rule.onNodeWithContentDescription(PLUS).fetchSemanticsNode().boundsInRoot)
    }

    private fun assertTheCrossGoesBackIntoThePlus() {
        openComposer()
        val closed = rule.eachFrame(change = { cross().performClick() }) { rule.surfaceBounds(COMPOSER) }.filterNotNull()

        assertBounds("the close starts on the composer", rest, closed.first())
        assertBounds("the last frame of the close is the +", plus, closed.last())
        assertBackInThePlus("×")
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun theCrossGoesBackIntoThePlusOnOnePane() {
        launch()
        assertTheCrossGoesBackIntoThePlus()
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theCrossGoesBackIntoThePlusOnTwoPanes() {
        launch(PaneLayout.TWO)
        assertTheCrossGoesBackIntoThePlus()
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun draggingTheHandleFollowsTheFingerAndGoesBackIntoThePlus() {
        launch()
        openComposer()

        holdTheHandle(by = 160f)
        val held = checkNotNull(rule.surfaceBounds(COMPOSER))
        assertTrue("it follows the finger down: $rest to $held", held.top > rest.top + 1f)
        assertTrue("towards the +", held.width < rest.width - 1f)
        assertNotNull("still open while it is held", app.viewModel.composer.value)

        lift()
        assertBackInThePlus("the drag")
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun aShortDragOfTheHandleSpringsBack() {
        launch()
        openComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        holdTheHandle(by = 24f)
        lift()
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()

        assertNotNull("the composer is still open", app.viewModel.composer.value)
        assertBounds("and back at its place", rest, checkNotNull(rule.surfaceBounds(COMPOSER)))
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).fetchSemanticsNode()
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun noWayOfClosingThePanelWritesAnything() {
        launch()
        val original = app.file.readBytes()
        val ways = mapOf<String, () -> Unit>(
            "×" to { cross().performClick() },
            "atrás" to { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() } },
            "el velo" to {
                rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
                    down(topCenter)
                    up()
                }
            },
            "la barrita" to {
                holdTheHandle(by = 200f)
                lift()
            },
        )
        for ((how, closeIt) in ways) {
            openComposer()
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
            closeIt()
            rule.mainClock.advanceTimeBy(2_000)
            rule.waitForIdle()
            Thread.sleep(200)
            rule.waitForIdle()
            assertBackInThePlus(how)
            assertTrue("$how: nothing was written", app.file.readBytes().contentEquals(original))
        }
    }
}
