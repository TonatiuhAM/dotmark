package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.toSize
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.components.ACTION_REVIEW
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.LocalGlassBackend
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.RITUAL_MENU_ENTRY
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_LIST_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.rules.TemporaryFolder

/**
 * The real app over a real file, as the walks over every opening use it ([Openings]): everything they reach for is
 * somewhere in its one journal, and its composition can be taken away and back as the activity's is in a fold.
 */
internal class MorphApp(val rule: AndroidComposeTestRule<*, ComponentActivity>, private val folder: TemporaryFolder) {
    val today: LocalDate = LocalDate.of(2026, 12, 2)
    val yesterday: LocalDate = LocalDate.of(2026, 12, 1)

    lateinit var viewModel: AppViewModel
        private set
    lateinit var file: File
        private set
    private lateinit var container: AppContainer

    /** How many writes there are to undo. */
    val undoable: Int get() = container.undoStack.size

    /** The panes the app is in; changing them is a fold with no recreation. */
    var panes by mutableStateOf(PaneLayout.ONE)

    private var composed by mutableStateOf(true)
    private var saved by mutableStateOf(SaveableStateRegistry(null) { true })

    /**
     * A card that nothing is over, not the circles, and its panel when it opens neither. With the rows under the circles'
     * room (ADR-247) that is "dos" in both forms: "tarea 1" is now where the panel docks on the outer screen.
     */
    val plainCard: String get() = "dos"

    /** The tags of a card that has more than its panel shows. */
    val manyTags: List<String> = List(8) { "ET" + ('A' + it) }

    /** The [broken] one has a task with a badge, and an entry and a heading with problems. */
    private fun journal(broken: Boolean): List<String> =
        // The malformed rows come before "muchas", so that under the circles' room (ADR-247) the first of them is still clear
        // of the capsule and of the panel it opens.
        listOf("# 2026", "", dayHeading(today), "- [ ] uno", "- [ ] dos") +
            (if (broken) listOf(" - [ ] mal", "- [ ] buena", "  - [ ] torcida") else emptyList()) +
            listOf("- [ ] " + manyTags.joinToString("") { "\$$it: " } + "muchas") +
            (1..30).map { "- [ ] tarea $it" } +
            (if (broken) listOf("", "## 1.dic.mar", "- [ ] rota") else emptyList()) +
            listOf("", dayHeading(yesterday), "- [ ] vieja", "- [x] hecha", "", dayHeading(LocalDate.of(2026, 11, 28)), "- [ ] de noviembre")

    fun launch(
        layout: PaneLayout,
        broken: Boolean = false,
        glass: GlassBackend? = null,
        keyboard: SoftwareKeyboardController? = null,
        readOnly: Boolean = false,
    ) {
        panes = layout
        file = folder.newFile("bujo.md").also { it.writeText(journal(broken).joinToString("\n", postfix = "\n")) }
        // A byte that is not UTF-8 makes it read-only (ADR-148).
        if (readOnly) file.appendBytes(byteArrayOf(0xE9.toByte(), '\n'.code.toByte()))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent {
            if (composed) {
                CompositionLocalProvider(
                    LocalSaveableStateRegistry provides saved,
                    LocalGlassBackend provides (glass ?: LocalGlassBackend.current),
                    LocalSoftwareKeyboardController provides (keyboard ?: LocalSoftwareKeyboardController.current),
                ) { AppRoot(viewModel, paneLayout = panes) }
            }
        }
        waitFor { count(SHELL_TITLE_TAG) == 1 && isSettled() && (readOnly || viewModel.recentDone.value != null) }
    }

    /** Whether nothing is being written and what the list shows was read from the file as it is. */
    private fun isSettled(): Boolean {
        if (viewModel.busy.value) return false
        val loaded = viewModel.repositoryState.value as? RepositoryState.Loaded ?: return true
        return viewModel.content.value?.list?.model.let { it == null || it === loaded.model }
    }

    /** Polls [condition] in real time: the file and what is shown of it are read on other threads. */
    fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    /** Until the other threads have nothing left to do. */
    fun settle() = waitFor(::isSettled)

    fun set(change: () -> Unit) {
        rule.runOnUiThread(change)
        rule.waitForIdle()
    }

    /** One frame of the paused clock, with what was pending before it. */
    fun oneFrame() {
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    /**
     * The activity is recreated, with the panes of [next], and composes the first frame of the new one. The clock is paused,
     * and `StateRestorationTester` composes nothing while it is.
     */
    fun recreateOneFrame(next: PaneLayout = panes) {
        rule.waitForIdle()
        val values = rule.runOnUiThread { saved.performSave() }
        rule.runOnUiThread {
            composed = false
            Snapshot.sendApplyNotifications()
        }
        oneFrame()
        check(count(CONTENT_PANE_TAG) == 0) { "the composition is still there" }
        rule.runOnUiThread {
            saved = SaveableStateRegistry(values) { true }
            panes = next
            composed = true
            // A state written outside composition reaches it once the global snapshot is applied.
            Snapshot.sendApplyNotifications()
        }
        repeat(4) { if (count(CONTENT_PANE_TAG) == 0) oneFrame() }
    }

    // ---- What there is ----

    fun count(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    /** Where what is tagged [tag] can be seen, or null when it is not there. */
    fun seen(tag: String): Rect? = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull { it.layoutInfo.isPlaced }?.boundsInRoot

    fun described(description: String): SemanticsNodeInteraction = rule.onNodeWithContentDescription(description)

    fun clickable(text: String): SemanticsNodeInteraction = rule.onNode(hasText(text) and hasClickAction())

    private val inTheList = hasAnyAncestor(hasTestTag(SHELL_LIST_TAG))

    /** The row of the list that says [text]. */
    fun row(text: String): SemanticsNodeInteraction = rule.onAllNodes(inTheList and hasClickAction() and hasText(text)).onFirst()

    fun rows(text: String): Int = rule.onAllNodes(inTheList and hasClickAction() and hasText(text)).fetchSemanticsNodes().size

    /** The whole card of that row, and not only what takes its taps. */
    fun card(text: String): Rect = checkNotNull(row(text).fetchSemanticsNode().layoutInfo.parentInfo).getModifierInfo().first().coordinates
        .let { Rect(it.positionInRoot(), it.size.toSize()) }

    /** "Corregir" on the first of the rows with a badge. */
    fun badge(): SemanticsNodeInteraction = rule.onAllNodes(inTheList and hasText("Corregir") and hasClickAction()).onFirst()

    /** "Corregir" of the problem whose line says [line], in the list of them. */
    fun fixOf(line: String): SemanticsNodeInteraction {
        val inProblems = hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG))
        val place = rule.onNode(hasText(line, substring = true) and inProblems).fetchSemanticsNode().boundsInRoot
        val buttons = rule.onAllNodes(hasText("Corregir") and inProblems)
        return buttons[buttons.fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.center.y in place.top..place.bottom }]
    }

    fun ritualRow(): SemanticsNodeInteraction = rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText(RITUAL_MENU_ENTRY))

    fun timeButton(): SemanticsNodeInteraction = rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + NotificationKind.NIGHT.name)

    fun cell(date: LocalDate): SemanticsNodeInteraction = rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + date)

    /** Where the surface of the view of [date] is, also what of it the pane clips (MorphDayTest says why). */
    fun dayView(date: LocalDate): Rect? {
        val itsTitle = hasTestTag(SHELL_TITLE_TAG) and hasText(viewModel.dateLabel(date))
        val list = rule.onAllNodes(hasTestTag(SHELL_LIST_TAG) and hasAnyDescendant(itsTitle))
            .fetchSemanticsNodes().firstOrNull { it.layoutInfo.isPlaced } ?: return null
        val root = list.layoutInfo.coordinates.findRootCoordinates()
        return generateSequence(list.layoutInfo) { it.parentInfo }.map { root.localBoundingBoxOf(it.coordinates, clipBounds = false) }
            .filter { (it.topLeft - list.positionInRoot).getDistance() < 1f }.minBy { it.width * it.height }
    }

    // ---- What can be done ----

    fun back() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    /** A tap on the scrim, the one on top, clear of what is open. */
    fun tapScrim() {
        rule.onAllNodesWithTag(SHEET_SCRIM_TAG).onLast().performTouchInput { click(Offset(2f, 2f)) }
    }

    /** Scrolls the list, which takes the controls that hide with it. */
    fun scrollTheList() {
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("tarea 25"))
        rule.waitForIdle()
    }

    fun revealDay(date: LocalDate) {
        rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG))).performScrollToNode(hasTestTag(NAV_DAY_TAG_PREFIX + date))
        rule.waitForIdle()
    }

    /** A write that was discarded, with its notice. */
    fun discard() = set {
        val attempted = AttemptedAction(ActionKind.CANCEL, "- [ ] vieja")
        viewModel.handle(UseCaseResult.Warn(DiscardInfo(attempted, listOf("- [ ] vieja"), listOf("- [ ] otra"), DiscardReason.TARGET_CHANGED)))
    }

    fun openProblems() {
        waitFor { rule.onAllNodesWithText(ACTION_REVIEW).fetchSemanticsNodes().isNotEmpty() }
        clickable(ACTION_REVIEW).performClick()
        rule.waitForIdle()
    }

    fun openSettings() {
        set { viewModel.openSettings() }
        timeButton().performScrollTo()
        rule.waitForIdle()
    }

    fun waitForTheCard() {
        waitFor { count(RITUAL_CARD_TAG) == 1 }
        rule.waitForIdle()
    }

    /** Another app rewrites the file, and the app reads it. */
    fun writeOutside(change: (String) -> String) {
        file.writeText(change(file.readText()))
        set { viewModel.retry() }
        settle()
    }

    /** The bars of the system get this thick, which moves everything that keeps clear of them. */
    fun growTheBars(top: Int, bottom: Int) {
        rule.runOnUiThread {
            val all = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, top, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bottom))
                .build()
            ViewCompat.dispatchApplyWindowInsets(rule.activity.window.decorView, all)
        }
        rule.waitForIdle()
    }
}

/** Whether [node], or what it is in, has what [matches] looks for. */
internal fun anyAround(node: SemanticsNode, matches: (SemanticsNode) -> Boolean): Boolean =
    generateSequence(node) { it.parent }.any(matches)
