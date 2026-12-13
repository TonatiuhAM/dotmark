package dev.tonatiuham.dotmark.ui.morph

import android.provider.Settings
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProblemKind
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val COMPOSER = "Agregar tarea"
private const val PLUS = "Agregar"

/** The back gesture over an open surface (spec 18 §3.5, MORPH-21): it follows the finger, and is taken back or completed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MorphBackTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var app: LaunchedApp
    private lateinit var plus: Rect
    private lateinit var rest: Rect

    private fun launch(after: List<String> = emptyList()) {
        app = rule.launchApp(folder, after = after)
        plus = rule.onNodeWithContentDescription(PLUS).fetchSemanticsNode().boundsInRoot
    }

    private fun launchWithTheComposer() {
        launch()
        openComposer()
    }

    private fun openComposer() {
        rule.onNodeWithContentDescription(PLUS).performClick()
        rule.waitForIdle()
        rest = checkNotNull(rule.surfaceBounds(COMPOSER))
    }

    private fun back(event: OnBackPressedDispatcher.() -> Unit) =
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.event() }

    private fun at(progress: Float) = BackEventCompat(0f, 400f, progress, BackEventCompat.EDGE_LEFT)

    /** The finger goes to [progress] of the gesture and stays there. */
    private fun drag(progress: Float): Rect {
        back { dispatchOnBackProgressed(at(progress)) }
        rule.waitForIdle()
        return checkNotNull(rule.surfaceBounds(COMPOSER))
    }

    private fun start() {
        back { dispatchOnBackStarted(at(0f)) }
        rule.waitForIdle()
    }

    /** How light what is behind the scrim is. */
    private fun light(): Float {
        val pane = rule.onNodeWithTag(CONTENT_PANE_TAG).fetchSemanticsNode().boundsInRoot
        val at = Offset(pane.left + 2f, pane.top + 2f)
        return Color(windowPixels(rule.activity).getPixel(at.x.toInt(), at.y.toInt())).blue
    }

    private fun composerFrames(change: () -> Unit): List<Rect?> = rule.eachFrame(change = change) { rule.surfaceBounds(COMPOSER) }

    private fun assertNearerThePlus(what: String, nearer: Rect, farther: Rect) {
        assertTrue("$what: narrower, $nearer than $farther", nearer.width < farther.width - 1f)
        assertTrue("$what: nearer", (plus.center - nearer.center).getDistance() < (plus.center - farther.center).getDistance())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theComposerFollowsTheFinger() {
        launchWithTheComposer()
        val dark = light()
        start()
        assertBounds("the start of the gesture moves nothing", rest, checkNotNull(rule.surfaceBounds(COMPOSER)))

        val some = drag(0.3f)
        assertNearerThePlus("at 0.3", some, rest)
        val lighter = light()
        assertTrue("the scrim lightens: $dark to $lighter", lighter > dark)
        rule.mainClock.advanceTimeBy(1_000)
        assertBounds("a finger that stays holds it", some, checkNotNull(rule.surfaceBounds(COMPOSER)), tolerance = 0f)

        val more = drag(0.8f)
        assertNearerThePlus("at 0.8", more, some)
        assertTrue("the scrim lightens more", light() > lighter)

        assertBounds("and it comes back with the finger", some, drag(0.3f))
        assertNotNull("the composer is still open", app.viewModel.composer.value)
    }

    @Test
    fun aCancelledGestureLeavesTheComposerAsItWas() {
        launchWithTheComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        val id = app.viewModel.composer.value?.id
        start()
        val left = drag(0.8f)
        assertNearerThePlus("the gesture", left, rest)

        val frames = composerFrames { back { dispatchOnBackCancelled() } }

        var last = left
        frames.forEachIndexed { i, frame ->
            val now = checkNotNull(frame) { "the composer is not there in frame $i" }
            assertTrue("it flashes in frame $i: $last to $now", now.width >= last.width - 1f && now.width <= rest.width + 1f)
            last = now
        }
        assertBounds("it comes back to its place", rest, last)
        assertEquals("it is the same composer", id, app.viewModel.composer.value?.id)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("llamar")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        rule.waitUntil(5_000) {
            rule.waitForIdle()
            app.viewModel.composer.value == null && !app.viewModel.busy.value
        }
        assertEquals("it takes taps", 1, app.file.readLines().count { it == "- [ ] llamar" })
    }

    @Test
    fun aCompletedGestureClosesItFromWhereItWas() {
        launchWithTheComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        val before = app.file.readText()
        start()
        val left = drag(0.8f)
        assertNearerThePlus("the gesture", left, rest)

        val frames = composerFrames { back { onBackPressed() } }.filterNotNull()

        var last = left
        frames.forEachIndexed { i, now ->
            assertTrue("it grows in frame $i: $last to $now", now.width <= last.width + 1f)
            last = now
        }
        assertBounds("it ends on the +", plus, last, tolerance = 2f)
        assertNull("it is gone", rule.surfaceBounds(COMPOSER))
        assertNull("it is closed", app.viewModel.composer.value)
        assertEquals("nothing was written", before, app.file.readText())
    }

    @Test
    fun backWithNoGestureClosesWithTheNormalTransition() {
        launchWithTheComposer()
        val byTheScrim = composerFrames {
            rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
                down(topCenter)
                up()
            }
        }.filterNotNull()
        openComposer()

        val byBack = composerFrames { back { onBackPressed() } }.filterNotNull()

        assertNull("it is closed", app.viewModel.composer.value)
        assertEquals("the same flight", byTheScrim.dropWhile { sameBounds(it, rest) }, byBack.dropWhile { sameBounds(it, rest) })
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withReduceMotionTheGestureMovesNothingUntilItIsCompleted() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launchWithTheComposer()
        val dark = light()
        start()
        assertBounds("the gesture moves nothing", rest, drag(0.8f), tolerance = 0f)
        assertEquals("nor lightens the scrim", dark, light(), 0f)

        back { dispatchOnBackCancelled() }
        rule.waitForIdle()
        assertBounds("taken back it is as it was", rest, checkNotNull(rule.surfaceBounds(COMPOSER)), tolerance = 0f)
        assertNotNull(app.viewModel.composer.value)

        start()
        drag(0.8f)
        val shown = composerFrames { back { onBackPressed() } }.filterNotNull()
        shown.forEach { assertBounds("it only fades", rest, it, tolerance = 0.5f) }
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        assertTrue("${shown.size} frames", shown.size in fade..fade + 4)
        assertNull("it is closed", app.viewModel.composer.value)
    }

    /** A gesture that starts while the composer still opens does not move it, so nothing jumps, but closes it all the same. */
    @Test
    fun aGestureInTheMiddleOfAFlightOnlyCompletes() {
        launch()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription(PLUS).performClick()
        repeat(10) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
        val before = checkNotNull(rule.surfaceBounds(COMPOSER))
        back {
            dispatchOnBackStarted(at(0f))
            dispatchOnBackProgressed(at(0.9f))
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        assertTrue("it goes on opening", checkNotNull(rule.surfaceBounds(COMPOSER)).width >= before.width)

        back { onBackPressed() }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertNull("it is closed", rule.surfaceBounds(COMPOSER))
        assertNull(app.viewModel.composer.value)
    }

    @Test
    fun withNoSurfaceOpenBackDoesWhatItDid() {
        launch()
        assertFalse("Pendientes does not take it", rule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
        rule.runOnUiThread { app.viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS)) }
        rule.waitForIdle()

        back { onBackPressed() }
        rule.waitForIdle()

        assertEquals("a section goes back to Pendientes", Screen.Home, app.viewModel.screen.value)
        assertFalse(rule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
        openComposer()
        back { onBackPressed() }
        rule.waitForIdle()
        assertFalse("nor once a surface has closed", rule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    /** What is open in the view model: what one "Atrás" has to close a part of. */
    private fun AppViewModel.openNow(): List<Any> =
        listOf(composer.value != null, deleteConfirm.value != null, editTarget.value != null, menuOpen.value, discardOpen.value, formatListOpen.value, filterSheet.value != null, screen.value) +
            listOf(fixChoice.value != null, headingPreview.value != null, fixAllConfirm.value != null)

    /**
     * The host takes "Atrás" before anything else, so the top of its stack has to be what [AppViewModel.onBack] closes
     * first. The plan that moves a surface to the host adds here the states it can be in.
     */
    @Test
    fun whatTheHostClosesIsWhatBackCloses() {
        launch(after = listOf("  - [ ] torcida", "## 1.dic.mar"))
        rule.waitUntil(5_000) { app.viewModel.formatProblems.value?.count == 2 }
        fun AppViewModel.fix(kind: ProblemKind) = checkNotNull(formatProblems.value).let { list -> onFixProblem(list, list.items.first { it.kind == kind }) }
        val states: List<Pair<String, AppViewModel.() -> Unit>> = listOf(
            "the composer" to { openComposer() },
            "the composer over a section" to {
                navigate(Screen.Entries(ListScreen.MIGRADAS))
                openComposer()
            },
            "the menu" to { openMenu() },
            "the menu over a section" to {
                navigate(Screen.Entries(ListScreen.MIGRADAS))
                openMenu()
            },
            "the filter" to { openFilter() },
            "the filter over a section" to {
                navigate(Screen.Entries(ListScreen.MIGRADAS))
                openFilter()
            },
            "the composer and the menu" to {
                openMenu()
                openComposer()
            },
            "the edit panel" to { openEdit(checkNotNull(current.value), checkNotNull(current.value).rows.first()) },
            "the confirmation of a delete over the edit panel" to {
                openEdit(checkNotNull(current.value), checkNotNull(current.value).rows.first())
                onDelete()
            },
            "the composer of a child" to {
                openEdit(checkNotNull(current.value), checkNotNull(current.value).rows.first())
                openChildComposer(NewEntryKind.TASK)
            },
            "the list of problems" to { openFormatList() },
            "the list of problems over a section" to {
                navigate(Screen.Entries(ListScreen.MIGRADAS))
                openFormatList()
            },
            "the confirmation of a heading over the list of problems" to {
                openFormatList()
                fix(ProblemKind.HEADING)
            },
            "the corrections of an entry over the list of problems" to {
                openFormatList()
                fix(ProblemKind.ENTRY)
            },
            "the confirmation of Corregir todo over the list of problems" to {
                openFormatList()
                onFixAll(checkNotNull(formatProblems.value))
            },
            "Ver qué pasó" to { openDiscard() },
            "Ver qué pasó over a section" to {
                navigate(Screen.Entries(ListScreen.MIGRADAS))
                openDiscard()
            },
            "the settings" to { openSettings() },
            "the settings over a section" to {
                navigate(Screen.Entries(ListScreen.MIGRADAS))
                openSettings()
            },
            "the ritual" to { openRitual() },
            "the ritual over a section" to {
                navigate(Screen.Entries(ListScreen.MIGRADAS))
                openRitual()
            },
            "Ver qué pasó in the ritual" to {
                openRitual()
                openDiscard()
            },
        )
        val discarded = DiscardInfo(AttemptedAction(ActionKind.CANCEL, "- [ ] a"), listOf("- [ ] a"), null, DiscardReason.TARGET_CHANGED)
        rule.runOnUiThread { app.viewModel.handle(UseCaseResult.Warn(discarded)) }
        for ((name, arrange) in states) {
            fun arranged() {
                rule.runOnUiThread { app.viewModel.arrange() }
                rule.waitForIdle()
            }
            arranged()
            rule.runOnUiThread { app.viewModel.onBack() }
            val expected = app.viewModel.openNow()
            rule.waitForIdle()
            arranged()

            back { onBackPressed() }
            rule.waitForIdle()

            assertEquals(name, expected, app.viewModel.openNow())
            rule.runOnUiThread {
                var left = true
                while (left) left = app.viewModel.onBack()
            }
            rule.waitForIdle()
        }

        // The time picker is the settings' own, so the view model knows only that something is over them.
        fun scrims() = rule.onAllNodesWithTag(SHEET_SCRIM_TAG).fetchSemanticsNodes().size
        rule.runOnUiThread { app.viewModel.openSettings() }
        rule.waitForIdle()
        assertEquals("the settings alone dim nothing", 0, scrims())
        rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "NIGHT").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue("the time picker is open", app.viewModel.contentOverlayOpen.value)
        assertEquals("and dims them", 1, scrims())
        for ((screen, left) in listOf("the picker" to Screen.Settings, "the settings" to Screen.Home)) {
            back { onBackPressed() }
            rule.waitForIdle()
            assertEquals("$screen: first", left, app.viewModel.screen.value)
            assertFalse(app.viewModel.contentOverlayOpen.value)
        }
        assertNull(rule.surfaceBounds("Guardar hora"))
    }
}
