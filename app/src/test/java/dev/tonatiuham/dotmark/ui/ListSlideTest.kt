package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * NAV-07 and NAV-08 under Robolectric (spec 17 §4.3, ADR-230, ADR-231): a section change slides only the list, by the order
 * of the form shown, inside a frame whose controls neither slide nor double; a change to or from a screen that is not a
 * section fades. The main clock is paused to read the frames in the middle of a change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ListSlideTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val d1 = LocalDate.of(2026, 12, 1)

    /** Three pending tasks, one note and one done task; Migradas and Canceladas are empty. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] tarea 1", "- [ ] tarea 2", "- [ ] tarea 3", "- una nota", "- [x] hecha", "",
    )

    private fun launch(lines: List<String> = journal): AppViewModel {
        val file = folder.newFile("bujo.md")
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        val viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) { titles().isNotEmpty() && viewModel.content.value != null }
        rule.waitForIdle()
        return viewModel
    }

    private fun titles(): List<String> = rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes()
        .map { node -> node.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("") { it.text } }

    private fun title(text: String): SemanticsNodeInteraction = rule.onNode(hasTestTag(SHELL_TITLE_TAG) and hasText(text))

    private fun titleTop(text: String): Float = title(text).fetchSemanticsNode().boundsInRoot.top

    private fun plusCount(): Int = rule.onAllNodesWithContentDescription("Agregar").fetchSemanticsNodes().size

    /** Pauses the main clock, changes the screen and runs the first [millis] of the change. */
    private fun navigatePaused(viewModel: AppViewModel, to: Screen, millis: Long = 100) {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { viewModel.navigate(to) }
        rule.mainClock.advanceTimeBy(millis)
    }

    /** Runs the paused clock frame by frame until the change ends, checking [eachFrame] on every frame. */
    private fun runToIdle(eachFrame: () -> Unit = {}) {
        repeat(60) {
            rule.mainClock.advanceTimeByFrame()
            eachFrame()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test
    fun goingDownFromPendientesToNotasSlidesTheNewListInFromBelowAndKeepsOnePlus() {
        val viewModel = launch()
        val rest = titleTop("Pendientes")
        assertEquals(1, plusCount())

        navigatePaused(viewModel, Screen.Entries(ListScreen.NOTAS))

        assertEquals("both lists are on screen mid-slide", 2, titles().size)
        assertEquals("the + is in the frame, not in the sliding list", 1, plusCount())
        assertTrue("the incoming Notas list enters from below", titleTop("Notas") > rest + 1f)
        assertTrue("the outgoing Pendientes list leaves upward", titleTop("Pendientes") < rest - 1f)

        runToIdle { assertEquals("one + at every frame", 1, plusCount()) }

        assertEquals(listOf("Notas"), titles())
        assertEquals(1, plusCount())
        assertEquals(rest, titleTop("Notas"), 0.5f)
    }
}
