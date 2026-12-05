package dev.tonatiuham.dotmark.ui.motion

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.platform.testTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** iOS rubber band (spec 01 section 8, ADR-106): the formula by value, and the effect composing with a LazyColumn. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RubberBandOverscrollTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun noPullGivesNoOffset() {
        assertEquals(0f, rubberBandOffset(pull = 0f, viewport = 1000f), 0f)
    }

    @Test
    fun offsetFollowsTheResistanceFormula() {
        val expected = (1f - 1f / (100f * 0.55f / 1000f + 1f)) * 1000f
        assertEquals(expected, rubberBandOffset(pull = 100f, viewport = 1000f), 0.01f)
    }

    @Test
    fun negativePullGivesTheNegatedOffset() {
        assertEquals(
            -rubberBandOffset(pull = 100f, viewport = 1000f),
            rubberBandOffset(pull = -100f, viewport = 1000f),
            0.0001f,
        )
    }

    @Test
    fun offsetNeverExceedsTheViewport() {
        listOf(1f, 500f, 10_000f, 1_000_000f).forEach { pull ->
            assertTrue(Math.abs(rubberBandOffset(pull, viewport = 1000f)) <= 1000f)
            assertTrue(Math.abs(rubberBandOffset(-pull, viewport = 1000f)) <= 1000f)
        }
    }

    @Test
    fun scrollingListsGetTheRubberBandEffect() {
        var effect: OverscrollEffect? = null
        rule.setContent {
            ProvideRubberBandOverscroll {
                effect = rememberOverscrollEffect()
            }
        }
        rule.waitForIdle()
        assertTrue(effect is RubberBandOverscrollEffect)
    }

    @Test
    fun lazyColumnComposesAndSettlesBackAfterPullingPastTheTop() {
        rule.setContent {
            ProvideRubberBandOverscroll {
                LazyColumn(Modifier.testTag("list")) {
                    items((0 until 50).toList()) { Text("Row $it") }
                }
            }
        }
        rule.onNodeWithTag("list").performTouchInput { swipeDown() }
        rule.waitForIdle()
        rule.onNodeWithText("Row 0").assertIsDisplayed()
    }
}
