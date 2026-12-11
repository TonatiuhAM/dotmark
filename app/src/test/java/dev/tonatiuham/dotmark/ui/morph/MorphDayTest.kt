package dev.tonatiuham.dotmark.ui.morph

import android.provider.Settings
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.toSize
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.NoBlurGlassBackend
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import java.time.LocalDate
import kotlin.math.abs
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
import org.robolectric.annotation.GraphicsMode

private const val MARK_DONE = "Marcar como hecha"

/**
 * A day of the calendar (spec 18 §3.4 row 13, MORPH-08, MORPH-09) in the real app on two panes: tapped, it grows out of its
 * cell into its view over the content pane, and back takes it to the cell; any other way in or out of a day fades, and
 * with no cell in sight it closes with the short scale.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w933dp-h704dp")
class MorphDayTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val d1 = LocalDate.of(2026, 12, 1)
    private val d7 = LocalDate.of(2026, 12, 7)
    private val november = LocalDate.of(2026, 11, 28)

    private lateinit var app: LaunchedApp
    private lateinit var original: String

    private val viewModel: AppViewModel get() = app.viewModel

    /** Thirty tasks of 2 December, "tarea 1" and so on, and one or two of each of the other days. */
    private fun launch(
        leftHanded: Boolean = false,
        tags: Int = 0,
        glass: GlassBackend? = null,
        keyboard: SoftwareKeyboardController? = null,
    ) {
        val days = listOf(
            "", dayHeading(d7), "- [ ] del siete",
            "", dayHeading(d1), "- [ ] del uno", "- [x] hecha del uno",
            "", dayHeading(november), "- [ ] de noviembre",
        )
        val tasks = (1..30).map { "tarea $it" } + (1..tags).map { "\$ETIQUETA$it: con tag" }
        app = rule.launchApp(folder, PaneLayout.TWO, leftHanded, glass, tasks, days, keyboard)
        original = app.file.readText()
        rule.waitUntil(5_000) { viewModel.recentDone.value != null }
        rule.waitForIdle()
    }

    private fun set(change: () -> Unit) {
        rule.runOnUiThread(change)
        rule.waitForIdle()
    }

    private fun navigate(screen: Screen) = set { viewModel.navigate(screen) }

    private fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun count(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun pane(): Rect = tagged(CONTENT_PANE_TAG)

    private val sidebarList = hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG))

    /** Brings the day [date] of the calendar into sight. */
    private fun reveal(date: LocalDate) {
        rule.onNode(sidebarList).performScrollToNode(hasTestTag(NAV_DAY_TAG_PREFIX + date))
        rule.waitForIdle()
    }

    private fun cell(date: LocalDate): Rect = tagged(NAV_DAY_TAG_PREFIX + date)

    private fun tap(date: LocalDate) {
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + date).performClick()
    }

    private fun open(date: LocalDate) {
        reveal(date)
        tap(date)
        rule.waitForIdle()
        assertEquals(Screen.Day(date), viewModel.screen.value)
        assertEquals("its view is the only list", listOf(viewModel.dateLabel(date)), titles())
        assertBounds("it is open", pane(), checkNotNull(view(date)))
    }

    private fun back() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    /** The titles of the lists there are, each with its place. */
    private fun titlePlaces(): List<Pair<String, Rect>> = rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes()
        .filter { it.layoutInfo.isPlaced }
        .map { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } to node.boundsInRoot }

    private fun titles(): List<String> = titlePlaces().map { it.first }

    /** What can be seen of the list whose title is [title], or null when it is not there. */
    private fun list(title: String): Rect? =
        rule.onAllNodes(hasTestTag(SHELL_LIST_TAG) and hasAnyDescendant(hasTestTag(SHELL_TITLE_TAG) and hasText(title)))
            .fetchSemanticsNodes().firstOrNull { it.layoutInfo.isPlaced }?.boundsInRoot

    /** What can be seen of the view of [date], which is as big as the surface it is in. */
    private fun view(date: LocalDate): Rect? = list(viewModel.dateLabel(date))

    private fun flight(date: LocalDate, change: () -> Unit): List<Rect?> = rule.eachFrame(change = change) { view(date) }

    /**
     * Where the surface of the view of [date] is, also what of it [view] does not count: what the screens change in is clipped
     * to the pane meanwhile, but what flies is drawn over everything. It is the smallest of what begins where its list does.
     */
    private fun placed(date: LocalDate): Rect? {
        val list = rule.onAllNodes(hasTestTag(SHELL_LIST_TAG) and hasAnyDescendant(hasTestTag(SHELL_TITLE_TAG) and hasText(viewModel.dateLabel(date))))
            .fetchSemanticsNodes().firstOrNull { it.layoutInfo.isPlaced } ?: return null
        return generateSequence(list.layoutInfo) { it.parentInfo }.map { Rect(it.coordinates.positionInRoot(), it.coordinates.size.toSize()) }
            .filter { (it.topLeft - list.positionInRoot).getDistance() < 1f }.minBy { it.width * it.height }
    }

    /** The tasks of Pendientes there are, each with its place. */
    private fun tasks(): Map<String, Rect> = rule.onAllNodes(hasText("tarea ", substring = true)).fetchSemanticsNodes()
        .filter { it.layoutInfo.isPlaced }
        .associate { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } to node.boundsInRoot }

    private fun assertNothingWritten() = assertEquals("nothing is written", original, app.file.readText())

    private fun scrollPendientes() {
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("tarea 25"))
        rule.waitForIdle()
        assertEquals("it has scrolled", emptyList<String>(), titles())
    }

    /** The flight of the view of [date] out of its cell. */
    private fun assertItComesOutOfItsCell(date: LocalDate, opening: List<Rect?>) {
        assertBounds("the first frame is the cell", cell(date), opening.firstNotNullOf { it })
        assertTrue("it takes a while", opening.filterNotNull().count { it.width < pane().width - 4f } > 3)
        assertBounds("open", pane(), checkNotNull(view(date)))
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + date).assertIsSelected()
    }

    /** The flight of the view of [date] back into its cell, and Pendientes as it was with [tasks]. */
    private fun assertItGoesBackToItsCell(date: LocalDate, tasks: Map<String, Rect>, what: String = "") {
        class Frame(val view: Rect?, val tasks: Map<String, Rect>)
        val closing = rule.eachFrame(change = ::back) { Frame(view(date), tasks()) }
        assertBounds("$what the last frame is the cell", cell(date), closing.mapNotNull { it.view }.last(), tolerance = 2f)
        assertTrue("$what it takes a while", closing.mapNotNull { it.view }.count { it.width < pane().width - 4f } > 3)
        assertNull("$what it is gone", closing.last().view)
        assertTrue("$what the list is there as it closes", closing.count { it.tasks.isNotEmpty() } > 55)
        closing.filter { it.tasks.isNotEmpty() }.forEachIndexed { i, it -> assertEquals("$what the list, frame $i", tasks, it.tasks) }
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    private fun assertADayIsItsCellGrown(leftHanded: Boolean) {
        launch(leftHanded)
        scrollPendientes()
        reveal(d1)
        val tasks = tasks()
        assertTrue(tasks.isNotEmpty())
        val sidebar = tagged(NAV_SIDEBAR_TAG)
        val cell = cell(d1)

        val opening = rule.eachFrame(change = { tap(d1) }) {
            assertBounds("the sidebar is where it was", sidebar, tagged(NAV_SIDEBAR_TAG))
            view(d1)
        }
        assertItComesOutOfItsCell(d1, opening)
        assertEquals("Pendientes is not read", listOf(viewModel.dateLabel(d1)), titles())
        assertBounds("the cell is where it was", cell, cell(d1))

        assertItGoesBackToItsCell(d1, tasks)
        assertBounds("so is the sidebar", sidebar, tagged(NAV_SIDEBAR_TAG))
        assertNothingWritten()
    }

    @Test
    fun aDayIsItsCellGrownToTheContentPane() = assertADayIsItsCellGrown(leftHanded = false)

    @Test
    fun aDayIsItsCellGrownToTheContentPaneLeftHanded() = assertADayIsItsCellGrown(leftHanded = true)

    @Test
    fun openedOverAnotherListADayGoesBackToItsCellOverPendientes() {
        launch()
        val tasks = tasks()
        navigate(Screen.Entries(ListScreen.TERMINADAS))
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("hecha del uno")).fetchSemanticsNodes().size == 1 }
        open(d1)

        assertItGoesBackToItsCell(d1, tasks)
        assertEquals(listOf("Pendientes"), titles())
    }

    @Test
    fun anotherDayGrowsOutOfItsOwnCellOverTheOneThatIsOpen() {
        launch()
        scrollPendientes()
        val tasks = tasks()
        open(d1)
        reveal(d7)
        val (_, rest) = titlePlaces().single()

        val opening = rule.eachFrame(change = { tap(d7) }) {
            val place = titlePlaces().firstOrNull { it.first == viewModel.dateLabel(d1) }?.second
            view(d7).also { if (it != null && it.width < pane().width - 4f) assertEquals("the other does not move", rest, place) }
        }
        assertItComesOutOfItsCell(d7, opening)
        assertEquals("only the new one is there", listOf(viewModel.dateLabel(d7)), titles())

        assertItGoesBackToItsCell(d7, tasks)
        assertNothingWritten()
    }

    @Test
    fun aDayTappedAsAnotherOpensGrowsTooAndBackLeavesThemBoth() {
        launch()
        open(d1)
        reveal(d7)
        rule.mainClock.autoAdvance = false
        tap(d7)
        frames(8)
        assertEquals(Screen.Day(d7), viewModel.screen.value)
        val closing = flight(d7, ::back)
        assertBounds("the last frame is the cell", cell(d7), closing.filterNotNull().last(), tolerance = 2f)
        assertEquals(listOf("Pendientes"), titles())
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    private fun frames(count: Int) = repeat(count) {
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
    }

    private fun settle() {
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    // ---- Any other way in or out ----

    /** Left in any way that is not back, the view of [date] fades where it is, over the list titled [title], which does not slide. */
    private fun assertItFadesInPlace(date: LocalDate, title: String, leave: () -> Unit) {
        val top = titlePlaces().single().second.top
        class Frame(val view: Rect?, val titles: List<Float>)
        val frames = rule.eachFrame(change = leave) { Frame(view(date), titlePlaces().map { it.second.top }) }
        val fading = frames.mapNotNull { it.view }
        fading.forEachIndexed { i, it -> assertBounds("frame $i", pane(), it, tolerance = 0.5f) }
        val fade = MotionTokens.FADE_MS / FRAME_MS
        assertTrue("it fades for ${fading.size} frames", fading.size in fade..fade + 6)
        assertTrue("with the other there", frames.count { it.titles.size == 2 } > 3)
        for (frame in frames) frame.titles.forEach { assertEquals("nothing slides", top, it, 0.5f) }
        assertEquals(listOf(title), titles())
    }

    @Test
    fun leftByARowOfTheSidebarADayFadesInPlace() {
        launch()
        open(d1)
        val row = NAV_SCREEN_TAG_PREFIX + ListScreen.NOTAS.name
        rule.onNode(sidebarList).performScrollToNode(hasTestTag(row))
        rule.waitForIdle()
        assertItFadesInPlace(d1, "Notas") { rule.onNodeWithTag(row).performClick() }
        assertEquals(Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)

        // The lists slide as they did.
        val rest = titlePlaces().single().second.top
        val tops = rule.eachFrame(change = { rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name).performClick() }) {
            titlePlaces().firstOrNull { it.first == "Pendientes" }?.second?.top
        }
        assertTrue("Pendientes comes from above", tops.filterNotNull().first() < rest - 1f)
    }

    @Test
    fun leftForPendientesByItsRowADayFadesInPlace() {
        launch()
        open(d1)
        val row = NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name
        rule.onNode(sidebarList).performScrollToNode(hasTestTag(row))
        rule.waitForIdle()
        assertItFadesInPlace(d1, "Pendientes") { rule.onNodeWithTag(row).performClick() }
    }

    @Test
    fun aDayThatWasNotTappedFadesInAndOutInPlace() {
        launch()
        reveal(d1)
        for (leave in listOf({ rule.runOnUiThread { viewModel.navigate(Screen.Home) } }, ::back)) {
            val opening = flight(d1) { rule.runOnUiThread { viewModel.navigate(Screen.Day(d1)) } }
            opening.filterNotNull().forEachIndexed { i, it -> assertBounds("opening, frame $i", pane(), it, tolerance = 0.5f) }
            assertItFadesInPlace(d1, "Pendientes", leave)
        }
    }

    @Test
    fun aDayThatLeavesTheFileFadesInPlaceOverPendientes() {
        launch()
        open(d1)
        app.file.writeText(original.lines().filterNot { it == dayHeading(d1) || it.endsWith("del uno") }.joinToString("\n"))
        val left = app.file.readText()
        assertItFadesInPlace(d1, "Pendientes") {
            rule.runOnUiThread { viewModel.retry() }
            // What leaves the day runs in the main thread, which only idles for what asks for it.
            rule.waitUntil(5_000) {
                rule.waitForIdle()
                viewModel.screen.value == Screen.Home
            }
        }
        assertEquals("nothing is written", left, app.file.readText())
    }

    @Test
    fun aDayIsThereAfterTheSettingsAndGoesBackToItsCell() {
        launch()
        val tasks = tasks()
        open(d1)
        set { viewModel.openSettings() }
        assertEquals(1, count(SETTINGS_SCREEN_TAG))
        back()
        rule.waitForIdle()
        assertEquals(Screen.Day(d1), viewModel.screen.value)
        assertBounds("it is at its place", pane(), checkNotNull(view(d1)))
        assertItGoesBackToItsCell(d1, tasks)
    }

    @Test
    fun aDayThatComesBackAfterTheRitualDoesNotGrowAgain() {
        launch()
        open(d1)
        set { viewModel.openRitual() }
        rule.waitUntil(5_000) { count(RITUAL_SCREEN_TAG) == 1 && titles().isEmpty() }
        val frames = flight(d1, ::back).filterNotNull()
        assertTrue(frames.isNotEmpty())
        for (frame in frames) assertEquals("as wide as its pane", pane().width, frame.width, 0.5f)
        assertEquals(Screen.Day(d1), viewModel.screen.value)
        assertItFadesInPlace(d1, "Pendientes", ::back)
    }

    @Test
    fun aDayTappedDuringTheRitualGrowsOutOfItsCell() {
        launch()
        reveal(d1)
        set { viewModel.openRitual() }
        rule.waitUntil(5_000) { count(RITUAL_SCREEN_TAG) == 1 }
        rule.waitForIdle()
        val opening = rule.eachFrame(change = { tap(d1) }) { placed(d1) }
        assertItComesOutOfItsCell(d1, opening)
        assertEquals(0, count(RITUAL_SCREEN_TAG))
        assertNothingWritten()
    }

    /** The window behind everything is light in every theme, and is never seen through two screens that cross. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theWindowIsNotSeenAsTheRitualGivesWay() {
        launch(glass = NoBlurGlassBackend)
        reveal(d1)
        val corner = pane().run { Offset(right - 4f, center.y) }
        fun color() = Color(windowPixels(rule.activity).getPixel(corner.x.toInt(), corner.y.toInt()))
        val rest = color()
        // Once the day gets to the corner, what is there is the day.
        fun isDay() = view(d1)?.contains(corner) == true
        fun assertStays(what: String, change: () -> Unit) = rule.eachFrame(frames = 30, change = change, read = { color().takeUnless { isDay() } }).forEachIndexed { i, it ->
            assertTrue("$what, frame $i: $it, not $rest", it == null || abs(it.red - rest.red) < 0.02f && abs(it.green - rest.green) < 0.02f && abs(it.blue - rest.blue) < 0.02f)
        }
        assertStays("the ritual") { rule.runOnUiThread { viewModel.openRitual() } }
        assertStays("back") { back() }
        set { viewModel.openRitual() }
        assertStays("a day") { tap(d1) }
    }

    // ---- With no cell in sight ----

    /** Left by back, the view of [date] fades with the short scale in the middle of its pane, over Pendientes. */
    private fun assertItFadesWithTheShortScale(date: LocalDate, reduced: Boolean = false) {
        val rest = pane()
        val closing = flight(date, ::back)
        val fading = closing.filterNotNull()
        for ((i, frame) in fading.withIndex()) {
            val least = if (reduced) rest.width - 0.5f else rest.width * (MorphTokens.FADE_SCALE - 0.01f)
            assertTrue("frame $i: $frame", frame.width in least..rest.width + 0.5f)
            assertEquals("frame $i: it does not move", rest.center.x, frame.center.x, 1.5f)
        }
        if (!reduced) assertTrue("it shrinks a little", fading.any { it.width < rest.width - 4f })
        val fade = (if (reduced) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS) / FRAME_MS
        assertTrue("it fades for ${fading.size} frames", fading.size >= fade)
        if (reduced) assertTrue("and for no more: ${fading.size}", fading.size <= fade + 4)
        assertNull("it is gone", closing.last())
        assertEquals(Screen.Home, viewModel.screen.value)
        assertEquals(listOf("Pendientes"), titles())
        assertNothingWritten()
    }

    @Test
    fun aDayWhoseCellIsOutOfSightFadesWithTheShortScale() {
        // The tags put the calendar under what is seen of the sidebar.
        launch(tags = 12)
        rule.waitUntil(5_000) { viewModel.panelTags.value.size == 12 }
        open(d1)
        rule.onNode(sidebarList).performScrollToNode(hasTestTag(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name))
        rule.waitForIdle()
        assertItFadesWithTheShortScale(d1)
    }

    @Test
    fun aDayOfAnotherMonthFadesWithTheShortScale() {
        launch()
        open(d1)
        rule.onNodeWithContentDescription("Mes anterior").performClick()
        rule.waitForIdle()
        assertEquals(0, count(NAV_DAY_TAG_PREFIX + d1))
        assertItFadesWithTheShortScale(d1)
    }

    @Test
    fun foldedADayFadesWithTheShortScale() {
        launch()
        open(d1)
        set { app.layout = PaneLayout.ONE }
        assertEquals(0, count(NAV_PANE_TAG))
        assertBounds("it fills the window", pane(), checkNotNull(view(d1)))
        assertItFadesWithTheShortScale(d1)
    }

    @Test
    fun foldedAndUnfoldedADayGoesBackToItsCell() {
        launch()
        val tasks = tasks()
        open(d1)
        set { app.layout = PaneLayout.ONE }
        set { app.layout = PaneLayout.TWO }
        reveal(d1)
        assertItGoesBackToItsCell(d1, tasks)
    }

    @Test
    fun withReduceMotionADayOnlyFades() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launch()
        reveal(d1)
        val opening = flight(d1) { tap(d1) }.filterNotNull()
        opening.forEachIndexed { i, it -> assertBounds("frame $i", pane(), it, tolerance = 0.5f) }
        assertTrue(opening.isNotEmpty())
        assertItFadesWithTheShortScale(d1, reduced = true)
    }

    // ---- During the flight ----

    /** Where a tap would do something in the lists, if it got there. */
    private fun assertNothingWasTouched(whenever: String) {
        assertNull("$whenever: no edit", viewModel.editTarget.value)
        assertTrue("$whenever: no row changes", viewModel.overrides.value.isEmpty())
        assertNothingWritten()
    }

    @Test
    fun noTapReachesAListWhileADayOpensOrCloses() {
        launch()
        reveal(d1)
        val content = pane()
        fun circles() = rule.onAllNodesWithContentDescription(MARK_DONE).fetchSemanticsNodes().map { it.boundsInRoot.center }
            .filter { content.contains(it) }
        val places = circles() + tasks().values.map { it.center }
        val plus = rule.onNodeWithContentDescription("Agregar").fetchSemanticsNode().boundsInRoot
        fun touch(places: List<Offset>) = rule.onRoot().performTouchInput { places.filterNot { plus.contains(it) }.forEach { click(it) } }
        assertTrue("there are places to touch", places.size > 8)
        for (frames in listOf(1, 3, 6)) {
            rule.mainClock.autoAdvance = false
            tap(d1)
            frames(frames)
            touch(places)
            settle()
            assertNothingWasTouched("opening, frame $frames")
            assertEquals(Screen.Day(d1), viewModel.screen.value)

            val own = circles() + rule.onNodeWithText("del uno").fetchSemanticsNode().boundsInRoot.center
            rule.mainClock.autoAdvance = false
            back()
            frames(frames)
            touch(places + own)
            settle()
            assertNothingWasTouched("closing, frame $frames")
            assertEquals(Screen.Home, viewModel.screen.value)
        }
    }

    @Test
    fun aTapOnTheCellTurnsTheDayRound() {
        launch()
        reveal(d1)
        val cell = cell(d1).center
        fun touch() = rule.onRoot().performTouchInput { click(cell) }
        for (frames in listOf(4, 10)) {
            rule.mainClock.autoAdvance = false
            touch()
            frames(frames)
            touch()
            settle()
            assertEquals("as it opens it closes, frame $frames", Screen.Home, viewModel.screen.value)
            assertEquals(listOf("Pendientes"), titles())

            open(d1)
            rule.mainClock.autoAdvance = false
            back()
            frames(frames)
            touch()
            settle()
            assertEquals("as it closes it opens, frame $frames", Screen.Day(d1), viewModel.screen.value)
            assertBounds("at its place", pane(), checkNotNull(view(d1)))
            val closing = flight(d1, ::back)
            assertBounds("and goes back", cell(d1), closing.filterNotNull().last(), tolerance = 2f)
        }
    }

    private fun gesture(event: OnBackPressedDispatcher.() -> Unit) {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.event() }
        rule.waitForIdle()
    }

    @Test
    fun aDayFollowsTheBackGesture() {
        launch()
        open(d1)
        val rest = pane()
        fun at(progress: Float) = BackEventCompat(0f, 400f, progress, BackEventCompat.EDGE_LEFT)
        fun drag(): Rect {
            gesture { dispatchOnBackStarted(at(0f)) }
            gesture { dispatchOnBackProgressed(at(0.8f)) }
            return checkNotNull(view(d1))
        }
        val held = drag()
        assertTrue("it is smaller: $held", held.width < rest.width - 4f)
        assertEquals("the day is still there", Screen.Day(d1), viewModel.screen.value)

        gesture { dispatchOnBackCancelled() }
        assertBounds("taken back it is at its place", rest, checkNotNull(view(d1)))

        val left = drag()
        val closing = rule.eachFrame(change = ::back) { placed(d1) }
        assertBounds("it goes on from where the finger left it", left, checkNotNull(closing.first()))
        closing.filterNotNull().zipWithNext().forEachIndexed { i, (a, b) -> assertTrue("frame $i: it grows", b.width <= a.width + 1f) }
        assertBounds("it ends on the cell", cell(d1), closing.filterNotNull().last(), tolerance = 2f)
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun theGestureOverADayOpenedOnAnotherListShowsPendientes() {
        launch()
        navigate(Screen.Entries(ListScreen.TERMINADAS))
        open(d1)
        gesture { dispatchOnBackStarted(BackEventCompat(0f, 400f, 0f, BackEventCompat.EDGE_LEFT)) }
        gesture { dispatchOnBackProgressed(BackEventCompat(0f, 400f, 0.8f, BackEventCompat.EDGE_LEFT)) }
        // What is under a day is not read, but it is there.
        val under = rule.onAllNodesWithTag(SHELL_TITLE_TAG, useUnmergedTree = true).fetchSemanticsNodes()
            .map { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } }
        assertEquals(setOf("Pendientes", viewModel.dateLabel(d1)), under.toSet())
        gesture { dispatchOnBackCancelled() }
    }

    // ---- Its glass ----

    @Test
    fun aDayFliesAsGlassWithNothingBehind() {
        val glass = WatchedGlass()
        launch(glass = glass)
        reveal(d1)
        val before = glass.sources.map { it.source }
        val pane = pane()
        fun lent() = glass.sources.filter { mark -> before.none { it === mark.source } }
        for ((way, change) in listOf("opening" to { tap(d1) }, "closing" to ::back)) {
            val flown = rule.eachFrame(change = change) {
                val view = view(d1)?.takeIf { it.width < pane.width - 4f } ?: return@eachFrame null
                assertEquals("$way: the list is not recorded (ADR-244)", 0, lent().count { it.bounds == pane })
                // With nothing behind it, unlike the glass of what opens it, which is in its place in the first frame.
                val own = glass.surfaces.count { mark ->
                    mark.bounds?.let { sameBounds(it, view) } == true && glass.sources.none { it.source === mark.source }
                }
                assertEquals("$way: it is glass", 1, own)
            }
            assertTrue("$way: it flies", flown.filterNotNull().size > 3)
            assertEquals("$way: at rest there is none", 0, lent().size)
        }
    }

    // ---- The view of a day is the one it was ----

    @Test
    fun theKeyboardOfAPanelOverADayGoesWithIt() {
        var hides = 0
        val keyboard = object : SoftwareKeyboardController {
            override fun show() = Unit

            override fun hide() {
                hides++
            }
        }
        launch(keyboard = keyboard)
        open(d1)
        rule.onNodeWithContentDescription("Agregar").performClick()
        rule.waitForIdle()
        assertEquals(0, hides)
        back()
        rule.waitForIdle()
        assertEquals("as it does over any other list", 1, hides)
    }

    @Test
    fun overADayAPanelOpensAndBackClosesItFirst() {
        launch()
        open(d1)
        rule.onNodeWithContentDescription("Agregar").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("algo")
        assertNotNull(viewModel.composer.value)
        back()
        rule.waitForIdle()
        assertNull("back closes the composer", viewModel.composer.value)
        assertEquals("and not the day", Screen.Day(d1), viewModel.screen.value)
        assertBounds("which is as it was", pane(), checkNotNull(view(d1)))

        rule.onNodeWithText("del uno").performClick()
        rule.waitForIdle()
        assertNotNull("a row opens its edit", viewModel.editTarget.value)
        back()
        rule.waitForIdle()
        assertNull(viewModel.editTarget.value)
        assertEquals(Screen.Day(d1), viewModel.screen.value)

        rule.onAllNodesWithContentDescription(MARK_DONE).fetchSemanticsNodes().single { pane().contains(it.boundsInRoot.center) }
        rule.onNodeWithContentDescription(MARK_DONE).performClick()
        rule.waitUntil(5_000) { app.file.readText() == original.replace("- [ ] del uno", "- [x] del uno") }
        val left = app.file.readText()
        back()
        rule.waitUntil(5_000) {
            rule.waitForIdle()
            titles() == listOf("Pendientes")
        }
        assertEquals("the task that was marked is not pending", 0, rule.onAllNodes(hasText("del uno")).fetchSemanticsNodes().count { it.layoutInfo.isPlaced })
        assertEquals(left, app.file.readText())
    }

    @Test
    fun aFileThatCannotBeReadLeavesTheDayAndItDoesNotGrowAgain() {
        launch()
        open(d1)
        val text = app.file.readText()
        app.file.delete()
        set { viewModel.retry() }
        rule.waitUntil(5_000) { viewModel.repositoryState.value is RepositoryState.NotFound }
        rule.waitForIdle()
        app.file.writeText(text)
        val frames = flight(d1) {
            rule.runOnUiThread { viewModel.retry() }
            rule.waitUntil(5_000) { viewModel.repositoryState.value is RepositoryState.Loaded }
        }.filterNotNull()
        for (frame in frames) assertEquals("as wide as its pane", pane().width, frame.width, 0.5f)
        assertNothingWritten()
    }
}
