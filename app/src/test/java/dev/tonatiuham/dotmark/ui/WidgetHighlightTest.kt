package dev.tonatiuham.dotmark.ui

import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.components.ENTRY_ROW_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.HighlightedRow
import dev.tonatiuham.dotmark.ui.lists.isItemOf
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.nav.TITLE_BLOCK_DP
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.widget.WidgetRequest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** The scale the system plays animations at: 0 is the device with its animations off, which is what turns reduce motion on. */
private class SystemAnimationScale : MotionDurationScale {
    var factor = 1f
    override val scaleFactor: Float get() = factor
}

/**
 * A task opened from the widget (D-10, spec 12 §3, spec 05 §3.5 and §7, spec 01 §8, UI-SPEC P-10 and P-11): Pendientes
 * shows it scrolled into view, its top 60 dp below the list's top (one title block and `space.sm`), and not scrolled at all
 * when it is already wholly in view; then its row flashes once in `selection`: `motion.fade` (180 ms) in, a 600 ms hold,
 * `motion.fade` out, with `motion.fade.reduced` (150 ms) for both fades with reduce motion. A key the list does not have
 * scrolls nothing and flashes nothing, and the target is used once either way. Nothing is written.
 *
 * The main clock is paused to read the flash frame by frame; the rows are projected on another thread, so a standard test
 * dispatcher runs the composition on the test's thread (as ListSlideTest), and the waits for those rows are in real time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp", shadows = [AllFilesAccessEnvironment::class])
class WidgetHighlightTest {
    private val systemScale = SystemAnimationScale()

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectContext = StandardTestDispatcher() + systemScale)
    @get:Rule val folder = TemporaryFolder()

    private val day = LocalDate.of(2026, 12, 1)
    private lateinit var file: File
    private lateinit var original: ByteArray
    private lateinit var watcher: FakeFileWatcher
    private lateinit var repository: FileRepository
    private lateinit var viewModel: AppViewModel

    /** [count] first-level pending tasks, "tarea 01" to "tarea NN", each with the tag [tag] when one is given. */
    private fun tasks(count: Int = 30, tag: String? = null): List<String> =
        (1..count).map { n -> "- [ ] " + (tag?.let { "\$$it: " } ?: "") + "tarea %02d".format(n) }

    private fun bytesOf(lines: List<String>): ByteArray =
        (listOf("# 2026", "", dayHeading(day)) + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Composes the app again from its saved state, over the same view model, as a recreation of the activity does. */
    private val restoration by lazy { StateRestorationTester(rule) }

    /**
     * The app open on Pendientes over a temp journal with [lines] under one day; with [reduceMotion], the system's animations
     * off; with [restorable], composed so that a recreation can be emulated ([restoration]).
     */
    private fun loaded(lines: List<String>, reduceMotion: Boolean = false, restorable: Boolean = false) {
        if (reduceMotion) {
            Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
            systemScale.factor = 0f
        }
        file = folder.newFile("bujo.md")
        original = bytesOf(lines)
        file.writeBytes(original)
        val preferences = InMemoryPreferencesStore()
        watcher = FakeFileWatcher()
        repository = testRepository(prefs = preferences, watcher = watcher)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { day.plusDays(1) }))
        if (restorable) {
            restoration.setContent { AppRoot(viewModel, paneLayout = PaneLayout.ONE) }
        } else {
            rule.setContent { AppRoot(viewModel, paneLayout = PaneLayout.ONE) }
        }
        rule.waitUntil(10_000) { count(SHELL_TITLE_TAG) == 1 && viewModel.content.value?.screen == Screen.Home }
        rule.waitForIdle()
    }

    private fun count(tag: String) = rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size

    /** The titles of the lists on screen (two while one slides out). */
    private fun titles(): List<String> = rule.onAllNodesWithTag(SHELL_TITLE_TAG, useUnmergedTree = true).fetchSemanticsNodes()
        .map { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } }

    /** The row key of the Pendientes row that reads [text]. */
    private fun keyOf(text: String): String = checkNotNull(viewModel.current.value).rows.single { it.text == text }.key

    /** The keys of the list items that are flashing now. */
    private fun flashing(): List<String> =
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(HighlightedRow), useUnmergedTree = true).fetchSemanticsNodes()
            .map { it.config[HighlightedRow] }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun row(key: String): Rect = bounds(ENTRY_ROW_TAG_PREFIX + key)

    private fun dp(value: Float): Float = value * rule.density.density

    /** The top of the list's content, at rest: the title item's top (its text has `space.md` above it). */
    private fun contentTop(): Float = bounds(SHELL_TITLE_TAG).top - dp(Spacing.md.value)

    /** Pauses the main clock and hands the app the widget's tap on the task [key], as MainActivity does. */
    private fun tapTask(key: String) {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread {
            viewModel.onWidgetRequest(WidgetRequest.Task(key))
            Snapshot.sendApplyNotifications()
        }
    }

    /** One frame of the paused clock, after what the main thread has queued (the view model's flows). */
    private fun frame() {
        shadowOf(Looper.getMainLooper()).idle()
        rule.mainClock.advanceTimeByFrame()
    }

    /** Steps the paused clock until [condition] holds, waiting in real time for what is projected on another thread. */
    private fun stepUntil(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            if (System.currentTimeMillis() > end) fail("$what not met")
            Thread.sleep(2)
            frame()
        }
    }

    /** Steps the paused clock to the first frame a row flashes in, which the timings below are counted from. */
    private fun stepToTheFlash() = stepUntil("a row flashes") { flashing().isNotEmpty() }

    private fun assertNothingWritten() = assertArrayEquals("the journal is unchanged", original, file.readBytes())

    private val fade = MotionTokens.FADE_MS.toLong()

    private val hold = 600L

    @Test
    fun aTaskFarDownIsScrolledIntoViewBelowTheTitleBlockAndFlashesOnce() {
        loaded(tasks())
        val key = keyOf("tarea 25")
        val top = contentTop()
        assertEquals("the row is far below the window at first", 0, count(ENTRY_ROW_TAG_PREFIX + key))

        tapTask(key)
        stepToTheFlash()

        assertEquals("its row flashes, and only it", listOf(key), flashing())
        assertNull("the target is used once the list has scrolled", viewModel.scrollTarget.value)
        val list = bounds(SHELL_LIST_TAG)
        val shown = row(key)
        assertTrue("below the title block: $shown, content top $top", shown.top >= top + dp(TITLE_BLOCK_DP) - 0.5f)
        assertTrue("wholly inside the list: $shown in $list", shown.top >= list.top && shown.bottom <= list.bottom + 0.5f)

        rule.mainClock.advanceTimeBy(fade + hold + fade - 32)
        assertEquals("it still flashes two frames before 180 + 600 + 180 ms", listOf(key), flashing())
        rule.mainClock.advanceTimeBy(32)
        assertEquals("180 + 600 + 180 ms after it started, the flash is over", emptyList<String>(), flashing())

        repeat(60) {
            frame()
            assertEquals("it flashes once", emptyList<String>(), flashing())
        }
        assertEquals("the row stays where the scroll put it", shown, row(key))
        assertNothingWritten()
    }

    @Test
    fun aTaskAlreadyWhollyInViewIsNotScrolledToAndStillFlashes() {
        loaded(tasks())
        val key = keyOf("tarea 02")
        val title = bounds(SHELL_TITLE_TAG)
        val before = row(key)

        tapTask(key)
        stepToTheFlash()

        assertEquals(listOf(key), flashing())
        assertEquals("the list did not move", title, bounds(SHELL_TITLE_TAG))
        assertEquals("the row did not move", before, row(key))
        assertNull(viewModel.scrollTarget.value)
        assertNothingWritten()
    }

    @Test
    fun withReduceMotionTheFlashIsOverBy930Milliseconds() {
        loaded(tasks(), reduceMotion = true)
        val key = keyOf("tarea 25")

        tapTask(key)
        stepToTheFlash()
        rule.mainClock.advanceTimeBy(MotionTokens.FADE_REDUCED_MS.toLong())
        assertEquals("the fades take their 150 ms with the system's animations off", listOf(key), flashing())

        rule.mainClock.advanceTimeBy(930L - MotionTokens.FADE_REDUCED_MS)

        assertEquals("150 + 600 + 150 ms", emptyList<String>(), flashing())
        assertNothingWritten()
    }

    @Test
    fun withoutReduceMotionTheFlashStillRunsAt930Milliseconds() {
        loaded(tasks())
        val key = keyOf("tarea 25")

        tapTask(key)
        stepToTheFlash()
        rule.mainClock.advanceTimeBy(930)

        assertEquals("180 + 600 + 180 ms", listOf(key), flashing())
        assertNothingWritten()
    }

    @Test
    fun aStaleKeyScrollsNothingAndFlashesNothing() {
        loaded(tasks())
        val title = bounds(SHELL_TITLE_TAG)

        tapTask("not-a-row")
        repeat(60) {
            frame()
            assertEquals("nothing flashes", emptyList<String>(), flashing())
        }

        assertNull(viewModel.scrollTarget.value)
        assertEquals("the list did not move", title, bounds(SHELL_TITLE_TAG))
        assertNothingWritten()
    }

    @Test
    fun aTaskWhoseRowIsGoneWhenTheListComesIsNeitherScrolledToNorFlashed() {
        val lines = tasks()
        loaded(lines)
        val key = keyOf("tarea 25")
        val title = bounds(SHELL_TITLE_TAG)
        rule.waitUntil(5_000) { watcher.isStarted }

        tapTask(key)
        assertEquals("the target is set while the row is there", key, viewModel.scrollTarget.value)
        // Before the list takes the target, the file changes outside the app and the task is no longer in it.
        val changed = bytesOf(lines.filterNot { it.endsWith("tarea 25") })
        file.writeBytes(changed)
        original = changed
        watcher.emit(null)
        val end = System.currentTimeMillis() + 10_000
        while (viewModel.content.value?.list?.rows?.any { it.key == key } != false) {
            if (System.currentTimeMillis() > end) fail("the change was not read")
            Thread.sleep(10)
            shadowOf(Looper.getMainLooper()).idle()
        }

        repeat(60) {
            frame()
            assertEquals("nothing flashes", emptyList<String>(), flashing())
        }

        assertNull("the target is used all the same", viewModel.scrollTarget.value)
        assertEquals("the list did not move", title, bounds(SHELL_TITLE_TAG))
        assertNothingWritten()
    }

    @Test
    fun withAnActiveFilterRowAboveTheRowReachedIsStillTheRightOne() {
        loaded(tasks(tag = "CASA"))
        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false) }
        rule.waitUntil(10_000) { count(ACTIVE_FILTER_ROW_TAG) == 1 }
        rule.waitForIdle()
        val key = keyOf("tarea 15")
        val top = contentTop()

        tapTask(key)
        stepToTheFlash()

        assertEquals(listOf(key), flashing())
        val shown = row(key)
        // The item's top goes 60 dp below the content top; the row is 4 dp lower when it has the gap between cards above it.
        val offset = (shown.top - top) / rule.density.density
        assertTrue("its own row is the one 60 dp below the top: $offset dp", offset in 59.5f..64.5f)
        assertNothingWritten()
    }
    private val home = ViewKey.OfList(ListScreen.PENDIENTES)

    /** The key of the first list item that is the row [key] in the group-by-tag mode (its section prefixes it). */
    private fun firstItemOf(key: String): String {
        val row = checkNotNull(viewModel.current.value).rows.single { it.key == key }
        return checkNotNull(viewModel.content.value?.sections).flatMap { it.rows }.first { isItemOf(it.key, row) }.key
    }

    /** Runs the paused clock through the flash that started on this frame, to its end and a little more. */
    private fun runOutTheFlash() {
        rule.mainClock.advanceTimeBy(fade + hold + fade + 64)
        assertEquals(emptyList<String>(), flashing())
    }

    @Test
    fun inGroupByTagTheFirstItemOfTheTaskIsReachedAndOnlyItFlashes() {
        // Sections in order: ALFA (15 tasks), BETA (the task), GAMA (15 tasks), ZETA (the task again), far down.
        loaded(tasks(15, tag = "ALFA") + "- [ ] \$BETA: \$ZETA: objetivo" + (1..15).map { "- [ ] \$GAMA: otra %02d".format(it) })
        rule.runOnUiThread { viewModel.applyView(TagFilter(), grouped = true) }
        rule.waitUntil(10_000) { viewModel.content.value?.sections != null }
        rule.waitForIdle()
        val key = keyOf("objetivo")
        val first = firstItemOf(key)
        assertTrue("its first item is that of the BETA section: $first", first.startsWith("BETA/"))
        val top = contentTop()

        tapTask(key)
        stepToTheFlash()

        assertEquals("only its first item flashes", listOf(first), flashing())
        val offset = (row(first).top - top) / rule.density.density
        assertTrue("that item is the one 60 dp below the top: $offset dp", offset in 59.5f..64.5f)
        assertTrue("group-by-tag stays (UI-SPEC R-4)", viewModel.views.value.getValue(home).grouped)
        assertNull(viewModel.scrollTarget.value)
        runOutTheFlash()
        assertNothingWritten()
    }

    @Test
    fun aTaskTheFilterHidIsReachedInTheUnfilteredListWithNoFrameOfTheOldFilter() {
        val lines = tasks(tag = "CASA").map { if (it.endsWith("tarea 25")) "- [ ] tarea 25" else it }
        loaded(lines)
        val key = keyOf("tarea 25")
        val top = contentTop()
        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false) }
        rule.waitUntil(10_000) { count(ACTIVE_FILTER_ROW_TAG) == 1 && viewModel.current.value?.rows?.none { it.key == key } == true }
        rule.waitForIdle()

        tapTask(key)
        frame()
        stepUntil("a row flashes") {
            assertEquals("no frame shows the filter it had", 0, count(ACTIVE_FILTER_ROW_TAG))
            flashing().isNotEmpty()
        }

        assertEquals(listOf(key), flashing())
        assertEquals("the filter is gone", TagFilter(), viewModel.views.value.getValue(home).filter)
        val offset = (row(key).top - top) / rule.density.density
        assertTrue("its row is the one 60 dp below the top: $offset dp", offset in 59.5f..64.5f)
        runOutTheFlash()
        assertNothingWritten()
    }

    @Test
    fun aTaskTheDayFilterHidIsReachedInTheListWithNoDayAndNoFrameOfTheOldOne() {
        loaded(tasks(tag = "CASA"))
        val key = keyOf("tarea 25")
        val top = contentTop()
        // Today is the 2nd and the tasks are of the 1st: «Hoy» hides them all.
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false) }
        rule.waitUntil(10_000) { count(ACTIVE_DAY_CHIP_TAG) == 1 && viewModel.current.value?.rows?.none { it.key == key } == true }
        rule.waitForIdle()

        tapTask(key)
        frame()
        stepUntil("a row flashes") {
            assertEquals("no frame shows the day it had", 0, count(ACTIVE_DAY_CHIP_TAG))
            flashing().isNotEmpty()
        }

        assertEquals(listOf(key), flashing())
        assertNull("the day is gone", viewModel.views.value.getValue(home).days)
        val offset = (row(key).top - top) / rule.density.density
        assertTrue("its row is the one 60 dp below the top: $offset dp", offset in 59.5f..64.5f)
        runOutTheFlash()
        assertNothingWritten()
    }

    @Test
    fun aDayThatDoesNotHideTheTaskStaysAndTheRowBelowItsChipIsTheRightOne() {
        loaded(tasks(tag = "CASA"))
        val key = keyOf("tarea 25")
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }
        rule.waitUntil(10_000) { count(ACTIVE_DAY_CHIP_TAG) == 1 }
        rule.waitForIdle()
        val top = contentTop()

        tapTask(key)
        stepToTheFlash()

        assertEquals(listOf(key), flashing())
        assertEquals("the day that does not hide it stays", DayFilter.Yesterday, viewModel.views.value.getValue(home).days)
        val offset = (row(key).top - top) / rule.density.density
        assertTrue("its own row is the one 60 dp below the top: $offset dp", offset in 59.5f..64.5f)
        runOutTheFlash()
        assertNothingWritten()
    }

    @Test
    fun afterTheFlashARecreationNeitherScrollsNorFlashesAgain() {
        loaded(tasks(), restorable = true)
        val key = keyOf("tarea 25")
        tapTask(key)
        stepToTheFlash()
        runOutTheFlash()
        val shown = row(key)

        rule.mainClock.autoAdvance = true
        restoration.emulateSavedInstanceStateRestore()
        rule.mainClock.autoAdvance = false
        repeat(60) {
            frame()
            assertEquals("a recreation flashes nothing", emptyList<String>(), flashing())
        }

        assertEquals("nor does it scroll", shown, row(key))
        assertNull(viewModel.scrollTarget.value)
        assertNothingWritten()
    }

    @Test
    fun afterTheFlashAReturnToPendientesNeitherScrollsNorFlashesAgain() {
        loaded(tasks())
        val atRest = bounds(SHELL_TITLE_TAG)
        tapTask(keyOf("tarea 25"))
        stepToTheFlash()
        runOutTheFlash()
        // Back at the top by hand, so a scroll to the task on the way back would show.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(0)
        repeat(10) { frame() }
        assertEquals(atRest, bounds(SHELL_TITLE_TAG))

        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.NOTAS)) }
        stepUntil("Notas alone") { titles() == listOf("Notas") }
        rule.runOnUiThread { viewModel.navigate(Screen.Home) }
        stepUntil("Pendientes alone") {
            assertEquals("a return to Pendientes flashes nothing", emptyList<String>(), flashing())
            titles() == listOf("Pendientes")
        }
        repeat(60) {
            frame()
            assertEquals("a return to Pendientes flashes nothing", emptyList<String>(), flashing())
        }

        assertEquals("Pendientes is where it was left, not at the task", atRest, bounds(SHELL_TITLE_TAG))
        assertNull(viewModel.scrollTarget.value)
        assertNothingWritten()
    }

    @Test
    fun aSecondRequestWhileTheFirstFlashRunsStopsItAtOnceAndRunsItsOwn() {
        loaded(tasks())
        val first = keyOf("tarea 25")
        val second = keyOf("tarea 05")
        tapTask(first)
        stepToTheFlash()
        rule.mainClock.advanceTimeBy(fade + 160)
        assertEquals("the first flash holds", listOf(first), flashing())

        tapTask(second)
        var firstStopped = false
        stepUntil("the second flash starts") {
            val now = flashing()
            assertTrue("never two flashes: $now", now.size <= 1)
            if (first !in now) firstStopped = true
            assertFalse("the first does not come back once it stopped", firstStopped && first in now)
            now == listOf(second)
        }

        assertTrue(firstStopped)
        rule.mainClock.advanceTimeBy(fade + hold + fade - 32)
        assertEquals("the second runs its whole flash", listOf(second), flashing())
        rule.mainClock.advanceTimeBy(32)
        assertEquals(emptyList<String>(), flashing())
        assertNothingWritten()
    }
}
