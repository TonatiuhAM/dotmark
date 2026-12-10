package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

private const val OUTER_SCREEN = "w411dp-h891dp"
private const val INNER_SCREEN = "w933dp-h704dp"
private const val COMPOSER = "Agregar tarea"
private const val PLUS = "Agregar"

/**
 * The "+" becomes the composer and goes back to being the "+" in the real app (spec 18 §3.4 row 1, MORPH-02, 03, 06, 07, 19
 * and 20), on one and on two panes and with both hands, read frame by frame with the clock paused.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MorphComposerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)

    private fun launch(layout: PaneLayout = PaneLayout.ONE, leftHanded: Boolean = false) {
        val lines = listOf("# 2026", "", dayHeading(today)) + (1..30).map { "- [ ] tarea $it" }
        val file = folder.newFile("bujo.md").also { it.writeText(lines.joinToString("\n", postfix = "\n")) }
        val preferences = InMemoryPreferencesStore()
        runBlocking { preferences.setLeftHanded(leftHanded) }
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        rule.setContent { AppRoot(viewModel, paneLayout = layout) }
        rule.waitUntil(5_000) { count(SHELL_TITLE_TAG) == 1 && viewModel.settings.value.leftHanded == leftHanded }
        rule.waitForIdle()
    }

    private fun count(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun described(description: String): Rect = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun tapPlus() {
        rule.onNodeWithContentDescription(PLUS).performClick()
    }

    /** A tap on the scrim, clear of the composer at the bottom. */
    private fun tapScrim() {
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(topCenter)
            up()
        }
    }

    /** What is around the "+": the list, and on one pane the capsule and the two circles. */
    private fun surroundings(): Map<String, Rect> = buildMap {
        put("the list", tagged(SHELL_LIST_TAG))
        if (count(SECTION_CAPSULE_TAG) == 0) return@buildMap
        put("the capsule", tagged(SECTION_CAPSULE_TAG))
        for (circle in listOf("Configuración", "Filtros")) put(circle, described(circle))
    }

    private class Frame(val surface: Rect?, val surroundings: Map<String, Rect>)

    private fun flight(change: () -> Unit): List<Frame> =
        rule.eachFrame(change = change) { Frame(rule.surfaceBounds(COMPOSER), surroundings()) }

    private fun assertTheComposerIsThePlus() {
        val plus = described(PLUS)
        val around = surroundings()
        val pane = tagged(CONTENT_PANE_TAG)

        val opening = flight { tapPlus() }

        val rest = checkNotNull(rule.surfaceBounds(COMPOSER))
        val opened = opening.mapNotNull { it.surface }
        assertBounds("the first frame of the opening is the +", plus, opened.first())
        assertBounds("the last frame of the opening is the composer", rest, opened.last())
        assertEquals("the composer has the width of the pane", pane.width, rest.width, 1f)
        assertEquals("the composer is docked at the bottom", pane.bottom, rest.bottom, 1f)
        assertEquals("there is one surface", 1, rule.onAllNodes(hasPaneTitle(COMPOSER)).fetchSemanticsNodes().size)

        val closing = flight { tapScrim() }

        val closed = closing.mapNotNull { it.surface }
        assertBounds("the close starts on the composer", rest, closed.first())
        assertBounds("the last frame of the close is the +", plus, closed.last())
        assertNull("the composer is gone", rule.surfaceBounds(COMPOSER))
        assertBounds("the + is back in its place", plus, described(PLUS))
        assertEquals("there is one +", 1, rule.onAllNodesWithContentDescription(PLUS).fetchSemanticsNodes().size)
        assertTrue("something is around the +", around.isNotEmpty())
        (opening + closing).forEachIndexed { i, frame ->
            around.forEach { (name, bounds) -> assertBounds("$name in frame $i", bounds, frame.surroundings.getValue(name)) }
        }
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun thePlusBecomesTheComposerAndComesBackOnOnePane() {
        launch()
        assertTheComposerIsThePlus()
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun thePlusBecomesTheComposerAndComesBackOnOnePaneLeftHanded() {
        launch(leftHanded = true)
        assertTheComposerIsThePlus()
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun thePlusBecomesTheComposerAndComesBackOnTwoPanes() {
        launch(PaneLayout.TWO)
        assertTheComposerIsThePlus()
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun thePlusBecomesTheComposerAndComesBackOnTwoPanesLeftHanded() {
        launch(PaneLayout.TWO, leftHanded = true)
        assertTheComposerIsThePlus()
    }
}
