package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.components.MalformedBadge
import dev.tonatiuham.dotmark.ui.components.StateIndicator
import dev.tonatiuham.dotmark.ui.components.TagChipRow
import dev.tonatiuham.dotmark.ui.motion.HapticMoment
import dev.tonatiuham.dotmark.ui.motion.Haptics
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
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
}
