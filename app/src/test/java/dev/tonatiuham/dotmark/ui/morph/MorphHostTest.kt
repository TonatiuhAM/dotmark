package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

private const val SOURCE_TAG = "morphTestSource"
private const val TARGET_TAG = "morphTestTarget"
private const val PAIR_KEY = "pair"

/**
 * The morph host at the root of the app (spec 18 section 4.1): it is there once on one and on two panes with the list inside
 * it, its content reads the shared scope, and a shared pair inside it flies from its source to its destination.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MorphHostTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun assertTheListIsInsideOneHost(panes: String) {
        assertEquals("one morph host on $panes", 1, count(MORPH_HOST_TAG))
        rule.onAllNodes(hasTestTag(SHELL_LIST_TAG) and hasAnyAncestor(hasTestTag(MORPH_HOST_TAG))).assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun theAppIsInsideTheHostOnOneAndOnTwoPanes() {
        val lines = listOf("# 2026", "", dayHeading(today.minusDays(1)), "- [ ] tarea 1", "- [ ] tarea 2")
        val file = folder.newFile("bujo.md").also { it.writeText(lines.joinToString("\n", postfix = "\n")) }
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        var layout by mutableStateOf(PaneLayout.ONE)
        rule.setContent { AppRoot(viewModel, paneLayout = layout) }
        rule.waitUntil(5_000) { count(SHELL_LIST_TAG) == 1 }

        assertEquals("one pane has no navigation pane", 0, count(NAV_PANE_TAG))
        assertTheListIsInsideOneHost("one pane")

        layout = PaneLayout.TWO
        rule.waitForIdle()

        assertEquals("two panes have the navigation pane", 1, count(NAV_PANE_TAG))
        assertTheListIsInsideOneHost("two panes")
        rule.onAllNodes(hasTestTag(NAV_PANE_TAG) and hasAnyAncestor(hasTestTag(MORPH_HOST_TAG))).assertCountEquals(1)
    }

    @Test
    fun theHostGivesItsContentTheSharedScope() {
        var inside: MorphHostState? = null
        var outside: MorphHostState? = null
        rule.setContent {
            outside = LocalMorphHost.current
            MorphHost { inside = LocalMorphHost.current }
        }
        rule.waitForIdle()

        assertNotNull("the content of the host reads it", inside)
        assertNull("there is no host outside it", outside)
    }

    /** A 56 dp source at the bottom end and a 320 x 200 dp destination at the top start, sharing bounds by the host's scope. */
    @Composable
    private fun SharedPair(open: Boolean) {
        val host = LocalMorphHost.current ?: return
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(!open, Modifier.align(Alignment.BottomEnd), EnterTransition.None, ExitTransition.None) {
                Box(Modifier.pairBounds(host.sharedScope, this).testTag(SOURCE_TAG).size(56.dp))
            }
            AnimatedVisibility(open, Modifier.align(Alignment.TopStart), EnterTransition.None, ExitTransition.None) {
                Box(Modifier.pairBounds(host.sharedScope, this).testTag(TARGET_TAG).size(320.dp, 200.dp))
            }
        }
    }

    /** Remeasured to the animated bounds: scaled to them, the node's own bounds would keep the destination's proportions. */
    @Composable
    private fun Modifier.pairBounds(scope: SharedTransitionScope, visibility: AnimatedVisibilityScope): Modifier = with(scope) {
        sharedBounds(rememberSharedContentState(PAIR_KEY), visibility, resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds)
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun assertBounds(message: String, expected: Rect, actual: Rect) {
        assertEquals("$message: left", expected.left, actual.left, 1f)
        assertEquals("$message: top", expected.top, actual.top, 1f)
        assertEquals("$message: right", expected.right, actual.right, 1f)
        assertEquals("$message: bottom", expected.bottom, actual.bottom, 1f)
    }

    @Test
    fun aSharedPairInsideTheHostStartsOnItsSource() {
        var open by mutableStateOf(false)
        rule.setContent { MorphHost { SharedPair(open) } }
        rule.waitForIdle()
        assertEquals("the source is inside the host", 1, count(SOURCE_TAG))
        val source = bounds(SOURCE_TAG)

        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { open = true }
        val flight = mutableListOf<Rect>()
        repeat(120) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithTag(TARGET_TAG).fetchSemanticsNodes().firstOrNull()?.let { flight += it.boundsInRoot }
        }
        rule.mainClock.autoAdvance = true

        assertTrue("the destination is drawn while it flies", flight.size > 1)
        assertBounds("the first frame of the flight is the source", source, flight.first())
        val target = with(rule.density) { Rect(0f, 0f, 320.dp.toPx(), 200.dp.toPx()) }
        assertBounds("the last frame of the flight is the destination", target, flight.last())
        val between = flight.count { it.width > source.width + 1f && it.width < target.width - 1f }
        assertTrue("it grows from one to the other ($between frames in between)", between > 3)
    }
}
