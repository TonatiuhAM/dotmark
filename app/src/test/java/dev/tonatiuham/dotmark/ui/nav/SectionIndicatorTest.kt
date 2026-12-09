package dev.tonatiuham.dotmark.ui.nav

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** One frame of the test clock, in milliseconds. */
private const val FRAME_MS = 16L

/**
 * The pill's state holder (spec 17 §3.5, §4.3; UI-SPEC P-13, P-14; ADR-232; NAV-04, NAV-06, NAV-10): one position in
 * slot units derived from the shown screen, that slides between slots and continues mid-travel, fades out with no
 * section and back in already on its slot, starts on the active slot with no animation, and stretches only while it
 * travels and never with reduce motion. The main clock is paused to read the frames of a change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SectionIndicatorTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val pendientes = Screen.Entries(ListScreen.PENDIENTES)
    private val terminadas = Screen.Entries(ListScreen.TERMINADAS)
    private val migradas = Screen.Entries(ListScreen.MIGRADAS)
    private val canceladas = Screen.Entries(ListScreen.CANCELADAS)
    private val notas = Screen.Entries(ListScreen.NOTAS)
    private val day = Screen.Day(LocalDate.of(2026, 12, 1))

    private var screen: Screen by mutableStateOf(pendientes)
    private lateinit var state: SectionIndicatorState

    private fun launch(start: Screen, form: NavForm = NavForm.SIDEBAR, reduceMotion: Boolean = false) {
        screen = start
        rule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
                state = rememberSectionIndicatorState(screen, form)
            }
        }
        rule.waitForIdle()
    }

    /** Pauses the main clock and shows [to]; the caller advances the clock. */
    private fun showPaused(to: Screen) {
        rule.mainClock.autoAdvance = false
        show(to)
    }

    /** Shows [to]; a state written outside composition reaches it once the global snapshot is applied. */
    private fun show(to: Screen) {
        rule.runOnUiThread {
            screen = to
            Snapshot.sendApplyNotifications()
        }
    }

    private fun runToIdle() {
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test
    fun createdOnNotasInTheSidebarThePillIsAlreadyOnItsRowWithNoAnimation() {
        launch(notas)
        assertEquals(4f, state.position.value)
        assertEquals(1f, state.alpha.value)
        assertFalse(state.position.isRunning)
        assertFalse(state.alpha.isRunning)
        assertEquals(4, state.targetSlot)
    }

    @Test
    fun createdOnADayThereIsNoPill() {
        launch(day)
        assertEquals(0f, state.alpha.value)
        assertEquals(null, state.targetSlot)
    }

    @Test
    fun onOnePaneMigradasPutsThePillOnTheMasSegment() {
        launch(migradas, form = NavForm.ONE_PANE)
        assertEquals(3f, state.position.value)
        assertEquals(3, state.lastSlot)
    }

    @Test
    fun aSectionChangeSlidesThePillAndItNeverDisappears() {
        launch(pendientes)
        showPaused(canceladas)
        rule.mainClock.advanceTimeBy(100)
        val mid = state.position.value
        assertTrue("position $mid should be strictly between 0 and 3", mid > 0f && mid < 3f)
        assertEquals(1f, state.alpha.value)
        runToIdle()
        assertEquals(3f, state.position.value)
        assertEquals(1f, state.alpha.value)
        assertEquals(3, state.targetSlot)
    }

    @Test
    fun aNewTargetMidTravelContinuesFromTheCurrentPosition() {
        launch(pendientes)
        showPaused(canceladas)
        rule.mainClock.advanceTimeBy(150)
        val before = state.position.value
        assertTrue("the pill should be travelling, was at $before", before > 0f && before < 3f)
        show(migradas)
        rule.mainClock.advanceTimeBy(FRAME_MS)
        val after = state.position.value
        assertTrue("the pill jumped back from $before to $after", after >= before - 0.01f && after > 0.05f)
        runToIdle()
        assertEquals(2f, state.position.value)
    }

    @Test
    fun withNoSectionThePillFadesOutInPlaceAndFadesBackInOnItsNewRow() {
        launch(pendientes)
        showPaused(day)
        rule.mainClock.advanceTimeBy(MotionTokens.FADE_MS + 2 * FRAME_MS)
        assertEquals(0f, state.alpha.value)
        assertEquals(0f, state.position.value)
        assertEquals(null, state.targetSlot)

        show(terminadas)
        var sawAlpha = false
        repeat(20) {
            rule.mainClock.advanceTimeBy(FRAME_MS)
            val p = state.position.value
            assertTrue("the pill travelled through $p instead of appearing on its row", p == 0f || p == 1f)
            if (state.alpha.value > 0f) {
                sawAlpha = true
                assertEquals(1f, p)
            }
        }
        assertTrue(sawAlpha)
        runToIdle()
        assertEquals(1f, state.position.value)
        assertEquals(1f, state.alpha.value)
    }

    @Test
    fun thePillStretchesOnlyWhileItTravels() {
        launch(pendientes)
        assertEquals(1f, state.stretch(slotHeightDp = 40f, reduceMotion = false), 1e-4f)
        showPaused(canceladas)
        rule.mainClock.advanceTimeBy(100)
        val stretch = state.stretch(slotHeightDp = 40f, reduceMotion = false)
        assertTrue("stretch mid-travel was $stretch", stretch > 1f && stretch <= 1.4f)
        runToIdle()
        assertEquals(1f, state.stretch(slotHeightDp = 40f, reduceMotion = false), 1e-4f)
    }

    @Test
    fun withReduceMotionThePillSlidesButNeverStretches() {
        launch(pendientes, reduceMotion = true)
        showPaused(canceladas)
        repeat(10) {
            rule.mainClock.advanceTimeBy(FRAME_MS)
            assertEquals(1f, state.stretch(slotHeightDp = 40f, reduceMotion = true), 1e-4f)
        }
        assertTrue(state.position.value > 0f)
        runToIdle()
        assertEquals(3f, state.position.value)
    }
}
