package dev.tonatiuham.dotmark.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.SemanticsMatcher
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.ui.components.TaskRow
import java.time.LocalDate
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.components.SwipeAction
import dev.tonatiuham.dotmark.ui.components.SwipeDirections
import dev.tonatiuham.dotmark.ui.components.SwipeRow
import dev.tonatiuham.dotmark.ui.components.SwipeValue
import dev.tonatiuham.dotmark.ui.components.swipeDirectionsFor
import dev.tonatiuham.dotmark.ui.components.swipeCustomActions
import dev.tonatiuham.dotmark.ui.components.swipeSettleTarget
import dev.tonatiuham.dotmark.ui.motion.HapticMoment
import dev.tonatiuham.dotmark.ui.motion.Haptics
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** D-06 swipe rules (ADR-137, ACT-02, ACT-03, NOTE-03): anchors per state, 40 % threshold, haptics, accessibility. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SwipeRowTest {
    @get:Rule val rule = createComposeRule()

    private val actions = mutableListOf<SwipeAction>()
    private val haptics = mutableListOf<HapticMoment>()

    private fun task(state: TaskState) = RowKind.Task(state)

    @Composable
    private fun Themed(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalHaptics provides Haptics { haptics += it }) {
            DotmarkTheme(content = content)
        }
    }

    @Composable
    private fun TestRow(kind: RowKind, tag: String = "swipe") {
        Box(Modifier.width(400.dp)) {
            SwipeRow(kind = kind, onSwipe = { actions += it }, modifier = Modifier.testTag(tag)) {
                Box(Modifier.fillMaxWidth().height(56.dp).testTag("$tag.content").swipeCustomActions())
            }
        }
    }

    private fun setRow(kind: RowKind) {
        rule.setContent { Themed { TestRow(kind) } }
    }

    private fun widthOf(tag: String): Float =
        rule.onNodeWithTag(tag).fetchSemanticsNode().size.width.toFloat()

    /** Swipes the row [tag] by [fraction] of its width; negative is a left swipe. Releases at the end. */
    private fun swipeBy(fraction: Float, tag: String = "swipe") {
        val w = widthOf(tag)
        rule.onNodeWithTag(tag).performTouchInput {
            val y = centerY
            if (fraction >= 0f) {
                swipe(start = Offset(1f, y), end = Offset(1f + w * fraction, y), durationMillis = 300)
            } else {
                swipe(start = Offset(w - 1f, y), end = Offset(w - 1f + w * fraction, y), durationMillis = 300)
            }
        }
        rule.waitForIdle()
    }

    private fun assertRowAtRest(tag: String = "swipe") {
        rule.onNodeWithTag("$tag.content").assertLeftPositionInRootIsEqualTo(0.dp)
    }

    private fun count(moment: HapticMoment) = haptics.count { it == moment }

    @Test
    fun directionsFollowD06ForEveryKind() {
        val migrate = SwipeDirections(right = SwipeAction.MIGRATE, left = SwipeAction.CANCEL)
        assertEquals(migrate, swipeDirectionsFor(task(TaskState.PENDING)))
        assertEquals(migrate, swipeDirectionsFor(task(TaskState.UNKNOWN)))
        assertEquals(
            SwipeDirections(right = SwipeAction.UNMIGRATE, left = null),
            swipeDirectionsFor(task(TaskState.MIGRATED)),
        )
        assertEquals(
            SwipeDirections(right = null, left = SwipeAction.UNCANCEL),
            swipeDirectionsFor(task(TaskState.CANCELLED)),
        )
        val none = SwipeDirections(right = null, left = null)
        assertEquals(none, swipeDirectionsFor(task(TaskState.DONE)))
        assertEquals(none, swipeDirectionsFor(RowKind.Note))
        assertEquals(none, swipeDirectionsFor(RowKind.Malformed))
    }

    @Test
    fun thresholdIsFortyPercentOfTheRowWidth() {
        val w = 400f
        assertEquals(SwipeValue.Settled, swipeSettleTarget(0f, right = w, left = -w))
        assertEquals(SwipeValue.Settled, swipeSettleTarget(159.9f, right = w, left = -w))
        assertEquals(SwipeValue.Right, swipeSettleTarget(160f, right = w, left = -w))
        assertEquals(SwipeValue.Right, swipeSettleTarget(399f, right = w, left = -w))
        assertEquals(SwipeValue.Settled, swipeSettleTarget(-159.9f, right = w, left = -w))
        assertEquals(SwipeValue.Left, swipeSettleTarget(-160f, right = w, left = -w))
    }

    @Test
    fun aDirectionWithoutAnchorNeverSettlesThere() {
        assertEquals(SwipeValue.Settled, swipeSettleTarget(300f, right = null, left = -400f))
        assertEquals(SwipeValue.Settled, swipeSettleTarget(-300f, right = 400f, left = null))
    }

    @Test
    fun rightSwipePastTheThresholdMigratesOnceWithHaptics() {
        setRow(task(TaskState.PENDING))
        swipeBy(0.5f)
        assertEquals(listOf(SwipeAction.MIGRATE), actions)
        assertEquals(1, count(HapticMoment.SWIPE_THRESHOLD))
        assertEquals(1, count(HapticMoment.MIGRATE))
        assertRowAtRest()
    }

    @Test
    fun rightSwipeBelowTheThresholdSpringsBackAndCallsNothing() {
        setRow(task(TaskState.PENDING))
        swipeBy(0.3f)
        assertTrue(actions.isEmpty())
        assertTrue(haptics.isEmpty())
        assertRowAtRest()
    }

    @Test
    fun leftSwipeCancelsOnlyPastTheThreshold() {
        setRow(task(TaskState.PENDING))
        swipeBy(-0.3f)
        assertTrue(actions.isEmpty())
        assertTrue(haptics.isEmpty())
        assertRowAtRest()
        swipeBy(-0.5f)
        assertEquals(listOf(SwipeAction.CANCEL), actions)
        assertEquals(listOf(HapticMoment.SWIPE_THRESHOLD), haptics)
        assertRowAtRest()
    }

    @Test
    fun unknownRowSwipesLikeAPendingOne() {
        setRow(task(TaskState.UNKNOWN))
        swipeBy(0.5f)
        swipeBy(-0.5f)
        assertEquals(listOf(SwipeAction.MIGRATE, SwipeAction.CANCEL), actions)
    }

    @Test
    fun pendingRowFollowsTheFingerAndReturnsWhenReleasedEarly() {
        setRow(task(TaskState.PENDING))
        rule.onNodeWithTag("swipe").performTouchInput { down(Offset(1f, centerY)) }
        rule.onNodeWithTag("swipe").performTouchInput { moveBy(Offset(100f, 0f)) }
        rule.waitForIdle()
        val moved = rule.onNodeWithTag("swipe.content").fetchSemanticsNode().positionInRoot.x
        assertTrue("row followed the finger, was $moved", moved > 0f && moved <= 100f)
        rule.onNodeWithTag("swipe").performTouchInput { up() }
        rule.waitForIdle()
        assertRowAtRest()
        assertTrue(actions.isEmpty())
    }

    @Test
    fun doneRowHasNoAnchorsSoNothingMovesVibratesOrCallsBack() {
        setRow(task(TaskState.DONE))
        rule.onNodeWithTag("swipe").performTouchInput { down(Offset(1f, centerY)) }
        rule.onNodeWithTag("swipe").performTouchInput { moveBy(Offset(150f, 0f)) }
        rule.waitForIdle()
        assertRowAtRest()
        rule.onNodeWithTag("swipe").performTouchInput { up() }
        swipeBy(0.5f)
        swipeBy(-0.5f)
        assertTrue(actions.isEmpty())
        assertTrue(haptics.isEmpty())
        assertRowAtRest()
    }

    @Test
    fun migratedRowOnlyUnmigratesToTheRight() {
        setRow(task(TaskState.MIGRATED))
        swipeBy(-0.5f)
        assertTrue(actions.isEmpty())
        assertTrue(haptics.isEmpty())
        assertRowAtRest()
        swipeBy(0.5f)
        assertEquals(listOf(SwipeAction.UNMIGRATE), actions)
        assertEquals(listOf(HapticMoment.SWIPE_THRESHOLD), haptics)
    }

    @Test
    fun cancelledRowOnlyUncancelsToTheLeft() {
        setRow(task(TaskState.CANCELLED))
        swipeBy(0.5f)
        assertTrue(actions.isEmpty())
        assertTrue(haptics.isEmpty())
        assertRowAtRest()
        swipeBy(-0.5f)
        assertEquals(listOf(SwipeAction.UNCANCEL), actions)
    }

    @Test
    fun noteAndMalformedRowsBetweenSwipeableRowsAreNotDraggable() {
        rule.setContent {
            Themed {
                Column {
                    TestRow(task(TaskState.PENDING), tag = "above")
                    TestRow(RowKind.Note, tag = "note")
                    TestRow(RowKind.Malformed, tag = "bad")
                    TestRow(task(TaskState.PENDING), tag = "below")
                }
            }
        }
        listOf("note", "bad").forEach { tag ->
            swipeBy(0.5f, tag)
            swipeBy(-0.5f, tag)
            assertRowAtRest(tag)
        }
        assertTrue(actions.isEmpty())
        assertTrue(haptics.isEmpty())
        assertRowAtRest("above")
        assertRowAtRest("below")
    }

    @Test
    fun thresholdHapticFiresOncePerCrossing() {
        setRow(task(TaskState.PENDING))
        val w = widthOf("swipe")
        rule.onNodeWithTag("swipe").performTouchInput { down(Offset(1f, centerY)) }
        rule.onNodeWithTag("swipe").performTouchInput { moveBy(Offset(0.5f * w, 0f)) }
        rule.waitForIdle()
        assertEquals(1, count(HapticMoment.SWIPE_THRESHOLD))
        rule.onNodeWithTag("swipe").performTouchInput { moveBy(Offset(-0.35f * w, 0f)) }
        rule.waitForIdle()
        assertEquals(1, count(HapticMoment.SWIPE_THRESHOLD))
        rule.onNodeWithTag("swipe").performTouchInput { moveBy(Offset(0.35f * w, 0f)) }
        rule.waitForIdle()
        assertEquals(2, count(HapticMoment.SWIPE_THRESHOLD))
        rule.onNodeWithTag("swipe").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(listOf(SwipeAction.MIGRATE), actions)
        assertEquals(1, count(HapticMoment.MIGRATE))
    }

    @Test
    fun pendingRowExposesMigrarAndCancelarAsCustomActions() {
        setRow(task(TaskState.PENDING))
        val custom = customActionsOf("swipe")
        assertNotNull(custom)
        assertEquals(listOf("Migrar", "Cancelar"), custom!!.map { it.label })
        rule.runOnUiThread { custom.forEach { it.action() } }
        rule.waitForIdle()
        assertEquals(listOf(SwipeAction.MIGRATE, SwipeAction.CANCEL), actions)
    }

    @Test
    fun theCustomActionsOfARealRowSitOnItsClickableBodyAndNotOnTheWrapper() {
        rule.setContent {
            Themed {
                Box(Modifier.width(360.dp)) {
                    SwipeRow(kind = task(TaskState.PENDING), onSwipe = {}, modifier = Modifier.testTag("wrapper")) {
                        TaskRow(
                            row = EntryRow(
                                key = "k", index = 0, depth = 0, kind = task(TaskState.PENDING), text = "Comprar leche",
                                tags = emptyList(), date = LocalDate.of(2026, 12, 5), isContext = false, firstLevel = true,
                            ),
                            dateLabel = "",
                            tagColor = { Color.Magenta },
                            onCircleTap = {},
                            onBodyClick = {},
                            onFix = {},
                        )
                    }
                }
            }
        }
        val withActions = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).fetchSemanticsNodes()

        assertEquals("only the body carries them", 1, withActions.size)
        // TalkBack focuses a node it can act on: the carrier is the clickable body, which also reads the row text.
        assertTrue(withActions.single().config.contains(SemanticsActions.OnClick))
        assertNull(rule.onNodeWithTag("wrapper").fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions))
    }

    @Test
    fun doneNoteAndMalformedRowsExposeNoCustomActions() {
        rule.setContent {
            Themed {
                Column {
                    TestRow(task(TaskState.DONE), tag = "done")
                    TestRow(RowKind.Note, tag = "note")
                    TestRow(RowKind.Malformed, tag = "bad")
                }
            }
        }
        listOf("done", "note", "bad").forEach { tag ->
            assertNull(tag, customActionsOf(tag))
        }
    }

    private fun customActionsOf(tag: String) =
        rule.onNodeWithTag("$tag.content").fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions)

    @Test
    fun migratedRowExposesDesmigrarAndNothingElse() {
        setRow(task(TaskState.MIGRATED))
        val custom = customActionsOf("swipe")
        assertNotNull(custom)
        assertEquals(listOf("Desmigrar"), custom!!.map { it.label })
        rule.runOnUiThread { custom.forEach { it.action() } }
        rule.waitForIdle()
        // The same action as the right swipe on a [>] row, and no haptic (ADR-164).
        assertEquals(listOf(SwipeAction.UNMIGRATE), actions)
        assertTrue(haptics.isEmpty())
        assertRowAtRest()
    }

    @Test
    fun cancelledRowExposesDescancelarAndNothingElse() {
        setRow(task(TaskState.CANCELLED))
        val custom = customActionsOf("swipe")
        assertNotNull(custom)
        assertEquals(listOf("Descancelar"), custom!!.map { it.label })
        rule.runOnUiThread { custom.forEach { it.action() } }
        rule.waitForIdle()
        // The same action as the left swipe on a [-] or [/] row, and no haptic (ADR-164).
        assertEquals(listOf(SwipeAction.UNCANCEL), actions)
        assertTrue(haptics.isEmpty())
        assertRowAtRest()
    }

    /** A row inside a configuration that the test can change, as a fold or unfold does (ADR-163). */
    private fun setRowInConfiguration(kind: RowKind, widthDp: () -> Int) {
        rule.setContent {
            val base = LocalConfiguration.current
            val width = widthDp()
            val config = remember(base, width) { Configuration(base).apply { if (width > 0) screenWidthDp = width } }
            CompositionLocalProvider(LocalConfiguration provides config) { Themed { TestRow(kind) } }
        }
    }

    @Test
    fun aConfigurationChangeMidSwipeCancelsTheGestureAndCallsNothing() {
        var widthDp by mutableIntStateOf(0)
        setRowInConfiguration(task(TaskState.PENDING)) { widthDp }
        val w = widthOf("swipe")
        rule.onNodeWithTag("swipe").performTouchInput { down(Offset(1f, centerY)) }
        rule.onNodeWithTag("swipe").performTouchInput { moveBy(Offset(0.5f * w, 0f)) }
        rule.waitForIdle()
        val moved = rule.onNodeWithTag("swipe.content").fetchSemanticsNode().positionInRoot.x
        assertTrue("the row followed the finger past the threshold, was $moved", moved >= 0.4f * w)

        rule.runOnUiThread { widthDp = 700 }
        rule.waitForIdle()
        assertRowAtRest()

        rule.onNodeWithTag("swipe").performTouchInput { up() }
        rule.waitForIdle()
        assertTrue("a cancelled swipe calls nothing", actions.isEmpty())
        assertEquals("and gives no migrate haptic", 0, count(HapticMoment.MIGRATE))
        assertRowAtRest()
    }

    @Test
    fun aConfigurationChangeMidLeftSwipeCancelsTheGestureToo() {
        var widthDp by mutableIntStateOf(0)
        setRowInConfiguration(task(TaskState.PENDING)) { widthDp }
        val w = widthOf("swipe")
        rule.onNodeWithTag("swipe").performTouchInput { down(Offset(w - 1f, centerY)) }
        rule.onNodeWithTag("swipe").performTouchInput { moveBy(Offset(-0.5f * w, 0f)) }
        rule.waitForIdle()

        rule.runOnUiThread { widthDp = 700 }
        rule.waitForIdle()
        rule.onNodeWithTag("swipe").performTouchInput { up() }
        rule.waitForIdle()

        assertTrue(actions.isEmpty())
        assertRowAtRest()
    }

    @Test
    fun afterACancelledGestureTheRowSwipesNormallyAgain() {
        var widthDp by mutableIntStateOf(0)
        setRowInConfiguration(task(TaskState.PENDING)) { widthDp }
        val w = widthOf("swipe")
        rule.onNodeWithTag("swipe").performTouchInput { down(Offset(1f, centerY)) }
        rule.onNodeWithTag("swipe").performTouchInput { moveBy(Offset(0.5f * w, 0f)) }
        rule.runOnUiThread { widthDp = 700 }
        rule.waitForIdle()
        rule.onNodeWithTag("swipe").performTouchInput { up() }
        rule.waitForIdle()
        assertTrue(actions.isEmpty())

        swipeBy(0.5f)

        assertEquals(listOf(SwipeAction.MIGRATE), actions)
        assertRowAtRest()
    }

    @Test
    fun theCustomActionsOfEveryRowMirrorItsSwipeDirections() {
        val labels = mapOf(
            SwipeAction.MIGRATE to "Migrar",
            SwipeAction.CANCEL to "Cancelar",
            SwipeAction.UNMIGRATE to "Desmigrar",
            SwipeAction.UNCANCEL to "Descancelar",
        )
        rule.setContent {
            Themed {
                Column {
                    TaskState.entries.forEach { state -> TestRow(task(state), tag = "state-$state") }
                }
            }
        }
        TaskState.entries.forEach { state ->
            val directions = swipeDirectionsFor(task(state))
            val expected = listOfNotNull(directions.right, directions.left).map { labels.getValue(it) }
            val actual = customActionsOf("state-$state")?.map { it.label } ?: emptyList()
            assertEquals("custom actions of $state", expected, actual)
        }
    }
}
