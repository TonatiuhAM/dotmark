package dev.tonatiuham.dotmark.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.ui.components.DiscardPanel
import dev.tonatiuham.dotmark.ui.components.attemptedLabel
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * "Ver qué pasó" for a "Corregir todo" discarded because what surrounds its lines changed (review WR-04, ADR-219): the
 * lines it lists under "Como estaba" and "Como está ahora" are the same, so the panel says why nothing was written. The
 * other discards keep their panel as it was.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiscardPanelTest {
    @get:Rule val rule = createComposeRule()

    private val contextNote = "Las líneas siguen igual, pero lo que las rodea cambió, así que la corrección ya no sería la misma."

    private fun show(info: DiscardInfo) {
        rule.setContent { DotmarkTheme { Box { DiscardPanel(info = info, onClose = {}) } } }
        rule.waitForIdle()
    }

    private fun count(text: String) = rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().size

    @Test
    fun aCorregirTodoDiscardedBecauseItsSurroundingsChangedSaysSoUnderItsUnchangedLines() {
        val lines = listOf(" - [ ] huerfana", "## 1.Dic.Mar")
        show(DiscardInfo(AttemptedAction(ActionKind.FIX_ALL, null), lines, lines, DiscardReason.CONTEXT_CHANGED))

        assertEquals("the lines are listed as they were and as they are", 2, count(" - [ ] huerfana"))
        assertEquals("the reason is said once", 1, count(contextNote))
    }

    @Test
    fun aDiscardOfAChangedLineHasNoSurroundingsNote() {
        show(
            DiscardInfo(
                AttemptedAction(ActionKind.FIX_ALL, null),
                listOf(" - [ ] huerfana"),
                listOf(" - [ ] huerfana cambiada"),
                DiscardReason.TARGET_CHANGED,
            ),
        )

        assertEquals(0, count(contextNote))
    }

    @Test
    fun aDiscardedConversionIsNamedAsItsButton() {
        val line = "- [ ] idea"
        show(DiscardInfo(AttemptedAction(ActionKind.CONVERT_TASK, line), listOf(line), null, DiscardReason.TARGET_CHANGED))

        assertEquals(1, count("Convertir en nota"))
        assertEquals("Convertir en tarea", ActionKind.CONVERT_NOTE.attemptedLabel())
    }
}
