package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.components.NoteRow
import dev.tonatiuham.dotmark.ui.components.TaskRow
import dev.tonatiuham.dotmark.ui.components.MalformedBadge
import dev.tonatiuham.dotmark.ui.components.StateIndicator
import dev.tonatiuham.dotmark.ui.components.TagChipRow
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.lists.ListInset
import dev.tonatiuham.dotmark.ui.lists.listInsetFor
import dev.tonatiuham.dotmark.ui.nav.NavForm
import dev.tonatiuham.dotmark.ui.motion.HapticMoment
import dev.tonatiuham.dotmark.ui.motion.Haptics
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Row components of spec 01 section 7 (ACT-01, ACT-04, NOTE-03, TAG-01, VIEW-03) under Robolectric. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RowsTest {
    @get:Rule val rule = createComposeRule()

    private val haptics = mutableListOf<HapticMoment>()

    @Composable
    private fun Themed(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalHaptics provides Haptics { haptics += it }) {
            DotmarkTheme(content = content)
        }
    }

    // ---- Task 1: indicators, chips, badge ----

    @Test
    fun pendingIndicatorIsDescribedTappableAndVibratesOnce() {
        var taps = 0
        rule.setContent {
            Themed { StateIndicator(kind = RowKind.Task(TaskState.PENDING), onTap = { taps++ }) }
        }
        val node = rule.onNodeWithContentDescription("Marcar como hecha")
        node.assertWidthIsAtLeast(48.dp)
        node.assertHeightIsAtLeast(48.dp)
        node.performClick()
        rule.waitForIdle()
        assertEquals(1, taps)
        assertEquals(listOf(HapticMoment.CHECK), haptics)
    }

    @Test
    fun doneIndicatorOffersToMarkPending() {
        rule.setContent {
            Themed { StateIndicator(kind = RowKind.Task(TaskState.DONE), onTap = {}) }
        }
        rule.onNodeWithContentDescription("Marcar como pendiente").assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun migratedCancelledAndUnknownIndicatorsOfferToMarkDone() {
        var kind by mutableStateOf<RowKind>(RowKind.Task(TaskState.MIGRATED))
        var taps = 0
        rule.setContent { Themed { StateIndicator(kind = kind, onTap = { taps++ }) } }
        listOf(TaskState.MIGRATED, TaskState.CANCELLED, TaskState.UNKNOWN).forEachIndexed { i, state ->
            rule.runOnIdle { kind = RowKind.Task(state) }
            rule.onNodeWithContentDescription("Marcar como hecha").performClick()
            rule.waitForIdle()
            assertEquals("tap on $state", i + 1, taps)
        }
    }

    @Test
    fun unknownIndicatorShowsAQuestionMark() {
        rule.setContent {
            Themed { StateIndicator(kind = RowKind.Task(TaskState.UNKNOWN), onTap = {}) }
        }
        rule.onNodeWithText("?", useUnmergedTree = true).assertWidthIsAtLeast(1.dp)
    }

    @Test
    fun noteAndMalformedKindsDrawNoIndicator() {
        var kind by mutableStateOf<RowKind>(RowKind.Note)
        rule.setContent { Themed { StateIndicator(kind = kind, onTap = {}) } }
        listOf(RowKind.Note, RowKind.Malformed).forEach { next ->
            rule.runOnIdle { kind = next }
            rule.onAllNodesWithContentDescription("Marcar como hecha").assertCountEquals(0)
            rule.onAllNodesWithContentDescription("Marcar como pendiente").assertCountEquals(0)
        }
    }

    @Test
    fun tagChipsAreUppercase() {
        rule.setContent {
            Themed { TagChipRow(tags = listOf("PSICO", "casa"), tagColor = { Color.Magenta }) }
        }
        rule.onNodeWithText("PSICO").assertWidthIsAtLeast(1.dp)
        rule.onNodeWithText("CASA").assertWidthIsAtLeast(1.dp)
    }

    @Test
    fun malformedBadgeShowsItsTextAndFixCallsBackOnce() {
        var fixes = 0
        rule.setContent { Themed { MalformedBadge(onFix = { fixes++ }) } }
        rule.onNodeWithText("Formato incorrecto").assertWidthIsAtLeast(1.dp)
        rule.onNodeWithText("Corregir").assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("Corregir").performClick()
        rule.waitForIdle()
        assertEquals(1, fixes)
    }

    // ---- Task 2: TaskRow and NoteRow ----

    private fun entry(
        kind: RowKind,
        text: String = "Comprar leche",
        tags: List<String> = emptyList(),
        depth: Int = 0,
        isContext: Boolean = false,
    ) = EntryRow(
        key = "k",
        index = 0,
        depth = depth,
        kind = kind,
        text = text,
        tags = tags,
        date = LocalDate.of(2026, 12, 5),
        isContext = isContext,
        firstLevel = depth == 0,
    )

    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first()
    }

    private fun isStruck(text: String): Boolean =
        layoutOf(text).layoutInput.style.textDecoration?.contains(TextDecoration.LineThrough) == true

    @Composable
    private fun TaskRowUnderTest(
        row: EntryRow,
        modifier: Modifier = Modifier,
        dateLabel: String = "3 dic",
        onCircleTap: () -> Unit = {},
        onBodyClick: () -> Unit = {},
        onFix: () -> Unit = {},
        inset: ListInset = ListInset.None,
    ) {
        Box(Modifier.width(360.dp)) {
            TaskRow(
                row = row,
                dateLabel = dateLabel,
                tagColor = { Color.Magenta },
                onCircleTap = onCircleTap,
                onBodyClick = onBodyClick,
                onFix = onFix,
                modifier = modifier,
                inset = inset,
            )
        }
    }

    @Test
    fun pendingRowTextOpensEditAndNotTheCircle() {
        var circle = 0
        var body = 0
        rule.setContent {
            Themed {
                TaskRowUnderTest(
                    entry(RowKind.Task(TaskState.PENDING)),
                    onCircleTap = { circle++ },
                    onBodyClick = { body++ },
                )
            }
        }
        rule.onNodeWithContentDescription("Marcar como hecha").assertWidthIsAtLeast(48.dp)
        rule.onNodeWithText("Comprar leche", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        assertEquals(1, body)
        assertEquals(0, circle)
        rule.onNodeWithContentDescription("Marcar como hecha").performClick()
        rule.waitForIdle()
        assertEquals(1, body)
        assertEquals(1, circle)
    }

    @Test
    fun everyTaskStateIsReadWithTheRowNotOnlyTheNextAction() {
        var kind by mutableStateOf<RowKind>(RowKind.Task(TaskState.PENDING))
        rule.setContent { Themed { TaskRowUnderTest(entry(kind)) } }
        val expected = mapOf(
            TaskState.PENDING to "Pendiente",
            TaskState.DONE to "Hecha",
            TaskState.MIGRATED to "Migrada",
            TaskState.CANCELLED to "Cancelada",
            TaskState.UNKNOWN to "Desconocido",
        )
        TaskState.entries.forEach { state ->
            rule.runOnIdle { kind = RowKind.Task(state) }
            val config = rule.onNodeWithText("Comprar leche").fetchSemanticsNode().config
            assertEquals(state.name, expected.getValue(state), config[SemanticsProperties.StateDescription])
        }
    }

    @Test
    fun aNoteHasNoTaskStateDescription() {
        rule.setContent { Themed { TaskRowUnderTest(entry(RowKind.Note)) } }
        val config = rule.onNodeWithText("Comprar leche").fetchSemanticsNode().config
        assertFalse(config.contains(SemanticsProperties.StateDescription))
    }

    @Test
    fun donePendingAndCancelledRowsDifferInStrikethrough() {
        var kind by mutableStateOf<RowKind>(RowKind.Task(TaskState.PENDING))
        rule.setContent { Themed { TaskRowUnderTest(entry(kind)) } }
        assertFalse(isStruck("Comprar leche"))
        rule.runOnIdle { kind = RowKind.Task(TaskState.DONE) }
        assertTrue(isStruck("Comprar leche"))
        rule.runOnIdle { kind = RowKind.Task(TaskState.CANCELLED) }
        assertTrue(isStruck("Comprar leche"))
        rule.runOnIdle { kind = RowKind.Task(TaskState.MIGRATED) }
        assertFalse(isStruck("Comprar leche"))
    }

    @Test
    fun contextRowKeepsItsOwnStateStyle() {
        rule.setContent {
            Themed { TaskRowUnderTest(entry(RowKind.Task(TaskState.DONE), isContext = true)) }
        }
        assertTrue(isStruck("Comprar leche"))
        rule.onNodeWithContentDescription("Marcar como pendiente").assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun malformedRowShowsTheBadgeInsteadOfTheIndicator() {
        var fixes = 0
        rule.setContent {
            Themed { TaskRowUnderTest(entry(RowKind.Malformed, text = "[?? roto"), onFix = { fixes++ }) }
        }
        rule.onNodeWithText("Formato incorrecto").assertWidthIsAtLeast(1.dp)
        rule.onAllNodesWithContentDescription("Marcar como hecha").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Marcar como pendiente").assertCountEquals(0)
        rule.onNodeWithText("Corregir").performClick()
        rule.waitForIdle()
        assertEquals(1, fixes)
    }

    @Test
    fun noteRowHasNoIndicatorAndItsTextOpensEdit() {
        var body = 0
        rule.setContent {
            Themed {
                Box(Modifier.width(360.dp)) {
                    NoteRow(
                        row = entry(RowKind.Note, text = "Una idea", tags = listOf("casa")),
                        dateLabel = "3 dic",
                        tagColor = { Color.Magenta },
                        onBodyClick = { body++ },
                    )
                }
            }
        }
        rule.onAllNodesWithContentDescription("Marcar como hecha").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Marcar como pendiente").assertCountEquals(0)
        rule.onNodeWithText("CASA", useUnmergedTree = true).assertWidthIsAtLeast(1.dp)
        rule.onNodeWithText("Una idea", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        assertEquals(1, body)
    }

    @Test
    fun emptyTextTaskRowKeeps48dpAndShowsNoPlaceholder() {
        rule.setContent {
            Themed {
                TaskRowUnderTest(
                    entry(RowKind.Task(TaskState.PENDING), text = ""),
                    modifier = Modifier.testTag("row"),
                    dateLabel = "",
                )
            }
        }
        rule.onNodeWithTag("row").assertHeightIsAtLeast(48.dp)
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun chipsSitBelowTheTextAndTheDateBelowTheChips() {
        rule.setContent {
            Themed {
                TaskRowUnderTest(
                    entry(RowKind.Task(TaskState.PENDING), tags = listOf("PSICO", "casa")),
                    dateLabel = "3 dic",
                )
            }
        }
        val text = rule.onNodeWithText("Comprar leche", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val psico = rule.onNodeWithText("PSICO", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val casa = rule.onNodeWithText("CASA", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val date = rule.onNodeWithText("3 dic", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(text.bottom <= psico.top)
        assertEquals(psico.top, casa.top)
        assertTrue(psico.bottom <= date.top)
    }

    @Test
    fun childrenIndent24dpPerLevelCappedAtThreeLevels() {
        var depth by mutableStateOf(0)
        rule.setContent {
            Themed { TaskRowUnderTest(entry(RowKind.Task(TaskState.PENDING), depth = depth)) }
        }
        listOf(0 to 0, 1 to 24, 2 to 48, 3 to 72, 5 to 72).forEach { (level, expectedDp) ->
            rule.runOnIdle { depth = level }
            rule.onNodeWithContentDescription("Marcar como hecha")
                .assertLeftPositionInRootIsEqualTo(expectedDp.dp)
        }
    }

    @Test
    fun longTextWrapsAndIsNeverTruncated() {
        val long = "palabra ".repeat(37).trim() + "!!!!!"
        assertEquals(300, long.length)
        rule.setContent { Themed { TaskRowUnderTest(entry(RowKind.Task(TaskState.PENDING), text = long)) } }
        val layout = layoutOf(long)
        // Robolectric measures glyphs with no width, so the line count cannot prove the wrap; the layout input does:
        // soft wrap on, no line limit, no ellipsis, and every character visible.
        assertTrue(layout.layoutInput.softWrap)
        assertFalse(layout.didOverflowHeight)
        assertFalse(layout.didOverflowWidth)
        assertEquals(Int.MAX_VALUE, layout.layoutInput.maxLines)
        assertNotEquals(TextOverflow.Ellipsis, layout.layoutInput.overflow)
        assertEquals(long.length, layout.getLineEnd(layout.lineCount - 1, visibleEnd = true))
    }

    // ---- 05.1-11: the controls inset of the one-pane list (spec 17 §3.6, ADR-230 R-5, ADR-232 (b), ADR-233) ----

    /** A text long enough to wrap, so its node is as wide as the room the row gives it. */
    private val longText = "palabra ".repeat(200).trim()

    private fun textBounds(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun circleBounds() = rule.onNodeWithContentDescription("Marcar como hecha").getUnclippedBoundsInRoot()

    /** The right edge of the window: the 360 dp test box is narrowed to it, so the row's full width ends there. */
    private fun windowRight() = rule.onRoot().getUnclippedBoundsInRoot().right

    /** Asserts [actual] is [expected] within one pixel. */
    private fun assertDp(message: String, expected: androidx.compose.ui.unit.Dp, actual: androidx.compose.ui.unit.Dp) {
        val px = with(rule.density) { (expected - actual).toPx() }
        assertTrue("$message: expected $expected, was $actual", kotlin.math.abs(px) <= 1f)
    }

    @Test
    fun theInsetIsOnTheThumbSideOnOnePaneAndAbsentOnTwoPanes() {
        // Trial "controls column" (ADR-249, A prueba): the list ends before the controls, so no inset on one pane either.
        assertEquals(ListInset.None, listInsetFor(NavForm.ONE_PANE, ThumbSide.End))
        assertEquals(ListInset.None, listInsetFor(NavForm.ONE_PANE, ThumbSide.Start))
        assertEquals(ListInset.None, listInsetFor(NavForm.SIDEBAR, ThumbSide.End))
        assertEquals(ListInset.None, listInsetFor(NavForm.SIDEBAR, ThumbSide.Start))
        assertEquals(ListInset(0.dp, 0.dp), ListInset.None)
    }

    @Test
    fun anEndInsetMovesOnlyTheTextEndAndTheRowStillSpansTheWidth() {
        rule.setContent {
            Themed {
                TaskRowUnderTest(
                    entry(RowKind.Task(TaskState.PENDING), text = longText),
                    modifier = Modifier.testTag("row"),
                    inset = ListInset(0.dp, 76.dp),
                )
            }
        }
        val row = rule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        assertDp("the row (its background) starts at the left edge", 0.dp, row.left)
        assertDp("the row (its background) spans the full width", windowRight(), row.right)
        assertDp("the text ends 76 + 12 dp before the row's end", row.right - 88.dp, textBounds(longText).right)
        assertDp("right-handed the circle stays at the row start", 0.dp, circleBounds().left)
    }

    @Test
    fun aStartInsetMovesTheCircleAndTheTextTogetherAndTheRowStillSpansTheWidth() {
        var inset by mutableStateOf(ListInset.None)
        var depth by mutableStateOf(0)
        rule.setContent {
            Themed {
                TaskRowUnderTest(
                    entry(RowKind.Task(TaskState.PENDING), text = longText, depth = depth),
                    modifier = Modifier.testTag("row"),
                    inset = inset,
                )
            }
        }
        val circleBefore = circleBounds()
        val textBefore = textBounds(longText)
        rule.runOnIdle { inset = ListInset(76.dp, 0.dp) }
        val row = rule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        assertDp("the row (its background) starts at the left edge", 0.dp, row.left)
        assertDp("the row (its background) spans the full width", windowRight(), row.right)
        // Left-handed the whole row content moves (ADR-233): the circle is no longer under the controls on the left.
        assertDp("the circle moves right by 76 dp", circleBefore.left + 76.dp, circleBounds().left)
        assertDp("the circle keeps its width", circleBefore.right - circleBefore.left, circleBounds().right - circleBounds().left)
        assertDp("the text starts 76 dp further right", textBefore.left + 76.dp, textBounds(longText).left)
        assertDp("the text ends 12 dp before the row's end", row.right - 12.dp, textBounds(longText).right)
        rule.runOnIdle { depth = 2 }
        assertDp("the inset adds to the indentation", 48.dp + 76.dp, circleBounds().left)
    }

    @Test
    fun aNoteRowTakesTheInsetOnEitherSide() {
        var inset by mutableStateOf(ListInset(76.dp, 0.dp))
        rule.setContent {
            Themed {
                Box(Modifier.width(360.dp)) {
                    NoteRow(
                        row = entry(RowKind.Note, text = longText),
                        dateLabel = "",
                        tagColor = { Color.Magenta },
                        onBodyClick = {},
                        modifier = Modifier.testTag("row"),
                        inset = inset,
                    )
                }
            }
        }
        val end = windowRight()
        assertDp("left-handed the text starts at 76 + 12 dp", 88.dp, textBounds(longText).left)
        assertDp("left-handed the text ends at 12 dp from the end", end - 12.dp, textBounds(longText).right)
        assertDp("the row spans the full width", end, rule.onNodeWithTag("row").getUnclippedBoundsInRoot().right)
        rule.runOnIdle { inset = ListInset(0.dp, 76.dp) }
        assertDp("right-handed the text starts at 12 dp", 12.dp, textBounds(longText).left)
        assertDp("right-handed the text ends 76 + 12 dp before the end", end - 88.dp, textBounds(longText).right)
        assertDp("the row spans the full width", end, rule.onNodeWithTag("row").getUnclippedBoundsInRoot().right)
    }

    @Test
    fun withTheDefaultInsetTheTextKeepsItsOwn12dp() {
        rule.setContent {
            Themed { TaskRowUnderTest(entry(RowKind.Task(TaskState.PENDING), text = longText)) }
        }
        assertDp("the circle at the row start", 0.dp, circleBounds().left)
        assertDp("the text starts after the 48 dp circle", 48.dp, textBounds(longText).left)
        assertDp("the text ends 12 dp before the row's end", windowRight() - 12.dp, textBounds(longText).right)
    }
}
