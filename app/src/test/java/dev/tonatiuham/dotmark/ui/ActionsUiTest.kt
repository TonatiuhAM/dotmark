package dev.tonatiuham.dotmark.ui

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FaultyFileOps
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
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
import java.io.File
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * ACT-01..03, ACT-05 and the action side of STATE-01 end to end over real temp files: the circle tap and the swipes
 * write exactly their lines, the notice chain offers "Deshacer" level by level, a failed write rolls the row back and a
 * discarded write shows one banner whose "Ver qué pasó" panel carries the repository's data.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ActionsUiTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val day1 = LocalDate.of(2026, 12, 1)
    private val tomorrow = today.plusDays(1)
    private lateinit var file: File
    private lateinit var container: AppContainer
    private lateinit var viewModel: AppViewModel
    private var windowWidthDp by mutableIntStateOf(0)

    private fun bytesOf(lines: List<String>): ByteArray =
        lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Opens the app on a journal whose lines are [lines] (under the heading of 2026-12-01 unless [raw]). */
    private fun launch(vararg lines: String, ops: FileOps = NioFileOps(), raw: Boolean = false) {
        val content = if (raw) lines.toList() else listOf("# 2026", "", dayHeading(day1)) + lines
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(content))
        val preferences = InMemoryPreferencesStore()
        val watcher = FakeFileWatcher()
        val repository = testRepository(ops = ops, prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent {
            // The test can change the window the way a fold or unfold does.
            val base = LocalConfiguration.current
            val width = windowWidthDp
            val config = remember(base, width) { Configuration(base).apply { if (width > 0) screenWidthDp = width } }
            CompositionLocalProvider(LocalConfiguration provides config) { AppRoot(viewModel) }
        }
        waitFor { count(SHELL_TITLE_TAG, byTag = true) > 0 && repository.hasStarted(watcher) }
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
     * Polls [condition] in real time, letting the UI settle between polls. File writes run on another thread, so a
     * poll loop that counts the test clock (as `waitUntil` does) can give up before the write finishes.
     */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun waitForText(text: String) = waitFor { count(text) > 0 }

    private fun waitForNoText(text: String) = waitFor { count(text) == 0 }

    private fun waitForBytes(original: ByteArray) = waitFor { !file.readBytes().contentEquals(original) }

    private fun fileLines(): List<String> = file.readText().removeSuffix("\n").split("\n")

    /** Swipes the row whose text is [text] by [fraction] of the list width; negative is a left swipe. */
    private fun swipeRow(text: String, fraction: Float) {
        val y = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center.y
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val width = list.fetchSemanticsNode().size.width.toFloat()
        list.performTouchInput {
            // A left swipe starts on the card, which ends before the controls' column (trial, ADR-249).
            val startX = if (fraction > 0f) width * 0.2f else width * 0.7f
            swipe(start = Offset(startX, y), end = Offset(startX + width * fraction, y), durationMillis = 300)
        }
        rule.waitForIdle()
    }

    @Test
    fun circleTapCompletesOnlyThatLineOffersUndoAndUndoRestoresTheBytes() {
        launch("- [ ] a", "- [ ] b")
        val original = file.readBytes()

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals(1, diff.removed.size)
        assertEquals(1, diff.added.size)
        assertEquals("- [ ] a", ByteDiff.lines(original)[diff.removed.single()].trimEnd('\n'))
        assertEquals("- [x] a", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        waitForText("Tarea completada")
        rule.onNodeWithText("Deshacer").assertExists()
        // The row left Pendientes: one circle marks done ("b"), one marks pending ("a" in the recent block).
        waitFor { described("Marcar como hecha") == 1 }

        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        waitFor { described("Marcar como hecha") == 2 }
        waitForNoText("Deshacer")
        assertEquals("no notice follows the last undo", 0, count("Tarea completada"))
    }

    @Test
    fun rightSwipePastTheThresholdMigratesTheTaskAndOffersUndo() {
        launch("- [ ] a", "- [ ] b")
        val original = file.readBytes()

        swipeRow("a", 0.6f)
        waitForBytes(original)

        val lines = fileLines()
        assertTrue("the original is now [>]", "- [>] a" in lines)
        assertTrue("the copy is a pending task", "- [ ] a" in lines)
        assertTrue("under tomorrow's heading", dayHeading(tomorrow) in lines)
        assertTrue("the neighbour is untouched", "- [ ] b" in lines)
        assertEquals(lines.indexOf(dayHeading(tomorrow)) + 1, lines.indexOf("- [ ] a"))
        waitForText("Tarea migrada")
        rule.onNodeWithText("Deshacer").assertExists()
    }

    @Test
    fun aRightSwipeTakesTheOriginalOutOfPendientesAtOnceAndTheTaskShowsOnceAsItsCopy() {
        // D-06: while the write is held back, the swiped row is already gone (no row in state migrated, no flash of it);
        // when the write ends, the task shows once, as the pending copy, and Migradas lists the original.
        val faulty = FaultyFileOps()
        launch("- [ ] a", "- [ ] b", ops = faulty)
        val original = file.readBytes()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        faulty.beforeWriteNew = {
            entered.countDown()
            check(release.await(10, TimeUnit.SECONDS)) { "the write was never released" }
        }

        swipeRow("a", 0.6f)
        assertTrue("the write started", entered.await(10, TimeUnit.SECONDS))
        rule.waitForIdle()

        assertTrue("nothing is written yet", file.readBytes().contentEquals(original))
        assertEquals("the swiped row left Pendientes at once", 0, count("a"))
        assertEquals("the neighbour stays", 1, count("b"))
        release.countDown()
        waitForBytes(original)
        waitFor { count("a") == 1 }
        assertEquals("the copy and the neighbour are the two pending rows", 2, described("Marcar como hecha"))
        waitForText("Tarea migrada")
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS)) }
        waitFor { count("a") == 1 && described("Marcar como hecha") == 0 }
        assertEquals("Migradas lists the original", 1, count("a"))
        rule.runOnUiThread { viewModel.navigate(Screen.Home) }
        waitForText("Deshacer")
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        waitFor { described("Marcar como hecha") == 2 }
        assertEquals("the row is back", 1, count("a"))
    }

    @Test
    fun aPendingChildUnderAMigratedParentKeepsTheParentAboveItAsContext() {
        launch("- [>] padre", "\t- [ ] hijo", "- [ ] otra")

        assertEquals(1, count("padre"))
        assertEquals(1, count("hijo"))
    }

    @Test
    fun leftSwipePastTheThresholdCancelsTheTaskAndOffersUndo() {
        launch("- [ ] a", "- [ ] b")
        val original = file.readBytes()

        swipeRow("a", -0.6f)
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals(1, diff.removed.size)
        assertEquals("- [-] a", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        waitForText("Tarea cancelada")
        rule.onNodeWithText("Deshacer").assertExists()
    }

    @Test
    fun undoChainOffersTheNextEntryAndTheLastUndoRestoresTheOriginalBytes() {
        launch("- [ ] a", "- [ ] b")
        val original = file.readBytes()

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitForText("Tarea completada")
        swipeRow("b", -0.6f)
        waitForText("Tarea cancelada")
        assertEquals(2, container.undoStack.size)

        // The first "Deshacer" undoes the cancel and the next entry is offered.
        rule.onNodeWithText("Deshacer").performClick()
        waitForText("Tarea completada")
        assertEquals(1, container.undoStack.size)
        assertEquals(0, count("Tarea cancelada"))
        assertTrue("b is pending again", "- [ ] b" in fileLines())
        assertTrue("a is still done", "- [x] a" in fileLines())

        // The second one restores the original bytes and no notice follows. The offer that follows an undo takes a tap once
        // it has been shown for the double-tap time (ADR-251 (a)).
        rule.mainClock.advanceTimeBy(android.view.ViewConfiguration.getDoubleTapTimeout().toLong())
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        waitForNoText("Deshacer")
        assertEquals(0, count("Tarea completada"))
        assertEquals(0, container.undoStack.size)
    }

    @Test
    fun aNoticeThatTimesOutHidesButTheStackKeepsItsEntry() {
        launch("- [ ] a")
        val original = file.readBytes()

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitForBytes(original)
        waitForText("Tarea completada")

        rule.mainClock.advanceTimeBy(6_000)
        rule.waitForIdle()

        assertEquals(0, count("Tarea completada"))
        assertEquals(0, count("Deshacer"))
        assertEquals(1, container.undoStack.size)
    }

    @Test
    fun uncheckingADoneTaskShowsNoNotice() {
        launch("- [x] hecha")
        val original = file.readBytes()

        rule.onAllNodesWithContentDescription("Marcar como pendiente")[0].performClick()
        waitForBytes(original)
        waitFor { described("Marcar como hecha") == 1 }
        rule.waitForIdle()

        assertTrue("- [ ] hecha" in fileLines())
        assertEquals(0, count("Deshacer"))
        assertEquals(0, container.undoStack.size)
    }

    @Test
    fun aFailedWriteRollsTheRowBackAndShowsTheFailureNotice() {
        val faulty = FaultyFileOps()
        launch("- [ ] a", "- [ ] b", ops = faulty)
        val original = file.readBytes()
        faulty.failAt = FaultyFileOps.FailPoint.TEMP_WRITE

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()

        waitForText("No se pudo guardar el cambio. El archivo no se modificó.")
        waitFor { described("Marcar como hecha") == 2 }
        assertEquals(0, described("Marcar como pendiente"))
        assertTrue(file.readBytes().contentEquals(original))
        assertEquals(0, count("Deshacer"))
    }

    @Test
    fun aWriteDiscardedByAnExternalChangeShowsOneBannerAndTheWhatHappenedPanel() {
        launch("- [ ] a", "- [ ] b")
        // An editor outside the app rewrites the target line; the screen still shows the old one.
        val rewritten = bytesOf(listOf("# 2026", "", dayHeading(day1), "- [ ] a editada", "- [ ] b"))
        file.writeBytes(rewritten)

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()

        val banner = "No se aplicó el cambio: el archivo cambió mientras tanto."
        waitForText(banner)
        rule.waitForIdle()
        assertEquals("one banner, never a second notice for the same write", 1, count(banner))
        assertEquals(0, count("No se pudo guardar el cambio. El archivo no se modificó."))
        assertEquals(0, count("Deshacer"))
        assertTrue("nothing was written", file.readBytes().contentEquals(rewritten))

        rule.onNodeWithText("Ver qué pasó").performClick()
        waitForText("Qué se intentó")
        rule.onNodeWithText("Como estaba").assertExists()
        rule.onNodeWithText("Como está ahora").assertExists()
        rule.onNodeWithText("- [ ] a").assertExists()
        rule.onNodeWithText("- [ ] a editada").assertExists()

        rule.onNodeWithText("Cerrar").performClick()
        waitForNoText("Qué se intentó")
    }

    @Test
    fun theWhatHappenedPanelSaysYaNoExisteWhenTheLineIsGone() {
        launch("- [ ] a", "- [ ] b")
        file.writeBytes(bytesOf(listOf("# 2026", "", dayHeading(day1))))

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()

        waitForText("Ver qué pasó")
        rule.onNodeWithText("Ver qué pasó").performClick()
        waitForText("Como está ahora")
        rule.onNodeWithText("Ya no existe").assertExists()
    }

    @Test
    fun anUndoWhoseLinesChangedOutsideShowsItsWarningThenOffersTheNextEntry() {
        launch("- [ ] a", "- [ ] b")
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitForText("Tarea completada")
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { container.undoStack.size == 2 }
        // An editor outside the app changes the line "b" (the newest entry) wrote.
        file.writeBytes(bytesOf(listOf("# 2026", "", dayHeading(day1), "- [x] a", "- [x] b editada")))

        rule.onNodeWithText("Deshacer").performClick()

        val warning = "No se pudo deshacer: esas líneas cambiaron por fuera."
        waitForText(warning)
        assertEquals("the discarded entry was dropped", 1, container.undoStack.size)
        assertEquals(0, count("Deshacer"))

        // When the warning times out, the next entry is offered.
        rule.mainClock.advanceTimeBy(6_000)
        waitForText("Deshacer")
        assertEquals(0, count(warning))
        assertEquals(1, count("Tarea completada"))
        assertEquals(1, container.undoStack.size)
    }

    @Test
    fun foldingOrUnfoldingMidSwipeCancelsTheGestureAndWritesNothing() {
        launch("- [ ] a", "- [ ] b")
        val original = file.readBytes()
        val y = rule.onNodeWithText("a").fetchSemanticsNode().boundsInRoot.center.y
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val width = list.fetchSemanticsNode().size.width.toFloat()

        // The finger is past the migrate threshold when the window changes, and is lifted afterwards.
        list.performTouchInput { down(Offset(width * 0.2f, y)) }
        list.performTouchInput { moveBy(Offset(width * 0.6f, 0f)) }
        rule.waitForIdle()
        rule.runOnUiThread { windowWidthDp = 700 }
        rule.waitForIdle()
        list.performTouchInput { up() }
        rule.waitForIdle()
        Thread.sleep(300)
        rule.waitForIdle()

        assertTrue("nothing was written", file.readBytes().contentEquals(original))
        assertEquals(0, count("Tarea migrada"))
        assertEquals(0, count("Deshacer"))
        assertEquals(0, container.undoStack.size)
        assertEquals("both rows are still pending", 2, described("Marcar como hecha"))
    }

    /** Runs the TalkBack custom action [label] of the only row that has one. */
    private fun performCustomAction(label: String) {
        val node = rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).fetchSemanticsNode()
        val action = node.config[SemanticsActions.CustomActions].single { it.label == label }
        rule.runOnUiThread { action.action() }
        rule.waitForIdle()
    }

    @Test
    fun theDesmigrarTalkBackActionUnMigratesLikeTheRightSwipe() {
        launch(
            "# 2026",
            "",
            dayHeading(day1),
            "- [>] a",
            "",
            dayHeading(tomorrow),
            "- [ ] a",
            raw = true,
        )
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS)) }
        waitForText("a")
        val original = file.readBytes()

        performCustomAction("Desmigrar")
        waitForBytes(original)

        val lines = fileLines()
        assertTrue("the original is pending again", "- [ ] a" in lines)
        assertTrue("no [>] is left", "- [>] a" !in lines)
        assertEquals("the unmodified copy was deleted", 1, lines.count { it == "- [ ] a" })
        assertEquals("un-migrate is not undoable", 0, count("Deshacer"))
        assertEquals(0, container.undoStack.size)
    }

    @Test
    fun theDescancelarTalkBackActionUnCancelsLikeTheLeftSwipe() {
        launch("- [-] a", "- [/] b")
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.CANCELADAS)) }
        waitForText("a")
        val original = file.readBytes()

        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))[0].let { node ->
            val action = node.fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == "Descancelar" }
            rule.runOnUiThread { action.action() }
        }
        waitForBytes(original)

        val lines = fileLines()
        assertTrue("a is pending again", "- [ ] a" in lines)
        assertTrue("b is untouched", "- [/] b" in lines)
        assertEquals("un-cancel is not undoable", 0, count("Deshacer"))
        assertEquals(0, container.undoStack.size)
    }

    @Test
    fun unMigratingWithAModifiedCopyKeepsTheCopyAndSaysSo() {
        // The copy was completed after the migration, so un-migrate keeps it (spec 06 section 3.2).
        launch(
            "# 2026",
            "",
            dayHeading(day1),
            "- [>] a",
            "",
            dayHeading(tomorrow),
            "- [x] a",
            raw = true,
        )
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS)) }
        waitForText("a")
        val original = file.readBytes()

        swipeRow("a", 0.6f)
        waitForBytes(original)

        waitForText("La copia ya se modificó, así que se dejó como está.")
        val lines = fileLines()
        assertTrue("the original is pending again", "- [ ] a" in lines)
        assertTrue("the copy stays as it was", "- [x] a" in lines)
        assertEquals(0, count("Deshacer"))
    }
}
