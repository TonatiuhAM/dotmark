package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.toSize
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.TagFilter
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
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import java.io.File
import java.time.LocalDate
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

    /** Glass with nothing behind it, so what is drawn under it can be told in a picture. */
    private object FlatGlass : GlassBackend {
        @Composable
        override fun rememberSource(): GlassSource = remember { GlassSource() }

        override fun Modifier.glassSource(source: GlassSource): Modifier = this

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier =
            clip(params.shape).background(Color.Green)
    }

    /** Opens the app on a journal with [lines] under today's heading. */
    private fun launch(vararg lines: String, layout: PaneLayout = PaneLayout.ONE, flatGlass: Boolean = false) {
        file = folder.newFile("bujo.md").also {
            it.writeText((listOf("# 2026", "", dayHeading(today)) + lines).joinToString("\n", postfix = "\n"))
        }
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        rule.setContent {
            val backend = if (flatGlass) FlatGlass else LocalGlassBackend.current
            CompositionLocalProvider(LocalGlassBackend provides backend) { AppRoot(viewModel, paneLayout = layout) }
        }
        waitFor { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().size == 1 && isSettled() && viewModel.recentDone.value != null }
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

    /** A tap on the scrim, clear of the panel at the bottom. */
    private fun tapScrim() {
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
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

    @Test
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
}
