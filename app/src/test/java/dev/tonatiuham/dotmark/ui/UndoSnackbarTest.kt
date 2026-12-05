package dev.tonatiuham.dotmark.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.ui.components.Banner
import dev.tonatiuham.dotmark.ui.components.GlassNotice
import dev.tonatiuham.dotmark.ui.components.UndoSnackbar
import dev.tonatiuham.dotmark.ui.components.noticeTimeoutMillis
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The notice timing (ACT-05, spec 06 section 3.5, ADR-140) and the action of the notice. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UndoSnackbarTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun noticeTimeoutIsFiveSecondsOrTheAccessibilityRecommendationWhenLonger() {
        assertEquals(5000L, noticeTimeoutMillis { it })
        assertEquals(12000L, noticeTimeoutMillis { 12000 })
        assertEquals("a shorter recommendation never shortens the notice", 5000L, noticeTimeoutMillis { 3000 })
        assertEquals("the recommendation is asked for the 5 s base", 5000L, noticeTimeoutMillis { base -> base })
    }

    @Test
    fun theNoticeTimesOutOnceAfterItsTimeoutAndNotBefore() {
        var timeouts = 0
        rule.setContent {
            DotmarkTheme {
                UndoSnackbar(kindText = "Tarea completada", onUndo = {}, onTimeout = { timeouts++ }, noticeKey = 1L)
            }
        }
        rule.onNodeWithText("Tarea completada").assertExists()
        rule.mainClock.advanceTimeBy(4_900)
        assertEquals(0, timeouts)
        rule.mainClock.advanceTimeBy(300)
        assertEquals(1, timeouts)
        rule.mainClock.advanceTimeBy(20_000)
        assertEquals("the timeout fires once", 1, timeouts)
    }

    @Test
    fun aLongerTimeoutKeepsTheNoticeLonger() {
        var timeouts = 0
        rule.setContent {
            DotmarkTheme {
                GlassNotice(
                    text = "Mensaje",
                    actionLabel = null,
                    onAction = {},
                    onTimeout = { timeouts++ },
                    timeoutMillis = 12_000,
                    noticeKey = 1L,
                )
            }
        }
        rule.mainClock.advanceTimeBy(11_900)
        assertEquals(0, timeouts)
        rule.mainClock.advanceTimeBy(200)
        assertEquals(1, timeouts)
    }

    @Test
    fun aNewNoticeWithTheSameTextRestartsTheCountdown() {
        var timeouts = 0
        var id by mutableIntStateOf(1)
        rule.setContent {
            DotmarkTheme {
                UndoSnackbar(kindText = "Tarea completada", onUndo = {}, onTimeout = { timeouts++ }, noticeKey = id)
            }
        }
        rule.mainClock.advanceTimeBy(4_000)
        rule.runOnUiThread { id = 2 }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(4_000)
        assertEquals("the first countdown was replaced", 0, timeouts)
        rule.mainClock.advanceTimeBy(1_500)
        assertEquals(1, timeouts)
    }

    @Test
    fun theNoticeTextsAreLiveRegionsSoTalkBackReadsThemWhenTheyAppear() {
        rule.setContent {
            DotmarkTheme {
                Column {
                    UndoSnackbar(kindText = "Tarea completada", onUndo = {}, onTimeout = {}, noticeKey = 1L)
                    GlassNotice(
                        text = "No se pudo guardar el cambio. El archivo no se modificó.",
                        actionLabel = null, onAction = {}, onTimeout = {}, timeoutMillis = 5_000, noticeKey = 2L,
                    )
                    Banner(text = "No se aplicó el cambio")
                }
            }
        }
        listOf("Tarea completada", "No se pudo guardar el cambio. El archivo no se modificó.", "No se aplicó el cambio").forEach {
            assertEquals(it, LiveRegionMode.Polite, rule.onNodeWithText(it).fetchSemanticsNode().config[SemanticsProperties.LiveRegion])
        }
    }

    @Test
    fun deshacerCallsOnUndoAndNeverTheTimeout() {
        var undone = 0
        var timeouts = 0
        rule.setContent {
            DotmarkTheme {
                UndoSnackbar(kindText = "Tarea migrada", onUndo = { undone++ }, onTimeout = { timeouts++ }, noticeKey = 1L)
            }
        }
        rule.onNodeWithText("Deshacer").performClick()
        assertEquals(1, undone)
        assertEquals(0, timeouts)
    }
}
