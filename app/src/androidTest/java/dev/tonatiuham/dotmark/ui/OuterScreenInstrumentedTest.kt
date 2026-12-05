package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.data.AndroidPermissionChecker
import dev.tonatiuham.dotmark.data.InstrumentedFiles
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * The outer-screen app end to end on the Z Fold (plan 04-19): the real repository over shared storage, the real
 * [AppContainer] and [AppRoot]. It covers the circle tap (ACT-01), the migrate swipe (ACT-02), "Deshacer" (ACT-05)
 * and the reload of a write made by another writer (SC-03).
 *
 * Every test works inside its own `dotmark-instrumented-<UUID>` directory and deletes it afterwards (T-04-35); it never
 * touches the user's journal. Failures print counts and line numbers only, never journal text (T-04-36).
 */
@RunWith(AndroidJUnit4::class)
class OuterScreenInstrumentedTest {
    @get:Rule val rule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var dir: Path
    private lateinit var file: Path
    private lateinit var container: AppContainer
    private lateinit var viewModel: AppViewModel

    private val pastDay = LocalDate.of(2026, 12, 1)
    private val today = pastDay.plusDays(1)
    private val tomorrow = today.plusDays(1)
    private val tasks = listOf("tarea uno", "tarea dos", "tarea tres")

    @Before
    fun setUp() {
        dir = InstrumentedFiles.newDir()
        file = dir.resolve("bujo.md")
        val content = listOf("# 2026", "", SpanishDates.formatDayHeading(pastDay)) + tasks.map { "- [ ] $it" }
        Files.write(file, bytesOf(content))
    }

    @After
    fun tearDown() {
        scope.cancel()
        InstrumentedFiles.deleteDir(dir)
    }

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Opens the app on the file of [setUp], with a clock that says the day after the file's last heading. */
    private fun launch() {
        val preferences = InstrumentedFiles.preferences(scope)
        val repository = InstrumentedFiles.repository(scope, prefs = preferences)
        runBlocking { repository.setActiveFile(file.toString()) }
        container = AppContainer(repository, preferences, AndroidPermissionChecker(), Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent { DotmarkTheme { AppRoot(viewModel) } }
        waitFor { count(SHELL_TITLE_TAG, byTag = true) > 0 }
    }

    private fun count(text: String, byTag: Boolean = false): Int =
        if (byTag) {
            rule.onAllNodesWithTag(text).fetchSemanticsNodes().size
        } else {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().size
        }

    private fun described(description: String): Int =
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    /**
     * Polls [condition] in real time, letting the UI settle between polls. File writes run on another thread, so a poll
     * loop that counts the test clock could give up before the write finishes.
     */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(25)
            rule.waitForIdle()
        }
    }

    private fun waitForText(text: String) = waitFor { count(text) > 0 }

    private fun waitForNoText(text: String) = waitFor { count(text) == 0 }

    private fun currentBytes(): ByteArray = Files.readAllBytes(file)

    private fun waitForBytesToChange(original: ByteArray) = waitFor { !currentBytes().contentEquals(original) }

    private fun fileLines(): List<String> = String(currentBytes(), Charsets.UTF_8).removeSuffix("\n").split("\n")

    private fun linesOf(bytes: ByteArray): List<String> = String(bytes, Charsets.UTF_8).removeSuffix("\n").split("\n")

    /** Swipes the row whose text is [text] by [fraction] of the list width; negative is a left swipe. */
    private fun swipeRow(text: String, fraction: Float) {
        val y = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center.y
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val width = list.fetchSemanticsNode().size.width.toFloat()
        list.performTouchInput {
            val startX = if (fraction > 0f) width * 0.2f else width * 0.9f
            swipe(start = Offset(startX, y), end = Offset(startX + width * fraction, y), durationMillis = 300)
        }
        rule.waitForIdle()
    }

    @Test
    fun theThreeTasksRenderOnPendientes() {
        launch()

        tasks.forEach { waitForText(it) }
        assertEquals("one circle per pending task", tasks.size, described("Marcar como hecha"))
    }

    @Test
    fun circleTapCompletesOnlyThatLineThroughTheAtomicRename() {
        launch()
        tasks.forEach { waitForText(it) }
        val original = currentBytes()

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitForBytesToChange(original)

        val before = linesOf(original)
        val after = linesOf(currentBytes())
        assertEquals("the line count does not change", before.size, after.size)
        val changed = before.indices.filter { before[it] != after[it] }
        assertEquals("exactly one line changed", 1, changed.size)
        assertTrue("the changed line is now [x]", after[changed.single()].startsWith("- [x] "))
        assertEquals("no temp file is left next to the file", listOf("bujo.md"), NioFileOps().list(dir))
    }

    @Test
    fun rightSwipePastHalfMigratesTheSecondTaskUnderTomorrow() {
        launch()
        tasks.forEach { waitForText(it) }
        val original = currentBytes()

        swipeRow(tasks[1], 0.6f)
        waitForBytesToChange(original)

        val lines = fileLines()
        assertTrue("the original is now [>]", "- [>] ${tasks[1]}" in lines)
        assertTrue("the first neighbour is untouched", "- [ ] ${tasks[0]}" in lines)
        assertTrue("the last neighbour is untouched", "- [ ] ${tasks[2]}" in lines)
        val heading = lines.indexOf(SpanishDates.formatDayHeading(tomorrow))
        assertTrue("tomorrow's heading exists", heading >= 0)
        assertEquals("the copy sits right under tomorrow's heading", "- [ ] ${tasks[1]}", lines[heading + 1])
        waitForText("Tarea migrada")
    }

    @Test
    fun deshacerRestoresTheBytesFromBeforeTheMigration() {
        launch()
        tasks.forEach { waitForText(it) }
        val original = currentBytes()
        swipeRow(tasks[1], 0.6f)
        waitForBytesToChange(original)
        waitForText("Deshacer")

        rule.onNodeWithText("Deshacer").performClick()

        waitFor { currentBytes().contentEquals(original) }
        assertArrayEquals("the file is byte-identical to before the migration", original, currentBytes())
        assertEquals("no temp file is left next to the file", listOf("bujo.md"), NioFileOps().list(dir))
    }

    @Test
    fun aWriteByAnotherWriterAppearsWithoutRestartingTheApp() {
        launch()
        tasks.forEach { waitForText(it) }
        // Arm the watcher explicitly and wait for it: the write below must come after, so it is seen as an event.
        runBlocking { container.repository.startObserving() }
        val original = currentBytes()
        val added = "tarea externa"

        Files.write(file, original + "- [ ] $added\n".toByteArray(Charsets.UTF_8))

        waitFor(timeoutMillis = 5_000) { count(added) > 0 }
        assertEquals("the new task joins the three that were there", tasks.size + 1, described("Marcar como hecha"))
    }
}
