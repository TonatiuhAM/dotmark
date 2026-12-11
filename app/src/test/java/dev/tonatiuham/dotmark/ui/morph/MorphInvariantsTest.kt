package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import dev.tonatiuham.dotmark.ui.composeView
import dev.tonatiuham.dotmark.ui.talkBackReaches
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.components.ACTION_CLOSE
import dev.tonatiuham.dotmark.ui.components.LABEL_SHOW_ALL
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_ADD
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_MORE
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.sheets.ACTION_ADD_SUBTASK
import dev.tonatiuham.dotmark.ui.sheets.ACTION_CONVERT_TO_NOTE
import dev.tonatiuham.dotmark.ui.sheets.ACTION_DELETE
import dev.tonatiuham.dotmark.ui.sheets.ACTION_FIX_HEADING
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.DELETE_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_ALL_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_HOIST
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_FIX_ALL_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val Focused = SemanticsMatcher.expectValue(SemanticsProperties.Focused, true)
private val Titled = SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)
private val Live = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

/** The rows of the table whose surface takes the focus, and the one that is a list itself. */
private const val PLUS = 1
private const val CHILD = 15
private const val DAY = 13


/**
 * What an opening does not change, whichever it is (the table of [Openings]): what TalkBack reads and reaches (spec 18 §4.4,
 * criterion 24) and the file (criterion 27).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [36])
class MorphInvariantsTest(opening: Any, @Suppress("UNUSED_PARAMETER") where: String, panes: Any) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}, {1}")
        fun openings(): List<Array<Any>> = everyOpening()
    }

    private val opening = opening as Opening
    private val panes = panes as PaneLayout

    @get:Rule(order = 0) val screen: ExternalResource = ScreenOf(this.panes)

    @get:Rule(order = 1) val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule(order = 2) val folder = TemporaryFolder()

    private val app by lazy { MorphApp(rule, folder) }

    private fun launch() {
        app.launch(panes, opening.broken)
        // So the tallest of them leaves something of its scrim in sight.
        app.growTheBars(40, 0)
        opening.arrive(app)
        rule.waitForIdle()
        opening.step(app)
        rule.waitForIdle()
    }

    private fun isOpen(): Boolean = opening.surface(app) != null

    /**
     * Whether TalkBack reaches [node], read from the nodes Compose gives it: an ancestor with `hideFromAccessibility` does not
     * hide a node (review WR-01).
     */
    private fun isReached(node: SemanticsNode): Boolean = talkBackReaches(composeView(rule), node)

    /** Whether TalkBack reaches anything tagged [tag] or inside it. */
    private fun reachesAnyOf(tag: String): Boolean =
        rule.onAllNodes(hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true).fetchSemanticsNodes().any(::isReached)

    private fun nodes(matcher: SemanticsMatcher): List<SemanticsNode> = rule.onAllNodes(matcher).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }

    private fun titles(): List<String> = nodes(Titled).map { it.config[SemanticsProperties.PaneTitle] }

    private fun announced(): List<String> = nodes(Live).map { it.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") ?: "a live region" }

    private fun focused(): List<String?> = nodes(Focused).map { it.config.getOrNull(SemanticsProperties.TestTag) }

    private class Frame(val isOpen: Boolean, val titles: List<String>, val announced: List<String>, val focused: List<String?>, val under: Int)

    /** How many rows there are of the list that a full screen covers. */
    private fun rowsUnder(): Int = nodes(hasTestTag(SHELL_LIST_TAG)).size - if (opening.row == DAY) 1 else 0

    private fun flight(change: () -> Unit): List<Frame> =
        rule.eachFrame(change = change) { Frame(isOpen(), titles(), announced(), focused(), rowsUnder()) }

    /** Nothing is read out in [flight] that was not there [before] it, but for the title of what opens. */
    private fun assertNothingElseIsReadOut(flight: List<Frame>, before: Frame) {
        flight.forEachIndexed { i, frame ->
            val new = frame.titles.toMutableList().apply { before.titles.forEach { remove(it) } }
            assertTrue("frame $i: the titles $new", new.isEmpty() || new == listOf(opening.titled))
            assertTrue("frame $i: ${frame.announced} is said", before.announced.containsAll(frame.announced))
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun talkBackReadsAndReachesWhatItDid() {
        launch()
        val before = Frame(isOpen(), titles(), announced(), focused(), 0)
        val scrims = app.count(SHEET_SCRIM_TAG)
        val stays = before.titles.filter { it != opening.leaving }

        val opened = flight { opening.tap(app) }
        assertNothingElseIsReadOut(opened, before)
        for ((i, frame) in opened.dropWhile { !it.isOpen }.withIndex()) {
            if (opening.titled != null) assertEquals("it has one title, frame $i", 1, frame.titles.count { it == opening.titled } - stays.count { it == opening.titled })
            if (opening.rests == Rests.FULL) assertEquals("the list under it is not there, frame $i", 0, frame.under)
        }
        assertEquals("its title and those of what it is over", stays + listOfNotNull(opening.titled), titles())

        val composes = opening.row == PLUS || opening.row == CHILD
        assertEquals("only the field of a composer takes the focus", if (composes) listOf(COMPOSER_TEXT_TAG) else before.focused, opened.last().focused)

        if (opening.hasScrim) {
            val scrim = rule.onAllNodesWithTag(SHEET_SCRIM_TAG).fetchSemanticsNodes().last()
            assertEquals("the scrim is a button", Role.Button, scrim.config.getOrNull(SemanticsProperties.Role))
            assertEquals("that closes", ACTION_CLOSE, scrim.config.getOrNull(SemanticsActions.OnClick)?.label)
            assertTrue("and can be reached", isReached(scrim))
            assertFalse("the list under it cannot", reachesAnyOf(SHELL_LIST_TAG))
        }
        if (panes == PaneLayout.TWO) {
            assertEquals("the sidebar is inert but beside a full screen", !opening.hasScrim, reachesAnyOf(NAV_SIDEBAR_TAG))
        }

        val closed = flight { app.back() }
        val open = Frame(true, stays + listOfNotNull(opening.titled), before.announced, before.focused, 0)
        assertNothingElseIsReadOut(closed, open)
        assertEquals("no title of it is left", stays, titles())
        assertEquals("nor any scrim", if (opening.leaving == null) scrims else 0, app.count(SHEET_SCRIM_TAG))
        assertEquals("and nothing has the focus", emptyList<String?>(), focused().filter { it == COMPOSER_TEXT_TAG })
    }

    @Test
    fun openedAndClosedInAnyWayItWritesNothing() {
        launch()
        val bytes = app.file.readBytes()
        val other = if (panes == PaneLayout.ONE) PaneLayout.TWO else PaneLayout.ONE
        val ways = listOfNotNull<Pair<String, () -> Unit>>(
            ("the scrim" to app::tapScrim).takeIf { opening.hasScrim },
            "back" to { app.back() },
            "a fold and an unfold" to {
                app.set { app.panes = other }
                app.set { app.panes = panes }
                if (isOpen()) app.back()
            },
            "a recreation" to {
                rule.mainClock.autoAdvance = false
                app.recreateOneFrame()
                rule.mainClock.autoAdvance = true
                rule.waitForIdle()
                app.back()
            },
        )
        for ((way, leave) in ways) {
            opening.tap(app)
            rule.waitForIdle()
            assertTrue("$way: it is open", isOpen())
            leave()
            rule.waitForIdle()
            assertFalse("$way: it is closed", isOpen())
            assertArrayEquals("$way: nothing is written", bytes, app.file.readBytes())
            reachItAgain()
        }
        for (count in listOf(1, 4, 9)) {
            rule.mainClock.autoAdvance = false
            opening.tap(app)
            repeat(count) { app.oneFrame() }
            app.back()
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            assertFalse("turned round after $count frames: it is closed", isOpen())
            reachItAgain()
        }
        // A late write would show up after everything.
        Thread.sleep(200)
        app.settle()
        assertArrayEquals("nothing is written", bytes, app.file.readBytes())
        assertEquals("nothing to undo", 0, app.undoable)
    }

    /**
     * With the clock stopped [frames] frames after [change], taps down the pane where the rows have their circles and their
     * texts, at most [taps] times and not in what is [clear] of them.
     */
    private fun tapAllOverAfter(frames: Int, taps: Int = Int.MAX_VALUE, clear: Rect = Rect.Zero, change: () -> Unit) {
        val bytes = app.file.readBytes()
        val pane = app.tagged(CONTENT_PANE_TAG)
        rule.mainClock.autoAdvance = false
        change()
        repeat(frames) { app.oneFrame() }
        val places = listOf(40f, 140f).flatMap { x ->
            generateSequence(150f) { it + 40f }.takeWhile { it < pane.bottom }.map { Offset(pane.left + x, it) }
        }
        rule.onRoot().performTouchInput { places.filterNot { clear.contains(it) }.take(taps).forEach { click(it) } }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        Thread.sleep(200)
        app.settle()
        assertArrayEquals("nothing is written", bytes, app.file.readBytes())
        assertEquals("no row is marked", emptyMap<String, Any>(), app.viewModel.overrides.value)
        assertEquals("nothing to undo", 0, app.undoable)
    }

    @Test
    fun noTapReachesAnythingAsItOpens() {
        launch()
        tapAllOverAfter(3) { opening.tap(app) }
    }

    @Test
    fun noTapReachesAnythingAsItCloses() {
        launch()
        opening.tap(app)
        rule.waitForIdle()
        // A tap on the scrim opens it again, and as soon as something can be seen on it, it can be used.
        if (opening.hasScrim) tapAllOverAfter(3, taps = 3, clear = checkNotNull(opening.surface(app))) { app.back() } else tapAllOverAfter(3) { app.back() }
    }

    /** What closes as it opens is there again, and what a fold moves is in sight. */
    private fun reachItAgain() {
        opening.reveal(app)
        rule.waitForIdle()
        if (opening.leaving != null && opening.leaving !in titles()) opening.step(app)
        rule.waitForIdle()
    }
}

/**
 * What the openings leave as it was (spec 18 §7, criteria 16 and 27): each thing that writes writes its own lines, once; the
 * sections slide; and a read-only file opens nothing it did not.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MorphInvariantsFileTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val app by lazy { MorphApp(rule, folder) }

    // ---- What writes ----

    /**
     * Does [open] and taps [confirm] three times, twice at once and once more as what it is on closes: the file is then as
     * [expected] says, and no more than [lines] lines of it left and came.
     */
    private fun assertWritesOnce(
        broken: Boolean = false,
        lines: Pair<Int, Int> = 1 to 1,
        open: () -> Unit,
        confirm: () -> SemanticsNodeInteraction,
        expected: (String) -> String,
    ) {
        app.launch(PaneLayout.ONE, broken)
        val before = app.file.readBytes()
        open()
        rule.waitForIdle()
        val at = confirm().fetchSemanticsNode().boundsInRoot.center
        rule.mainClock.autoAdvance = false
        repeat(2) { rule.onRoot().performTouchInput { click(at) } }
        repeat(3) { app.oneFrame() }
        rule.onRoot().performTouchInput { click(at) }
        rule.mainClock.autoAdvance = true
        app.waitFor { !app.file.readBytes().contentEquals(before) }
        app.settle()
        // A second write would come after the first.
        Thread.sleep(200)
        app.settle()

        assertEquals(expected(String(before)), app.file.readText())
        val diff = ByteDiff.diff(before, app.file.readBytes())
        assertEquals("the lines that leave and come", lines, diff.removed.size to diff.added.size)
    }

    private fun openCard(text: String) {
        app.row(text).performClick()
        rule.waitForIdle()
    }

    @Test
    fun anEditChangesItsLineOnce() = assertWritesOnce(
        open = {
            openCard("dos")
            rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("dos veces")
        },
        confirm = { rule.onNodeWithTag(EDIT_SAVE_TAG) },
        expected = { it.replace("- [ ] dos\n", "- [ ] dos veces\n") },
    )

    @Test
    fun aNewEntryAddsItsLineOnce() = assertWritesOnce(
        lines = 0 to 1,
        open = {
            app.described(DESCRIPTION_ADD).performClick()
            rule.waitForIdle()
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("nueva")
        },
        confirm = { rule.onNodeWithTag(COMPOSER_CONFIRM_TAG) },
        expected = { it.replace("- [ ] tarea 30\n", "- [ ] tarea 30\n- [ ] nueva\n") },
    )

    @Test
    fun aChildAddsItsLineOnce() = assertWritesOnce(
        lines = 0 to 1,
        open = {
            openCard("uno")
            app.clickable(ACTION_ADD_SUBTASK).performClick()
            rule.waitForIdle()
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")
        },
        confirm = { rule.onNodeWithTag(COMPOSER_CONFIRM_TAG) },
        expected = { it.replace("- [ ] uno\n", "- [ ] uno\n\t- [ ] hija\n") },
    )

    @Test
    fun aConversionChangesItsLineOnce() = assertWritesOnce(
        open = { openCard("dos") },
        confirm = { app.clickable(ACTION_CONVERT_TO_NOTE) },
        expected = { it.replace("- [ ] dos\n", "- dos\n") },
    )

    @Test
    fun aDeleteTakesItsLineOnce() = assertWritesOnce(
        lines = 1 to 0,
        open = {
            openCard("uno")
            app.clickable(ACTION_DELETE).performClick()
        },
        confirm = { rule.onNodeWithTag(DELETE_CONFIRM_TAG) },
        expected = { it.replace("- [ ] uno\n", "") },
    )

    @Test
    fun aCorrectionFromItsRowChangesItsLineOnce() = assertWritesOnce(
        broken = true,
        open = { app.badge().performClick() },
        confirm = { app.clickable(FIX_HOIST) },
        expected = { it.replace(" - [ ] mal\n", "- [ ] mal\n") },
    )

    @Test
    fun aCorrectionFromTheListChangesItsLineOnce() = assertWritesOnce(
        broken = true,
        open = {
            app.openProblems()
            app.fixOf("torcida").performClick()
        },
        confirm = { app.clickable(FIX_HOIST) },
        expected = { it.replace("  - [ ] torcida\n", "- [ ] torcida\n") },
    )

    @Test
    fun theCorrectionOfAHeadingChangesItsLineOnce() = assertWritesOnce(
        broken = true,
        open = {
            app.openProblems()
            app.fixOf("## 1.dic.mar").performClick()
        },
        confirm = { app.clickable(ACTION_FIX_HEADING) },
        expected = { it.replace("## 1.dic.mar\n", "## 01.Dic.Mar\n") },
    )

    @Test
    fun correctingEverythingChangesItsLinesOnce() = assertWritesOnce(
        broken = true,
        lines = 3 to 3,
        open = {
            app.openProblems()
            rule.onNodeWithTag(FORMAT_FIX_ALL_TAG).performClick()
        },
        confirm = { rule.onNodeWithTag(FIX_ALL_CONFIRM_TAG) },
        expected = {
            it.replace("\n - [ ] mal\n", "\n\t- [ ] mal\n").replace("  - [ ] torcida\n", "\t- [ ] torcida\n").replace("## 1.dic.mar\n", "## 01.Dic.Mar\n")
        },
    )

    // ---- The sections ----

    private fun titles(): List<Pair<String, Float>> = rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }
        .map { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } to node.positionInRoot.y }

    /** [go] changes to the section [to], whose list comes from below if it is [below] the one shown, and opens nothing. */
    private fun assertSlides(to: String, below: Boolean, go: () -> Unit) {
        class Frame(val titles: List<Pair<String, Float>>, val open: List<String>, val scrims: Int)
        val (from, rest) = titles().single()
        val wasOpen = app.seen(MORE_ENTRY_TAG) != null
        val frames = rule.eachFrame(change = go) {
            val open = rule.onAllNodes(Titled).fetchSemanticsNodes().map { it.config[SemanticsProperties.PaneTitle] }
            Frame(titles(), open, app.count(SHEET_SCRIM_TAG))
        }
        val both = frames.filter { it.titles.size == 2 }
        assertTrue("$from to $to: there are ${both.size} frames with both", both.size > 3)
        val way = if (below) 1 else -1
        assertTrue("$to comes from ${if (below) "below" else "above"}", both.any { frame -> frame.titles.any { (name, top) -> name == to && way * (top - rest) > 8f } })
        assertTrue("and $from goes the other way", both.any { frame -> frame.titles.any { (name, top) -> name == from && way * (rest - top) > 8f } })
        assertEquals("$to is there", listOf(to), titles().map { it.first })
        assertEquals("at its place", rest, titles().single().second, 0.5f)
        for (frame in frames) {
            assertTrue("$to: nothing opens: ${frame.open}", frame.open.all { wasOpen && it == DESCRIPTION_MORE })
            assertTrue("$to: there is no scrim but that of the menu", frame.scrims <= if (wasOpen) 1 else 0)
        }
        assertEquals("$to: nothing is open", 0, app.count(SHEET_SCRIM_TAG))
    }

    private fun segment(name: String) = rule.onNode(hasContentDescription(name) and hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG)))

    private fun assertSlidesFromMore(to: String) {
        segment(DESCRIPTION_MORE).performClick()
        rule.waitForIdle()
        assertSlides(to, below = true) { rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText(to)).performClick() }
    }

    @Test
    fun theSectionsOfOnePaneSlide() {
        app.launch(PaneLayout.ONE)
        assertSlides("Notas", below = true) { segment("Notas").performClick() }
        assertSlides("Terminadas", below = true) { segment("Terminadas").performClick() }
        assertSlides("Pendientes", below = false) { segment("Pendientes").performClick() }
        assertSlidesFromMore("Migradas")
        assertSlidesFromMore("Canceladas")
        app.set { app.viewModel.navigate(Screen.Home) }
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText(LABEL_SHOW_ALL))
        rule.waitForIdle()
        rule.onNodeWithText(LABEL_SHOW_ALL).performClick()
        rule.waitForIdle()
        assertEquals(Screen.Entries(ListScreen.TERMINADAS), app.viewModel.screen.value)
        assertEquals("nothing is open", 0, app.count(SHEET_SCRIM_TAG))
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun theSectionsOfTheSidebarSlide() {
        app.launch(PaneLayout.TWO)
        fun go(list: ListScreen): () -> Unit = { rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + list.name).performClick() }
        assertSlides("Terminadas", below = true, go(ListScreen.TERMINADAS))
        assertSlides("Migradas", below = true, go(ListScreen.MIGRADAS))
        assertSlides("Notas", below = true, go(ListScreen.NOTAS))
        assertSlides("Canceladas", below = false, go(ListScreen.CANCELADAS))
        assertSlides("Pendientes", below = false, go(ListScreen.PENDIENTES))
        assertEquals(1, app.count(NAV_PANE_TAG))
    }

    // ---- A read-only file ----

    @Test
    fun aReadOnlyFileOpensNothingItDidNot() {
        app.launch(PaneLayout.ONE, readOnly = true)
        assertTrue(app.viewModel.repositoryState.value is RepositoryState.ReadOnly)
        val bytes = app.file.readBytes()
        val plus = app.described(DESCRIPTION_ADD).fetchSemanticsNode().boundsInRoot.center
        fun opened() = rule.onAllNodes(Titled).fetchSemanticsNodes().map { it.config[SemanticsProperties.PaneTitle] }

        val taps = rule.eachFrame(change = { rule.onRoot().performTouchInput { click(plus) } }) { opened() + List(app.count(SHEET_SCRIM_TAG)) { "a scrim" } }
        assertEquals("the + does nothing", emptyList<String>(), taps.flatten())
        assertNull(app.viewModel.composer.value)

        app.described(DESCRIPTION_MORE).performClick()
        rule.waitForIdle()
        val more = app.described(DESCRIPTION_MORE).fetchSemanticsNode().boundsInRoot
        val closing = rule.eachFrame(change = { app.ritualRow().performClick() }) { rule.surfaceBounds(DESCRIPTION_MORE) to app.count(RITUAL_SCREEN_TAG) }
        assertEquals("the row of the ritual opens nothing", 0, closing.sumOf { it.second })
        assertBounds("it only closes the menu", more, closing.mapNotNull { it.first }.last(), tolerance = 2f)
        assertEquals(Screen.Home, app.viewModel.screen.value)
        assertEquals(emptyList<String>(), opened())
        assertArrayEquals("nothing is written", bytes, app.file.readBytes())
    }
}
