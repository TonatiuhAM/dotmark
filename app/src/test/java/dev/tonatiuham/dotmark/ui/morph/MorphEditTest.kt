package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.ExperimentalComposeRuntimeApi
import androidx.compose.runtime.RecomposeScope
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotMutableState
import androidx.compose.runtime.tooling.CompositionObserver
import androidx.compose.runtime.tooling.CompositionObserverHandle
import androidx.compose.runtime.tooling.CompositionRegistrationObserver
import androidx.compose.runtime.tooling.ObservableComposition
import androidx.compose.runtime.tooling.observe
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.findViewTreeCompositionContext
import dev.tonatiuham.dotmark.ui.composeView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassParams
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.glass.LocalGlassBackend
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.sheets.DELETE_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_ROW_TAG
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import java.io.File
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val OUTER_SCREEN = "w411dp-h891dp"
private const val INNER_SCREEN = "w933dp-h704dp"

/** The spoken titles of the edit panel: of an entry and of a malformed one. */
private const val EDIT = "Guardar cambios"
private const val FIX = "Corregir"

/**
 * The card of a task or note becomes the edit panel and goes back to being the card (spec 18 §3.3, MORPH-08..12), in the
 * real app over a real file, read frame by frame with the clock paused.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = OUTER_SCREEN)
class MorphEditTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel
    private val watcher = FakeFileWatcher()

    /** Glass with nothing behind it, so what is drawn under it can be told in a picture. */
    private object FlatGlass : GlassBackend {
        @Composable
        override fun rememberSource(): GlassSource = remember { GlassSource() }

        override fun Modifier.glassSource(source: GlassSource): Modifier = this

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier =
            clip(params.shape).background(Color.Green)
    }

    /** Opens the app on a journal with [lines] under today's heading; [restoration] can then recreate its composition. */
    private fun launch(
        vararg lines: String,
        layout: PaneLayout = PaneLayout.ONE,
        flatGlass: Boolean = false,
        restoration: StateRestorationTester? = null,
        showNotes: Boolean = true,
    ) {
        file = folder.newFile("bujo.md").also {
            it.writeText((listOf("# 2026", "", dayHeading(today)) + lines).joinToString("\n", postfix = "\n"))
        }
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking {
            preferences.setShowNotes(showNotes)
            repository.setActiveFile(file.absolutePath)
        }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        val app = @Composable {
            val backend = if (flatGlass) FlatGlass else LocalGlassBackend.current
            CompositionLocalProvider(LocalGlassBackend provides backend) { AppRoot(viewModel, paneLayout = layout) }
        }
        if (restoration == null) rule.setContent(app) else restoration.setContent(app)
        waitFor { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().size == 1 && isSettled() && viewModel.recentDone.value != null && repository.hasStarted(watcher) }
    }

    /** Polls [condition] in real time: the file and the projections are read on other threads. */
    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun show(screen: ListScreen) {
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(screen)) }
        rule.waitForIdle()
    }

    private val inTheList = hasAnyAncestor(hasTestTag(SHELL_LIST_TAG))

    /** The rows that say [text], in the order of the list. */
    private fun rowsOf(text: String) = rule.onAllNodes(inTheList and hasClickAction() and hasText(text))

    /** The whole card around the body of a row, and not only what takes its taps. */
    private fun cardOf(body: SemanticsNode): Rect =
        checkNotNull(body.layoutInfo.parentInfo).getModifierInfo().first().coordinates.let { Rect(it.positionInRoot(), it.size.toSize()) }

    private fun card(text: String, index: Int = 0): Rect {
        val found = rowsOf(text)
        waitFor { found.fetchSemanticsNodes().size > index }
        return cardOf(found[index].fetchSemanticsNode())
    }

    private fun tapCard(text: String, index: Int = 0) {
        rowsOf(text)[index].performClick()
    }

    /** A tap on the scrim, the upper one if there are two, clear of the panel at the bottom. */
    private fun tapScrim() {
        rule.onAllNodesWithTag(SHEET_SCRIM_TAG).onLast().performTouchInput {
            down(topCenter)
            up()
        }
    }

    private fun back() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private val isARow = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) and hasClickAction() and inTheList

    /** Every row of the list on the screen, and the list, with where they are. */
    private fun surroundings(): List<Pair<String, Rect>> =
        rule.onAllNodes(isARow).fetchSemanticsNodes()
            .map { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") to node.boundsInRoot } +
            ("the list" to tagged(SHELL_LIST_TAG))

    /** What is around the card whose bounds are [card]. */
    private fun around(card: Rect): List<Pair<String, Rect>> = surroundings().filterNot { (_, row) -> sameCard(row, card) }

    private fun sameCard(row: Rect, card: Rect): Boolean = row.top >= card.top - 1f && row.bottom <= card.bottom + 1f

    private class Frame(val panel: Rect?, val rows: List<Pair<String, Rect>>)

    private fun flight(title: String, change: () -> Unit): List<Frame> =
        rule.eachFrame(change = change) { Frame(rule.surfaceBounds(title), surroundings()) }

    /** Whether the write is done and what the list shows was read from it. */
    private fun isSettled(): Boolean {
        val loaded = viewModel.repositoryState.value as? RepositoryState.Loaded
        return !viewModel.busy.value && loaded != null && viewModel.current.value?.model === loaded.model
    }

    /** A [flight] in which the file is written: no frame goes by while other threads still have something to do. */
    private fun writingFlight(title: String, change: () -> Unit): List<Frame> {
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        change()
        val seen = List(60) {
            waitFor(::isSettled)
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            Frame(rule.surfaceBounds(title), surroundings())
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        return seen
    }

    private fun save() {
        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
    }

    /** Everything in [expected] is where it was in every one of [frames]. */
    private fun assertNothingMoves(expected: List<Pair<String, Rect>>, frames: List<Frame>) {
        assertTrue("something is around the card", expected.size > 1)
        frames.forEachIndexed { i, frame ->
            for ((name, bounds) in expected) {
                assertTrue(
                    "$name in frame $i is at $bounds, not ${frame.rows.filter { it.first == name }}",
                    frame.rows.any { it.first == name && sameBounds(it.second, bounds) },
                )
            }
        }
    }

    private fun assertOpensFrom(card: Rect, opening: List<Frame>, title: String): Rect {
        val rest = checkNotNull(rule.surfaceBounds(title)) { "the panel is not open" }
        val pane = tagged(CONTENT_PANE_TAG)
        val opened = opening.mapNotNull { it.panel }
        assertBounds("the first frame of the opening is the card", card, opened.first())
        assertBounds("the last frame of the opening is the panel", rest, opened.last())
        assertEquals("the panel is as wide as its pane", pane.width, rest.width, 1f)
        assertEquals("the panel starts where its pane does", pane.left, rest.left, 1f)
        assertEquals("the panel is docked at the bottom", pane.bottom, rest.bottom, 1f)
        return rest
    }

    private fun assertClosesTo(card: Rect, closing: List<Frame>, title: String) {
        val closed = closing.mapNotNull { it.panel }
        assertBounds("the last frame of the close is the card", card, closed.last(), tolerance = 2f)
        assertNull("the panel is gone", rule.surfaceBounds(title))
    }

    /** The [index]th card that says [text] becomes the panel titled [title] with [open] and comes back with [close]. */
    private fun assertTheCardBecomesThePanel(
        text: String,
        index: Int = 0,
        title: String = EDIT,
        open: () -> Unit = { tapCard(text, index) },
        close: () -> Unit = ::tapScrim,
    ) {
        val before = file.readText()
        val card = card(text, index)
        val around = around(card)

        val opening = flight(title, open)
        assertOpensFrom(card, opening, title)
        assertBounds("the card keeps its gap", card, card(text, index))
        val closing = flight(title, close)

        assertClosesTo(card, closing, title)
        assertBounds("the card is where it was", card, card(text, index))
        assertNothingMoves(around, opening + closing)
        assertNull("nothing is open", viewModel.editTarget.value)
        assertEquals("nothing was written", before, file.readText())
    }

    // ---- The card becomes the panel, and its gap stays ----

    private val journal = arrayOf(
        "- [ ] uno",
        "- [ ] \$CASA: \$OFICINA: doble",
        "- [ ] \$OFICINA: dos",
        "- una nota",
        "- otra nota",
        "- [x] hecha",
        "- [x] otra hecha",
        " - [ ] mal",
    )

    /**
     * The scopes of the composition that read, as it is, which card is open, from a tap on the card [text] until the panel
     * is open: a scope that reads it is composed again whenever it changes.
     */
    @OptIn(ExperimentalComposeRuntimeApi::class)
    private fun readersOfTheCardOnATapOn(text: String): Set<RecomposeScope> {
        val readers = mutableSetOf<RecomposeScope>()
        val observer = object : CompositionObserver {
            override fun onReadInScope(scope: RecomposeScope, value: Any) {
                // The state itself, not one derived from it, and only once it holds the card.
                val card = Snapshot.withoutReadObservation { (value as? SnapshotMutableState<*>)?.value }
                if (card is MorphCard) readers += scope
            }

            override fun onBeginComposition(composition: ObservableComposition) = Unit
            override fun onScopeEnter(scope: RecomposeScope) = Unit
            override fun onScopeExit(scope: RecomposeScope) = Unit
            override fun onEndComposition(composition: ObservableComposition) = Unit
            override fun onScopeInvalidated(scope: RecomposeScope, value: Any?) = Unit
            override fun onScopeDisposed(scope: RecomposeScope) = Unit
        }
        val handles = mutableListOf<CompositionObserverHandle>()
        // The test rule gives the view its own recomposer, as its parent context.
        val view = composeView(rule).parent as AbstractComposeView
        val parent = AbstractComposeView::class.java.getDeclaredField("parentContext").apply { isAccessible = true }.get(view)
        val recomposer = checkNotNull((parent ?: view.findViewTreeCompositionContext()) as? Recomposer) { "no recomposer" }
        val registration = recomposer.observe(object : CompositionRegistrationObserver {
            override fun onCompositionRegistered(composition: ObservableComposition) {
                handles += composition.setObserver(observer)
            }

            override fun onCompositionUnregistered(composition: ObservableComposition) = Unit
        })
        tapCard(text)
        rule.waitForIdle()
        registration.dispose()
        handles.forEach { it.dispose() }
        assertNotNull("the panel is open", viewModel.editTarget.value)
        return readers
    }

    /** A tap on a card composes again its own row and not every row of the list on the screen (review IN-02). */
    @Test
    // Tall enough for eight rows under the circles' room (ADR-247), the Pendientes header and the gaps of the cards (ADR-248).
    @Config(qualifiers = "w411dp-h1000dp")
    fun aTapOnACardDoesNotComposeTheOtherRowsAgain() {
        launch(*(1..12).map { "- [ ] tarea $it" }.toTypedArray())
        val rows = rule.onAllNodes(isARow).fetchSemanticsNodes().size
        assertTrue("many rows are on the screen: $rows", rows >= 8)
        val readers = readersOfTheCardOnATapOn("tarea 3")
        assertTrue("${readers.size} scopes read the card as it is, of $rows rows", readers.size <= 2)
    }

    @Test
    // Tall enough for the whole home with no row cut by the window's bottom edge (ADR-249 (a) moved the rows up).
    @Config(qualifiers = "w411dp-h1300dp")
    fun theCardOfATaskBecomesThePanelAndComesBack() {
        launch(*journal)
        assertTheCardBecomesThePanel("dos")
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theCardOfATaskBecomesThePanelAndComesBackOnTwoPanes() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres", layout = PaneLayout.TWO)
        assertTheCardBecomesThePanel("dos", close = ::back)
    }

    @Test
    fun theCardOfANoteBecomesThePanelAndComesBack() {
        launch(*journal)
        show(ListScreen.NOTAS)
        assertTheCardBecomesThePanel("una nota")
    }

    @Test
    // Tall enough for the recent block to be in sight under the circles' room (ADR-247) and the block headers (ADR-248)
    // without a scroll.
    @Config(qualifiers = "w411dp-h1300dp")
    fun theCardOfADoneTaskInTheRecentBlockBecomesThePanel() {
        launch(*journal)
        assertTheCardBecomesThePanel("hecha", close = ::back)
    }

    @Test
    fun aTaskInTwoGroupsOpensFromTheOneThatWasTapped() {
        launch(*journal)
        rule.runOnUiThread { viewModel.applyView(TagFilter(), grouped = true) }
        waitFor { rowsOf("doble").fetchSemanticsNodes().size == 2 }
        assertNotEquals("they are two cards", card("doble", 0).top, card("doble", 1).top)
        assertTheCardBecomesThePanel("doble", index = 1)
        assertTheCardBecomesThePanel("doble", index = 0)
    }

    @Test
    // Tall enough for the whole home with no row cut by the window's bottom edge (ADR-249 (a) moved the rows up).
    @Config(qualifiers = "w411dp-h1300dp")
    fun corregirOpensThePanelFromTheWholeCardWithTheFixes() {
        launch(*journal)
        assertTheCardBecomesThePanel(
            "mal",
            title = FIX,
            open = { rule.onNode(inTheList and hasText(FIX) and hasClickAction()).performClick() },
            close = {
                rule.onNodeWithText("Pasar a nivel superior").assertExists()
                tapScrim()
            },
        )
    }

    @Test
    // Tall enough for the whole home with no row cut by the window's bottom edge (ADR-249 (a) moved the rows up).
    @Config(qualifiers = "w411dp-h1300dp")
    fun savingWithNothingChangedGoesBackToTheCard() {
        launch(*journal)
        val before = file.readText()
        val card = card("dos")
        val around = around(card)
        val opening = flight(EDIT) { tapCard("dos") }
        val closing = writingFlight(EDIT) { save() }
        assertClosesTo(card, closing, EDIT)
        assertBounds("the card is where it was", card, card("dos"))
        assertNothingMoves(around, opening + closing)
        assertEquals("nothing was written", before, file.readText())
    }

    @Test
    fun onlyTheCardThatWasTappedIsEverAnOrigin() {
        launch(*journal)
        fun modifiers() = rule.onAllNodes(isARow).fetchSemanticsNodes().associate { node ->
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") to
                checkNotNull(node.layoutInfo.parentInfo).getModifierInfo().size
        }
        val plain = modifiers()

        tapCard("dos")
        rule.waitForIdle()
        val open = modifiers()

        val changed = open.filter { (row, count) -> plain.getValue(row) != count }.keys
        assertEquals("only the card tapped has anything more", listOf("dos"), changed.map { it.substringBefore(" ") })
        tapScrim()
        rule.waitForIdle()
        tapCard("uno")
        rule.waitForIdle()
        assertEquals("and only the last one", listOf("uno"), modifiers().filter { (row, n) -> plain.getValue(row) != n }.keys.map { it.substringBefore(" ") })
    }

    @Test
    fun theCircleAndTheSwipeOpenNothing() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        val original = file.readBytes()
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { !file.readBytes().contentEquals(original) }
        val marked = file.readBytes()
        val mark = ByteDiff.diff(original, marked)
        assertEquals("- [x] uno\n", ByteDiff.lines(marked)[mark.added.single()])
        waitFor { !viewModel.busy.value && rowsOf("dos").fetchSemanticsNodes().size == 1 }
        assertNull("the circle opens nothing", viewModel.editTarget.value)

        val list = tagged(SHELL_LIST_TAG)
        val y = card("dos").center.y - list.top
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput {
            swipe(Offset(width * 0.2f, y), Offset(width * 0.8f, y), durationMillis = 300)
        }
        waitFor { !file.readBytes().contentEquals(marked) }
        assertTrue("the swipe migrates", "- [>] dos" in file.readLines())
        assertNull("and opens nothing", viewModel.editTarget.value)
        assertNull(rule.surfaceBounds(EDIT))
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun thePanelSitsOnTheKeyboardInItsPane() {
        launch(*journal, layout = PaneLayout.TWO)
        tapCard("dos")
        rule.waitForIdle()
        val pane = tagged(CONTENT_PANE_TAG)
        assertTrue("the pane is not the window", pane.left > 0f)
        val rest = checkNotNull(rule.surfaceBounds(EDIT))

        val keyboard = 200
        rule.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(rule.activity.window.decorView, insets)
        }
        rule.waitForIdle()

        val lifted = checkNotNull(rule.surfaceBounds(EDIT))
        assertEquals("on the keyboard", rest.bottom - keyboard, lifted.bottom, 1f)
        assertEquals("in its pane", pane.left, lifted.left, 1f)
        assertEquals("as wide as it", pane.width, lifted.width, 1f)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theCardIsNotDrawnWhileItsPanelIsOpen() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres", flatGlass = true)
        val card = card("uno")
        val list = tagged(SHELL_LIST_TAG)
        val other = card("dos")
        fun at(x: Float, y: Float): Color = Color(windowPixels(rule.activity).getPixel(x.toInt(), y.toInt()))
        fun inside(of: Rect): Color = at(of.left + 4f, of.center.y)
        fun behind(of: Rect): Color = at(list.left + 4f, of.center.y)
        assertNotEquals("a card can be told from what is behind it", behind(card), inside(card))

        tapCard("uno")
        rule.waitForIdle()

        assertEquals("its place shows what is behind it", behind(card), inside(card))
        assertNotEquals("the others are drawn", behind(other), inside(other))
        assertNotNull(rule.onNodeWithTag(EDIT_TEXT_TAG).fetchSemanticsNode())
        tapScrim()
        rule.waitForIdle()
        assertNotEquals("it is drawn again", behind(card), inside(card))
    }

    // ---- The text and the tags travel ----

    /** Where it is, with what the panel clips of it: what travels is drawn over the panel and not inside. */
    private fun SemanticsNode.whole(): Rect = Rect(positionInRoot, size.toSize())

    /** The text of a row or the chip of one of its tags, and not the row. */
    private fun inCard(text: String): Rect? =
        rule.onAllNodes(hasText(text) and inTheList, useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.whole()

    /** The text on its way between a card and its panel. */
    private fun travelling(): Rect? =
        rule.onAllNodesWithTag("morphText", useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.whole()

    private fun inPanel(text: String): Rect? =
        rule.onAllNodes(hasText(text) and !inTheList, useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.whole()

    /** Where [element] is in each frame that shows the panel titled [title]. */
    private fun path(title: String = EDIT, element: () -> Rect?, change: () -> Unit): List<Rect> =
        rule.eachFrame(change = change) { rule.surfaceBounds(title)?.let { element() } }.filterNotNull()

    /** [path] goes from [from] to [to] with no jump: between the two but for the bounce, and never far from the frame before. */
    private fun assertTravels(what: String, from: Offset, to: Offset, path: List<Rect>) {
        val travel = (to - from).getDistance()
        assertTrue("$what goes somewhere", travel > 20f)
        val near = travel * 0.03f
        path.forEachIndexed { i, at ->
            val x = minOf(from.x, to.x) - near - 1f..maxOf(from.x, to.x) + near + 1f
            val y = minOf(from.y, to.y) - near - 1f..maxOf(from.y, to.y) + near + 1f
            assertTrue("$what is at $at in frame $i, between $from and $to", at.left in x && at.top in y)
        }
        path.zipWithNext().forEachIndexed { i, (a, b) ->
            assertTrue("$what jumps after frame $i, from $a to $b", (a.topLeft - b.topLeft).getDistance() < travel * 0.3f)
        }
    }

    /** Where the text of the edit field is: inside it, at the padding of a field. */
    private fun textInField(): Offset = tagged(EDIT_TEXT_TAG).topLeft + Offset(16f, 16f)

    private fun assertAt(what: String, expected: Offset, actual: Offset, tolerance: Float) =
        assertTrue("$what: at $actual, not $expected", (actual - expected).getDistance() <= tolerance)

    @Test
    fun theTextTravelsToThePanelAndBack() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        val from = checkNotNull(inCard("uno"))
        assertNull("no text travels at rest", travelling())

        val out = path(element = ::travelling) { tapCard("uno") }
        val to = textInField()
        assertBounds("it leaves from the card", from, out.first())
        assertAt("it lands in the field", to, out.last().topLeft, 1.5f)
        assertTravels("the text", from.topLeft, to, out)
        assertNull("it has arrived", travelling())

        val back = path(element = { inCard("uno") }) { tapScrim() }.dropWhile { sameBounds(it, from) }
        assertAt("it leaves from the field", to, back.first().topLeft, (to - from.topLeft).getDistance() * 0.1f)
        assertAt("it lands on the card", from.topLeft, back.last().topLeft, 2f)
        assertTravels("the text back", to, from.topLeft, back)
        assertBounds("it is where it was", from, checkNotNull(inCard("uno")))
    }

    @Test
    fun theTagsOfTheEntryTravelToThePanelAndBack() {
        launch("- [ ] \$CASA: \$OFICINA: uno", "- [ ] dos")
        for (tag in listOf("CASA", "OFICINA")) {
            val from = checkNotNull(inCard(tag))
            val out = path(element = { inPanel(tag) }) { tapCard("uno") }
            val to = checkNotNull(inPanel(tag))
            assertBounds("$tag leaves from the card", from, out.first())
            assertBounds("$tag lands in the panel", to, out.last())
            assertTravels(tag, from.topLeft, to.topLeft, out)

            val back = path(element = { inCard(tag) }) { tapScrim() }.dropWhile { sameBounds(it, from) }
            assertAt("$tag lands on the card", from.topLeft, back.last().topLeft, 2f)
            assertTravels("$tag back", to.topLeft, from.topLeft, back)
        }
    }

    @Test
    fun theTextOfAMalformedEntryTravelsToo() {
        launch("- [ ] uno", " - [ ] mal")
        val from = checkNotNull(inCard("mal"))
        val out = path(FIX, { inPanel("mal") }) { tapCard("mal") }
        val to = checkNotNull(inPanel("mal"))
        assertAt("it leaves from the card", from.topLeft, out.first().topLeft, 1f)
        assertAt("it lands in the panel", to.topLeft, out.last().topLeft, 1f)
        assertTravels("the text", from.topLeft, to.topLeft, out)
    }

    /** One frame with the panel, and its picture. */
    private class Shot(val panel: Rect, private val pixels: Bitmap) {
        fun at(x: Int, y: Int): Color = Color(pixels.getPixel(x.coerceIn(0, pixels.width - 1), y.coerceIn(0, pixels.height - 1)))

        /** Every place of [area] where [test] is true of the colour. */
        fun where(area: Rect, test: (Color) -> Boolean): List<Offset> = buildList {
            for (y in area.top.toInt() until area.bottom.toInt()) for (x in area.left.toInt() until area.right.toInt()) {
                if (y in 0 until pixels.height && x in 0 until pixels.width && test(at(x, y))) add(Offset(x.toFloat(), y.toFloat()))
            }
        }

        /** How much something in [area] stands out from what is around it. */
        fun contrast(area: Rect): Float {
            val ground = at(area.left.toInt(), area.top.toInt())
            return where(area) { true }.maxOf { p -> far(at(p.x.toInt(), p.y.toInt()), ground) }
        }
    }

    private fun shots(change: () -> Unit): List<Shot> =
        rule.eachFrame(frames = 40, change = change) { rule.surfaceBounds(EDIT)?.let { Shot(it, windowPixels(rule.activity)) } }.filterNotNull()

    /** How far [shot] is from the [card] (0) to the panel at [rest] (1). */
    private fun progress(shot: Shot, card: Rect, rest: Rect): Float = (shot.panel.height - card.height) / (rest.height - card.height)

    private fun box(points: List<Offset>): Rect = Rect(points.minOf { it.x }, points.minOf { it.y }, points.maxOf { it.x }, points.maxOf { it.y })

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theTextIsDrawnOnceInEveryFrame() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres", flatGlass = true)
        val ink = dotmarkColors(dark = true, accent = Accent.MAUVE).textPrimary
        val card = card("uno")
        val opening = shots { tapCard("uno") }
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        fun drawn(shot: Shot, area: Rect): Rect? = shot.where(area) { far(it, ink) < 0.06f }.takeIf { it.isNotEmpty() }?.let(::box)

        val early = opening.filter { progress(it, card, rest) < 0.45f }
        assertTrue("${early.size} frames", early.size > 3)
        val size = checkNotNull(drawn(early.first(), early.first().panel)) { "the text is not in the first frame" }
        early.forEachIndexed { i, shot ->
            val text = checkNotNull(drawn(shot, shot.panel)) { "the text is not drawn in frame $i" }
            assertTrue("it is drawn once in frame $i, as $text like $size", text.width <= size.width + 2f && text.height <= size.height + 2f)
        }
        // It lands where the field's own text is.
        val field = Rect(textInField(), Size(60f, 24f)).inflate(4f)
        val flying = checkNotNull(drawn(opening.first { sameBounds(it.panel, rest, 0.5f) }, field)) { "the text does not land" }
        assertBounds("the text of the field", checkNotNull(drawn(opening.last(), field)), flying, tolerance = 1.5f)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theCircleAndTheDateFadeInTheFlight() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres", flatGlass = true)
        val card = card("uno")
        val date = rule.onAllNodes(hasText("02.Dic.Mie") and inTheList, useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot
        // Right of the text, which travels over the rest of the date.
        val dateEnd = Rect(checkNotNull(inCard("uno")).right + 4f, date.top, date.right, date.bottom)
        val circle = Rect(card.left + 8f, card.top + 8f, card.left + 40f, card.top + 40f)
        fun parts(shot: Shot): List<Float> = listOf(circle, dateEnd).map { shot.contrast(it.translate(shot.panel.topLeft - card.topLeft)) }

        val opening = shots { tapCard("uno") }
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        val closing = shots { tapScrim() }

        val first = parts(opening.first())
        assertTrue("both are there in the first frame: $first", first.all { it > 0.15f })
        for ((way, flight) in listOf("opening" to opening, "closing" to closing.asReversed())) {
            val early = flight.filter { progress(it, card, rest) < 0.5f }
            for (part in 0..1) {
                val left = early.map { parts(it)[part] }
                left.zipWithNext().forEachIndexed { i, (a, b) -> assertTrue("$way: part $part comes back after frame $i: $left", b <= a + 0.03f) }
                assertTrue("$way: part $part is all there at the card: $left", left.first() > first[part] * 0.8f)
                assertTrue("$way: part $part goes little by little: $left", left.any { it > 0.04f && it < first[part] - 0.04f })
                assertTrue("$way: part $part is about gone half way: $left", left.last() < first[part] * 0.4f)
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun aTagOfTheParentFadesWithTheCardAndDoesNotTravel() {
        launch("- [ ] \$CASA: padre", "\t- [ ] hijo", flatGlass = true)
        val card = card("hijo")
        val chips = rule.onAllNodes(hasText("CASA") and inTheList, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("the card of the child shows the tag of its parent", 2, chips.size)
        val chip = chips[1].boundsInRoot
        val fill = dotmarkColors(dark = true, accent = tagAccent("CASA")).accent

        val opening = shots { tapCard("hijo") }

        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        fun whole(shot: Shot): Int = shot.where(shot.panel) { far(it, fill) < 0.03f }.size
        assertTrue("it is whole in the first frame", whole(opening.first()) > 100)
        opening.filter { progress(it, card, rest) > 0.5f }.forEachIndexed { i, shot ->
            assertEquals("none of it is left in frame $i", 0, whole(shot))
        }
        val early = opening.first { progress(it, card, rest) in 0.05f..0.4f }
        val place = chip.translate(early.panel.topLeft - card.topLeft)
        assertTrue("it stays in its place in the card", early.contrast(place.inflate(2f)) > 0.1f)
    }

    // ---- The tags that cannot be seen in the row of the panel do not travel (criterion 30) ----

    /** Eight tags, more than the row of the panel shows, that fit on one line of the card: their names are short. */
    private val many = List(8) { "ET" + ('A' + it) }
    private val withMany = "- [ ] " + many.joinToString("") { "\$$it: " } + "uno"

    /** The tags whose pills are whole in the visible part of the row. */
    private fun inSight(tags: List<String> = many): List<String> {
        val row = rule.onNodeWithTag(TAG_ROW_TAG).fetchSemanticsNode().boundsInRoot
        return tags.filter { tag -> pillOf(tag)?.let { it.left >= row.left - 0.5f && it.right <= row.right + 0.5f } == true }
    }

    /** The whole of the pill [tag], with what the row clips of it, or null if it is not laid out. */
    private fun pillOf(tag: String): Rect? =
        rule.onAllNodes(hasText(tag) and hasAnyAncestor(hasTestTag(TAG_ROW_TAG)) and hasClickAction()).fetchSemanticsNodes()
            .firstOrNull { it.layoutInfo.isPlaced }?.whole()

    /** Where the panel is in a frame, and where each tag is in the card and in the panel. */
    private class TagFrame(val panel: Rect, val inCard: Map<String, Rect>, val inPanel: Map<String, Rect>)

    private fun tagFlight(tags: List<String>, change: () -> Unit): List<TagFrame> = rule.eachFrame(change = change) {
        rule.surfaceBounds(EDIT)?.let { panel ->
            fun found(where: (String) -> Rect?) = tags.mapNotNull { tag -> where(tag)?.let { tag to it } }.toMap()
            TagFrame(panel, found(::inCard), found(::inPanel))
        }
    }.filterNotNull()

    /** In every frame of [flight] the chip of each of [tags] is where it was in the [card] that flies, and goes nowhere. */
    private fun assertStayInTheCard(tags: List<String>, card: Rect, chips: Map<String, Rect>, flight: List<TagFrame>) {
        for (tag in tags) {
            val place = chips.getValue(tag).topLeft - card.topLeft
            flight.forEachIndexed { i, frame ->
                val at = frame.inCard[tag] ?: return@forEachIndexed
                val here = at.topLeft - frame.panel.topLeft
                val there = chips.getValue(tag).topLeft
                assertTrue("$tag flies in frame $i: at $here of the card, not $place", (here - place).getDistance() < 2f || (at.topLeft - there).getDistance() < 2f)
            }
        }
    }

    /** In every frame of [flight] the pill of each of [tags], if there is one, is in its place in the panel, which is at [rest]. */
    private fun assertStayInThePanel(tags: List<String>, pills: Map<String, Rect>, flight: List<TagFrame>) {
        for (tag in tags) {
            val place = pills[tag] ?: continue
            flight.forEachIndexed { i, frame ->
                val at = frame.inPanel[tag] ?: return@forEachIndexed
                assertEquals("$tag flies in frame $i: at $at, not $place", place.left, at.left - frame.panel.left, 1.5f)
            }
        }
    }

    private fun assertFly(tags: List<String>, from: (TagFrame) -> Map<String, Rect>, start: Map<String, Rect>, end: Map<String, Rect>, flight: List<TagFrame>) {
        for (tag in tags) {
            val path = flight.mapNotNull { from(it)[tag] }.dropWhile { (it.topLeft - start.getValue(tag).topLeft).getDistance() > 0f && it.topLeft == end.getValue(tag).topLeft }
            assertAt("$tag lands", end.getValue(tag).topLeft, path.last().topLeft, 2f)
            assertTravels(tag, start.getValue(tag).topLeft, end.getValue(tag).topLeft, path)
        }
    }

    private fun chips(tags: List<String>) = tags.associateWith { checkNotNull(inCard(it)) { "$it is not in the card" } }

    private fun pills(tags: List<String>) = tags.mapNotNull { tag -> inPanel(tag)?.let { tag to it } }.toMap()

    @Test
    fun onlyTheTagsWhosePillsCanBeSeenTravelToThePanelAndBack() {
        launch(withMany, "- [ ] dos")
        val card = card("uno")
        val chips = chips(many)

        val out = tagFlight(many) { tapCard("uno") }

        val seen = inSight()
        val others = many - seen.toSet()
        assertTrue("some fit and some do not: $seen", seen.size > 2 && others.size > 1)
        val pills = pills(many)
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        val inPlace = pills.mapValues { it.value.translate(-rest.left, -rest.top) }
        assertFly(seen, { it.inPanel }, chips, pills, out)
        assertStayInTheCard(others, card, chips, out)
        assertStayInThePanel(others, inPlace, out)

        val back = tagFlight(many) { tapScrim() }
        assertFly(seen, { it.inCard }, pills, chips, back)
        assertStayInTheCard(others, card, chips, back)
        assertStayInThePanel(others, inPlace, back)
        assertEquals("they are where they were", chips, chips(many))
    }

    @Test
    fun theTagsThatTravelBackAreThoseInSightInTheRowAsItWasScrolled() {
        launch(withMany, "- [ ] dos")
        val card = card("uno")
        val chips = chips(many)
        tapCard("uno")
        rule.waitForIdle()
        val atFirst = inSight()
        rule.onNodeWithTag(TAG_ROW_TAG).performScrollToIndex(many.lastIndex)
        rule.waitForIdle()
        val seen = inSight()
        assertTrue("the first is out of sight and the last is in it: $seen", many.last() in seen && many.first() !in seen && many.first() in atFirst)
        val pills = pills(many)

        val back = tagFlight(many) { tapScrim() }

        assertFly(seen, { it.inCard }, pills, chips, back)
        assertStayInTheCard(many - seen.toSet(), card, chips, back)
    }

    @Test
    fun aTagThatIsAddedOrRemovedAndSavedComesFromItsPillOrOnlyFades() {
        launch("- [ ] \$CASA: \$VIEJA: uno", "- [ ] \$NUEVA: dos", "- [ ] \$VIEJA: tres")
        val before = file.readBytes()
        tapCard("uno")
        rule.waitForIdle()
        rule.onNode(hasText("VIEJA") and hasClickAction() and !inTheList).performClick()
        rule.onNode(hasText("NUEVA") and hasClickAction() and !inTheList).performClick()
        rule.waitForIdle()
        val tags = listOf("CASA", "NUEVA", "VIEJA")
        val pills = pills(tags)
        val rest = checkNotNull(rule.surfaceBounds(EDIT))

        rule.mainClock.autoAdvance = false
        save()
        val back = List(60) {
            waitFor(::isSettled)
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            rule.surfaceBounds(EDIT)?.let { panel ->
                TagFrame(panel, tags.mapNotNull { tag -> inCardOf("uno", tag)?.let { tag to it } }.toMap(), pills(tags))
            }
        }.filterNotNull()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertChanged(before, listOf("- [ ] \$CASA: \$VIEJA: uno"), listOf("- [ ] \$CASA: \$NUEVA: uno"))
        val chips = listOf("CASA", "NUEVA").associateWith { checkNotNull(inCardOf("uno", it)) }
        val moving = back.filter { it.panel.height < rest.height - 1f }
        assertTrue("it goes back to the card", moving.size > 5)
        for (tag in chips.keys) {
            val path = moving.mapNotNull { it.inCard[tag] }
            assertAt("$tag comes from its pill", pills.getValue(tag).topLeft, path.first().topLeft, (pills.getValue(tag).topLeft - chips.getValue(tag).topLeft).getDistance() * 0.2f)
            assertTravels(tag, pills.getValue(tag).topLeft, chips.getValue(tag).topLeft, path)
        }
        assertNull("the one that was removed is not in the card", inCardOf("uno", "VIEJA"))
        assertStayInThePanel(listOf("VIEJA"), pills.mapValues { it.value.translate(-rest.left, -rest.top) }, back)
    }

    /** The chip of [tag] in the card that says [text]. */
    private fun inCardOf(text: String, tag: String): Rect? {
        val card = rowsOf(text).fetchSemanticsNodes().firstOrNull() ?: return null
        return rule.onAllNodes(hasText(tag) and inTheList, useUnmergedTree = true).fetchSemanticsNodes()
            .firstOrNull { node -> generateSequence(node) { it.parent }.any { it.id == card.id } }?.whole()
    }

    @Test
    fun withReduceMotionNoTagTravels() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launch("- [ ] \$CASA: \$OFICINA: uno", "- [ ] dos")
        val tags = listOf("CASA", "OFICINA")
        val chips = chips(tags)

        val out = tagFlight(tags) { tapCard("uno") }
        val pills = pills(tags)
        val back = tagFlight(tags) { tapScrim() }

        assertTrue("it opens and closes", out.isNotEmpty() && back.isNotEmpty())
        for (frame in out + back) {
            assertEquals("the chips stay in the card", chips, frame.inCard)
            assertEquals("the pills stay in the panel", pills, frame.inPanel)
        }
    }

    /** How much the "×" at the right of the name [at] stands out in [shot]: what is between the name and the end of a chip. */
    private fun Shot.cross(at: Rect): Float = contrast(Rect(at.right + 2f, at.center.y - 4f, at.right + 22f, at.center.y + 4f))

    /** No "×" at all: the only room a chip has at the right of its name is empty. */
    private fun Shot.noCross(at: Rect): Boolean = contrast(Rect(at.right + 2f, at.center.y - 4f, at.right + 6f, at.center.y + 4f)) < 0.05f

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theSignOfAPillGoesAndComesWithTheContentOfThePanel() {
        launch("- [ ] \$CASA: uno", "- [ ] dos", flatGlass = true)
        val card = card("uno")
        val chip = checkNotNull(inCard("CASA"))
        val plain = windowPixels(rule.activity)

        fun flight(where: () -> Rect?, change: () -> Unit): List<Pair<Shot, Rect>> = rule.eachFrame(frames = 40, change = change) {
            val panel = rule.surfaceBounds(EDIT)
            val at = where()
            if (panel != null && at != null) Shot(panel, windowPixels(rule.activity)) to at else null
        }.filterNotNull()

        val opening = flight({ inPanel("CASA") }) { tapCard("uno") }
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        val closing = flight({ inCard("CASA") }) { tapScrim() }.dropWhile { (_, at) -> sameBounds(at, chip) }

        assertTrue("it is there in the open panel", opening.last().let { (shot, at) -> shot.cross(at) } > 0.3f)
        val (first, at) = opening.first()
        assertBounds("the name leaves from that of the chip", chip, at)
        // All of the chip but its corners, which show what is behind.
        first.where(chip.inflate(3f)) { true }.forEach { p ->
            val was = Color(plain.getPixel(p.x.toInt(), p.y.toInt()))
            assertTrue("the first frame is the chip at $p: ${first.at(p.x.toInt(), p.y.toInt())}, $was", far(first.at(p.x.toInt(), p.y.toInt()), was) < 0.03f)
        }
        assertTrue("it is there when it leaves the panel", closing.first().let { (shot, name) -> shot.cross(name) } > 0.3f)
        for ((way, flight) in listOf("opening" to opening, "closing" to closing)) {
            val early = flight.filter { (shot, _) -> progress(shot, card, rest) in 0f..0.45f }
            assertTrue("$way: ${early.size} frames", early.size > 3)
            early.forEachIndexed { i, (shot, name) -> assertTrue("$way: it is seen in frame $i of ${early.size}", shot.noCross(name)) }
        }
        val fading = closing.filter { (shot, _) -> progress(shot, card, rest) > 0.75f }.map { (shot, name) -> shot.cross(name) }
        assertTrue("it goes little by little: $fading", fading.any { it > 0.04f && it < fading.first() - 0.04f })
    }

    // ---- Closing after a change, and a card that is gone ----

    private fun type(text: String) {
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement(text)
        rule.waitForIdle()
    }

    private fun tapInPanel(text: String) {
        rule.onNode(hasText(text) and hasClickAction() and !inTheList).performClick()
    }

    private fun askToDelete() {
        tapInPanel("Borrar")
        rule.waitForIdle()
    }

    private fun confirmDelete() {
        rule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()
    }

    /** The lines of the file now, in place of [before]: those that went and those that came. */
    private fun assertChanged(before: ByteArray, removed: List<String>, added: List<String>) {
        val after = file.readBytes()
        val diff = ByteDiff.diff(before, after)
        assertEquals("what goes", removed, diff.removed.map { ByteDiff.lines(before)[it].trimEnd('\n') })
        assertEquals("what comes", added, diff.added.map { ByteDiff.lines(after)[it].trimEnd('\n') })
    }

    private fun List<Pair<String, Rect>>.count(row: String): Int = count { (name, _) -> name.startsWith(row) }

    /** With the panel of the row that says [row] open, [leave] takes it out of the list. */
    private fun assertFadesAndThenTheRowLeaves(row: String, title: String = EDIT, leave: () -> Unit) {
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(title))
        val before = surroundings()
        assertEquals("the row is in the list", 1, before.count(row))

        val frames = writingFlight(title, leave)

        val closing = frames.filter { it.panel != null }
        closing.forEachIndexed { i, frame ->
            val panel = checkNotNull(frame.panel)
            assertTrue("the panel fades where it is in frame $i, at $panel", panel.width >= rest.width * 0.9f && rest.inflate(2f).contains(panel.center))
        }
        assertTrue("with a short scale", checkNotNull(closing.last().panel).width < rest.width - 4f)
        assertNothingMoves(before, closing)
        frames.forEachIndexed { i, frame -> assertTrue("the row is twice in frame $i", frame.rows.count(row) <= 1) }
        assertTrue("the row is still there when the panel is gone", frames.first { it.panel == null && it !== frames.first() }.rows.count(row) == 1)
        waitFor { surroundings().count(row) == 0 }
        assertNull("nothing is open", viewModel.editTarget.value)
    }

    @Test
    fun savingANewTextGoesBackToTheSameCard() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        val before = file.readBytes()
        val card = card("dos")
        val around = around(card)
        tapCard("dos")
        type("otra cosa")

        val closing = writingFlight(EDIT) { save() }

        assertClosesTo(card, closing, EDIT)
        assertBounds("it shows the new text", card, card("otra cosa"))
        assertEquals("the old one is gone", 0, rowsOf("dos").fetchSemanticsNodes().size)
        assertNothingMoves(around, closing)
        assertChanged(before, listOf("- [ ] dos"), listOf("- [ ] otra cosa"))
    }

    @Test
    fun savingANewTextInAGroupGoesBackToTheCardOfThatGroup() {
        launch(*journal)
        val before = file.readBytes()
        rule.runOnUiThread { viewModel.applyView(TagFilter(), grouped = true) }
        waitFor { rowsOf("doble").fetchSemanticsNodes().size == 2 }
        val card = card("doble", 1)
        tapCard("doble", 1)
        type("otra cosa")

        val closing = writingFlight(EDIT) { save() }

        assertClosesTo(card, closing, EDIT)
        assertBounds("it shows the new text", card, card("otra cosa", 1))
        assertChanged(before, listOf("- [ ] \$CASA: \$OFICINA: doble"), listOf("- [ ] \$CASA: \$OFICINA: otra cosa"))
    }

    @Test
    fun ofSeveralIdenticalLinesItGoesBackToTheOneThatWasTapped() {
        launch("- [ ] igual", "- [ ] igual", "- [ ] igual", "- [ ] uno")
        val before = file.readBytes()
        val card = card("igual", 1)
        assertTheCardBecomesThePanel("igual", index = 1)

        tapCard("igual", 1)
        type("ya no")
        val closing = writingFlight(EDIT) { save() }

        assertClosesTo(card, closing, EDIT)
        assertBounds("it is the one in the middle", card, card("ya no"))
        assertEquals("- [ ] ya no", file.readLines()[4])
        assertChanged(before, listOf("- [ ] igual"), listOf("- [ ] ya no"))
    }

    @Test
    fun aNoteTurnedIntoATaskFadesAndThenLeavesNotas() {
        launch("- una nota", "- otra nota", "- la tercera")
        val before = file.readBytes()
        show(ListScreen.NOTAS)
        card("una nota")
        tapCard("una nota")
        assertFadesAndThenTheRowLeaves("una nota") { tapInPanel("Convertir en tarea") }
        assertChanged(before, listOf("- una nota"), listOf("- [ ] una nota"))
    }

    @Test
    fun aTaskTurnedIntoANoteGoesBackToItsCardWhereNotesAreShown() {
        launch("- [ ] uno", "- [ ] dos", "\t- [ ] hija", "- [ ] tres")
        val before = file.readBytes()
        fun circles() = rule.onAllNodesWithContentDescription("Marcar como hecha").fetchSemanticsNodes().size
        val card = card("dos")
        assertEquals(4, circles())
        tapCard("dos")

        val closing = writingFlight(EDIT) { tapInPanel("Convertir en nota") }

        assertClosesTo(card("dos"), closing, EDIT)
        // A first-level note with a pending task under it stays in the Pendientes block (spec 05 section 3.1.1, ADR-249 (b)).
        assertEquals("it starts where the task did", card.topLeft, card("dos").topLeft)
        assertEquals("it is a note now", 3, circles())
        assertChanged(before, listOf("- [ ] dos"), listOf("- dos"))
        assertNull("nothing is open", viewModel.editTarget.value)
    }

    @Test
    fun aTaskTurnedIntoANoteFadesAndThenLeavesWhereNotesAreNotShown() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres", showNotes = false)
        val before = file.readBytes()
        tapCard("dos")
        assertFadesAndThenTheRowLeaves("dos") { tapInPanel("Convertir en nota") }
        assertChanged(before, listOf("- [ ] dos"), listOf("- dos"))
    }

    @Test
    fun aDeletedEntryFadesAndThenLeaves() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        val before = file.readBytes()
        tapCard("dos")
        askToDelete()
        assertFadesAndThenTheRowLeaves("dos") { confirmDelete() }
        assertChanged(before, listOf("- [ ] dos"), emptyList())
    }

    /** The lines left are the same as if any other of them had gone: the one that was open is the one that leaves. */
    @Test
    fun oneOfSeveralIdenticalEntriesFadesWhenItIsDeleted() {
        launch("- [ ] igual", "- [ ] igual", "- [ ] uno")
        tapCard("igual", 0)
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        askToDelete()
        val closing = writingFlight(EDIT) { confirmDelete() }.mapNotNull { it.panel }
        closing.forEach { assertTrue("it goes to no card, at $it", it.width >= rest.width * 0.9f) }
        assertEquals(1, rowsOf("igual").fetchSemanticsNodes().size)
    }

    @Test
    fun anEntryTheFilterLeavesOutFadesAndThenLeaves() {
        launch("- [ ] \$CASA: uno", "- [ ] \$CASA: dos", "- [ ] \$CASA: tres")
        val before = file.readBytes()
        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false) }
        waitFor { viewModel.content.value?.list?.rows?.size == 3 }
        tapCard("dos")
        tapInPanel("CASA")
        assertFadesAndThenTheRowLeaves("dos") { save() }
        assertChanged(before, listOf("- [ ] \$CASA: dos"), listOf("- [ ] dos"))
    }

    @Test
    fun aCardThatWasScrolledAwayFades() {
        launch(*Array(40) { "- [ ] tarea $it" })
        tapCard("tarea 1")
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(38)
        rule.waitForIdle()
        assertEquals("the card is out of sight", 0, rowsOf("tarea 1").fetchSemanticsNodes().size)

        val closing = flight(EDIT, ::tapScrim).mapNotNull { it.panel }

        closing.forEach { assertTrue("it goes nowhere, at $it", it.width >= rest.width * 0.9f && rest.inflate(2f).contains(it.center)) }
        assertTrue("with a short scale", closing.last().width < rest.width - 4f)
        assertNull("it is gone", rule.surfaceBounds(EDIT))
    }

    @Test
    fun aCardThatIsGoneFromTheFileFades() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        tapCard("dos")
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        file.writeText(file.readText().replace("- [ ] dos\n", ""))
        val outside = file.readText()
        watcher.emit("bujo.md")
        waitFor { rowsOf("dos").fetchSemanticsNodes().isEmpty() }
        assertNotNull("the panel is still open, as it was", viewModel.editTarget.value)

        val closing = flight(EDIT, ::tapScrim).mapNotNull { it.panel }

        closing.forEach { assertTrue("it goes nowhere, at $it", it.width >= rest.width * 0.9f) }
        assertNull("it is gone", rule.surfaceBounds(EDIT))
        assertEquals("nothing was written", outside, file.readText())
    }

    /**
     * A discarded write: the line changed outside while its panel was open, and another line of its day too, so the entry
     * counts as gone and the panel closes (with only its own line changed it stays open over it, ADR-257 (c)).
     */
    @Test
    fun aDiscardedChangeClosesAndSaysSo() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        tapCard("dos")
        type("lo mio")
        file.writeText(file.readText().replace("- [ ] dos", "- [ ] lo de fuera").replace("- [ ] tres", "- [ ] tres de fuera"))
        val outside = file.readText()

        writingFlight(EDIT) { save() }

        assertNull("it is closed", rule.surfaceBounds(EDIT))
        assertNull(viewModel.editTarget.value)
        waitFor { rule.onAllNodes(hasText("Ver qué pasó")).fetchSemanticsNodes().isNotEmpty() }
        assertEquals("nothing was written over it", outside, file.readText())
    }

    /** Runs frames until [until], with the clock paused and every write done. */
    private fun runUntil(until: () -> Boolean) {
        var frames = 0
        while (!until()) {
            check(frames++ < 60) { "it never happens" }
            waitFor(::isSettled)
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
        }
    }

    private fun assertComesBackWith(text: String, at: Rect) {
        rule.mainClock.autoAdvance = true
        waitFor { isSettled() && rule.surfaceBounds(EDIT)?.let { sameBounds(it, at) } == true }
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains(text)
        val target = checkNotNull(viewModel.editTarget.value)
        assertEquals("it is the entry of the list now", text, target.row.text)
        assertTrue("of the file as it is", target.model === viewModel.current.value?.model)
    }

    @Test
    fun aPanelThatClosesAfterASaveComesBackWithWhatWasSaved() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        val before = file.readBytes()
        tapCard("dos")
        type("otra cosa")
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        rule.mainClock.autoAdvance = false
        save()
        runUntil { rule.surfaceBounds(EDIT)?.let { it.width < rest.width - 6f } == true }
        tapScrim()
        assertComesBackWith("otra cosa", rest)

        type("otra cosa mas")
        val closing = writingFlight(EDIT) { save() }

        assertClosesTo(card("otra cosa mas"), closing, EDIT)
        assertChanged(before, listOf("- [ ] dos"), listOf("- [ ] otra cosa mas"))
        assertEquals("nothing was discarded", 0, rule.onAllNodes(hasText("Ver qué pasó")).fetchSemanticsNodes().size)
    }

    @Test
    fun theCardTurnsItRoundTooAndAsSoonAsItCloses() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        val card = card("dos")
        tapCard("dos")
        type("otra cosa")
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        rule.mainClock.autoAdvance = false
        save()
        runUntil { viewModel.editTarget.value == null }
        rule.waitForIdle()
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(card.center)
            up()
        }
        assertComesBackWith("otra cosa", rest)
    }

    @Test
    fun aPanelThatFadesAfterADeleteDoesNotComeBack() {
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres")
        val before = file.readBytes()
        tapCard("dos")
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(EDIT))
        askToDelete()
        rule.mainClock.autoAdvance = false
        confirmDelete()
        runUntil { rule.surfaceBounds(EDIT)?.let { it.width < rest.width - 4f } == true }
        tapScrim()
        rule.mainClock.autoAdvance = true
        waitFor(::isSettled)

        assertNull("nothing opens", viewModel.editTarget.value)
        assertNull(rule.surfaceBounds(EDIT))
        assertChanged(before, listOf("- [ ] dos"), emptyList())
    }

    /** A fold recreates the Activity: the panel is still open, and it still goes back to the card it came out of. */
    @Test
    fun afterAFoldItStillGoesBackToItsCard() {
        val restoration = StateRestorationTester(rule)
        launch("- [ ] uno", "- [ ] dos", "- [ ] tres", restoration = restoration)
        val before = card("dos")
        tapCard("dos")
        rule.waitForIdle()

        restoration.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        assertNotNull(rule.surfaceBounds(EDIT))

        val bounds = rule.eachFrame(change = ::tapScrim) { rule.surfaceBounds(EDIT) }.filterNotNull()
        assertBounds("the last frame of the close is the card", before, bounds.last(), tolerance = 2f)
    }

    /** The panel waits to know where its card is, but not for long; and when it does not get to know, it has no card. */
    @Test
    fun aPanelWaitsForItsCardATenthOfASecondAtMost() {
        var open by mutableStateOf(false)
        lateinit var host: MorphHostState
        rule.setContent {
            MorphHost {
                host = checkNotNull(LocalMorphHost.current)
                val card = host.card ?: return@MorphHost
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.padding(20.dp).morphSource(card.key).size(200.dp, 60.dp))
                    MorphSurface(card.key, open, MorphKind.Panel, EDIT, onDismiss = { open = false }) {
                        Box(Modifier.fillMaxWidth().height(200.dp))
                    }
                }
            }
        }
        fun opened(): Rect {
            rule.runOnUiThread {
                host.openFromCard("fila")
                open = true
            }
            rule.waitForIdle()
            return checkNotNull(rule.surfaceBounds(EDIT))
        }
        fun closes(found: Int?): List<Rect> {
            var frame = 0
            return rule.eachFrame(change = {
                rule.runOnUiThread {
                    host.awaitCard()
                    open = false
                }
            }) {
                if (frame++ == found) rule.runOnUiThread { host.cardIsAt("otra fila") }
                rule.surfaceBounds(EDIT)
            }.filterNotNull()
        }
        rule.waitForIdle()
        val rest = opened()

        val never = closes(found = null)
        val waited = never.takeWhile { sameBounds(it, rest, 0f) }.size * FRAME_MS
        assertTrue("it waits, $waited ms", waited in 90..170)
        assertTrue("it fades", never.all { it.width >= rest.width * 0.9f })

        opened()
        val found = closes(found = 2)
        val less = found.takeWhile { sameBounds(it, rest, 0f) }.size * FRAME_MS
        assertTrue("it waits no more, $less ms", less < waited - FRAME_MS)
        assertEquals("it goes back to its card", 200f, found.last().width, 4f)
    }
}

/** How far [a] is from [b], as the channel that changes most. */
private fun far(a: Color, b: Color): Float = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))
