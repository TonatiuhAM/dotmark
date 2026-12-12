package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performSemanticsAction
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.ui.components.ACTION_REVIEW
import dev.tonatiuham.dotmark.ui.components.ACTION_WHAT_HAPPENED
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.glass.NoBlurGlassBackend
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_ADD
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_FILTER
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_MORE
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_PREVIOUS_MONTH
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_SETTINGS
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_PATH_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.sheets.ACTION_ADD_SUBNOTE
import dev.tonatiuham.dotmark.ui.sheets.ACTION_ADD_SUBTASK
import dev.tonatiuham.dotmark.ui.sheets.ACTION_DELETE
import dev.tonatiuham.dotmark.ui.sheets.ACTION_FIX
import dev.tonatiuham.dotmark.ui.sheets.ACTION_FIX_ALL
import dev.tonatiuham.dotmark.ui.sheets.ACTION_FIX_HEADING
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.CONFIRM_NOTE
import dev.tonatiuham.dotmark.ui.sheets.CONFIRM_TASK
import dev.tonatiuham.dotmark.ui.sheets.DELETE_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_ALL_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_HOIST
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_FIX_ALL_TAG
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_LIST_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The spoken title of the edit panel. */
internal const val MATRIX_EDIT = "Guardar cambios"
private const val PROBLEMS = "Problemas de formato"
private const val FILTER = "Aplicar filtro"
private const val TIME = "Guardar hora"

/** How far the shadow of what is open goes. */
private const val SHADOW = 48f

/** Where what opens as each kind rests. */
internal enum class Rests { DOCKED, TALL, FLOATING, ANCHORED, FULL }

/**
 * One line of the table of spec 18 §3.4: [row] is its number there. [arrive] gets to where its [origin] is, which is still
 * there after it closes, and [step] opens what closes as it opens (the surface titled [leaving]). [tap] opens it and
 * [surface] is where it is. [titled] is its spoken title, if it has one, and [shows] is something of what it has inside.
 *
 * [returnsTo] is where it goes back to, or null when its origin went as it opened. [opensWithout] leaves it open with
 * nothing to go back to and [leavesWithout] then closes it. An origin that [staysMarked] is seen while it is open, and
 * [reveal] brings back into sight the one that can leave it.
 */
internal class Opening(
    val row: Int,
    val name: String,
    val rests: Rests,
    val titled: String?,
    val shows: SemanticsMatcher,
    val origin: MorphApp.() -> Rect,
    val tap: MorphApp.() -> Unit,
    val opensWithout: MorphApp.() -> Unit,
    val leavesWithout: MorphApp.() -> Unit = { back() },
    val panes: Set<PaneLayout> = setOf(PaneLayout.ONE, PaneLayout.TWO),
    val broken: Boolean = false,
    val arrive: MorphApp.() -> Unit = {},
    val step: MorphApp.() -> Unit = {},
    val leaving: String? = null,
    val surface: MorphApp.() -> Rect? = { rule.surfaceBounds(checkNotNull(titled)) },
    val returnsTo: (MorphApp.() -> Rect)? = origin,
    val staysMarked: Boolean = false,
    val reveal: MorphApp.() -> Unit = {},
) {
    val hasScrim: Boolean get() = rests != Rests.FULL

    override fun toString() = "$row $name"
}

private fun bounds(of: SemanticsNodeInteraction): Rect = of.fetchSemanticsNode().boundsInRoot

/** "Borrar" of the edit panel. The one of the confirmation is told by its tag. */
private fun MorphApp.deleteButton() = rule.onNode(hasText(ACTION_DELETE) and hasClickAction() and !hasTestTag(DELETE_CONFIRM_TAG))

private fun MorphApp.tapAndWait(node: SemanticsNodeInteraction) {
    node.performClick()
    rule.waitForIdle()
}

private fun MorphApp.inTheRitual() {
    set { viewModel.openRitual() }
    waitForTheCard()
    discard()
}

private fun child(name: String, action: String, confirm: String) = Opening(
    row = 15,
    name = name,
    rests = Rests.DOCKED,
    titled = confirm,
    shows = hasTestTag(COMPOSER_TEXT_TAG),
    step = { tapAndWait(row("uno")) },
    leaving = MATRIX_EDIT,
    origin = { bounds(clickable(action)) },
    tap = { clickable(action).performClick() },
    returnsTo = null,
    opensWithout = { clickable(action).performClick() },
)

private val OnePane = setOf(PaneLayout.ONE)
private val TwoPanes = setOf(PaneLayout.TWO)

/**
 * Every opening of the app: the rows of spec 18 §3.4, but for 14, which is no morph, and each of 5 and 13 only in the form of
 * the app that has a morph for it. On two panes the ritual slides, and the cell of a day stays marked while its view is open
 * (ADR-208).
 */
internal val Openings: List<Opening> = listOf(
    Opening(
        row = 1,
        name = "the + and the composer",
        rests = Rests.DOCKED,
        titled = CONFIRM_TASK,
        shows = hasTestTag(COMPOSER_TEXT_TAG),
        origin = { bounds(described(DESCRIPTION_ADD)) },
        tap = { described(DESCRIPTION_ADD).performClick() },
        opensWithout = {
            tapAndWait(described(DESCRIPTION_ADD))
            scrollTheList()
        },
    ),
    Opening(
        row = 2,
        name = "Filtros",
        panes = OnePane,
        rests = Rests.ANCHORED,
        titled = FILTER,
        shows = hasTestTag(FILTER_APPLY_TAG),
        origin = { bounds(described(DESCRIPTION_FILTER)) },
        tap = { described(DESCRIPTION_FILTER).performClick() },
        opensWithout = {
            tapAndWait(described(DESCRIPTION_FILTER))
            scrollTheList()
        },
    ),
    Opening(
        row = 3,
        name = "the settings out of their circle",
        panes = OnePane,
        rests = Rests.FULL,
        titled = null,
        shows = hasTestTag(SETTINGS_PATH_TAG),
        surface = { seen(SETTINGS_SCREEN_TAG) },
        origin = { bounds(described(DESCRIPTION_SETTINGS)) },
        tap = { described(DESCRIPTION_SETTINGS).performClick() },
        opensWithout = {
            scrollTheList()
            set { viewModel.openSettings() }
        },
    ),
    Opening(
        row = 3,
        name = "the settings out of the gear",
        panes = TwoPanes,
        rests = Rests.FULL,
        titled = null,
        shows = hasTestTag(SETTINGS_PATH_TAG),
        surface = { seen(SETTINGS_SCREEN_TAG) },
        origin = { bounds(described(DESCRIPTION_SETTINGS)) },
        tap = { described(DESCRIPTION_SETTINGS).performClick() },
        opensWithout = {
            set { viewModel.openSettings() }
            file.delete()
            set { viewModel.retry() }
            waitFor { viewModel.repositoryState.value is RepositoryState.NotFound }
        },
    ),
    Opening(
        row = 4,
        name = "Más",
        panes = OnePane,
        rests = Rests.ANCHORED,
        titled = DESCRIPTION_MORE,
        shows = hasTestTag(MORE_ENTRY_TAG) and hasText("Migradas"),
        origin = { bounds(described(DESCRIPTION_MORE)) },
        tap = { described(DESCRIPTION_MORE).performClick() },
        // It closes as the capsule goes (spec 17 §3.4).
        opensWithout = { described(DESCRIPTION_MORE).performClick() },
        leavesWithout = { rule.onNodeWithTag(SHELL_LIST_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 400f) } },
    ),
    Opening(
        row = 5,
        name = "the ritual",
        panes = OnePane,
        rests = Rests.FULL,
        titled = null,
        shows = hasTestTag(RITUAL_CARD_TAG),
        surface = { seen(RITUAL_SCREEN_TAG) },
        step = { tapAndWait(described(DESCRIPTION_MORE)) },
        leaving = DESCRIPTION_MORE,
        origin = { bounds(ritualRow()) },
        tap = { ritualRow().performClick() },
        returnsTo = { bounds(described(DESCRIPTION_MORE)) },
        opensWithout = {
            back()
            rule.waitForIdle()
            scrollTheList()
            set { viewModel.openRitual() }
            waitForTheCard()
        },
    ),
    Opening(
        row = 6,
        name = "a card",
        rests = Rests.DOCKED,
        titled = MATRIX_EDIT,
        shows = hasTestTag(EDIT_TEXT_TAG),
        origin = { card(plainCard) },
        tap = { row(plainCard).performClick() },
        opensWithout = {
            tapAndWait(row(plainCard))
            writeOutside { it.replace("- [ ] $plainCard\n", "") }
            waitFor { rows(plainCard) == 0 }
        },
    ),
    Opening(
        row = 6,
        name = "a card with more tags than its panel shows",
        rests = Rests.DOCKED,
        titled = MATRIX_EDIT,
        shows = hasTestTag(EDIT_TEXT_TAG) and hasText("muchas"),
        origin = { card("muchas") },
        // With the Pendientes header and the gaps of the cards (ADR-248) the card would reach where its panel docks on two panes:
        // the list is dragged up first by a slow swipe, which hides the controls, so that nothing is over it, as for every other
        // card of the table. On one pane the list starts right under the title (ADR-249 (a)) and the card is clear as it is.
        arrive = {
            if (panes == PaneLayout.TWO) rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput {
                swipeUp(startY = height * 0.8f, endY = height * 0.8f - 200f, durationMillis = 1_000)
            }
            rule.waitForIdle()
        },
        tap = { row("muchas").performClick() },
        opensWithout = {
            tapAndWait(row("muchas"))
            scrollTheList()
        },
    ),
    Opening(
        row = 7,
        name = "the badge of a malformed row",
        broken = true,
        rests = Rests.DOCKED,
        titled = ACTION_FIX,
        shows = hasText(FIX_HOIST),
        origin = { card("mal") },
        tap = { badge().performClick() },
        opensWithout = {
            tapAndWait(badge())
            writeOutside { it.replace(" - [ ] mal\n", "") }
            waitFor { rows("mal") == 0 }
        },
    ),
    Opening(
        row = 8,
        name = "the list of problems",
        broken = true,
        rests = Rests.TALL,
        titled = PROBLEMS,
        shows = hasText("torcida", substring = true) and hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG)),
        arrive = { waitFor { rule.onAllNodesWithText(ACTION_REVIEW).fetchSemanticsNodes().isNotEmpty() } },
        origin = { bounds(clickable(ACTION_REVIEW)) },
        tap = { clickable(ACTION_REVIEW).performClick() },
        opensWithout = {
            openProblems()
            writeOutside { it.replace(" - [ ] mal", "- [ ] mal").replace("  - [ ] torcida", "\t- [ ] torcida").replace("## 1.dic.mar", "## 01.Dic.Mar") }
            waitFor { rule.onAllNodesWithText(ACTION_REVIEW).fetchSemanticsNodes().isEmpty() }
        },
    ),
    Opening(
        row = 9,
        name = "what corrects an entry",
        broken = true,
        rests = Rests.DOCKED,
        titled = ACTION_FIX,
        shows = hasText(FIX_HOIST),
        arrive = { openProblems() },
        origin = { bounds(fixOf("torcida")) },
        tap = { fixOf("torcida").performClick() },
        opensWithout = { fixOf("torcida").performClick() },
        leavesWithout = { clickable(FIX_HOIST).performClick() },
    ),
    Opening(
        row = 9,
        name = "the confirmation of a heading",
        broken = true,
        rests = Rests.DOCKED,
        titled = ACTION_FIX_HEADING,
        shows = hasText(ACTION_FIX_HEADING) and hasClickAction(),
        arrive = { openProblems() },
        origin = { bounds(fixOf("## 1.dic.mar")) },
        tap = { fixOf("## 1.dic.mar").performClick() },
        opensWithout = { fixOf("## 1.dic.mar").performClick() },
        leavesWithout = { clickable(ACTION_FIX_HEADING).performClick() },
    ),
    Opening(
        row = 10,
        name = "Corregir todo",
        broken = true,
        rests = Rests.DOCKED,
        titled = ACTION_FIX_ALL,
        shows = hasTestTag(FIX_ALL_CONFIRM_TAG),
        arrive = { openProblems() },
        origin = { tagged(FORMAT_FIX_ALL_TAG) },
        tap = { rule.onNodeWithTag(FORMAT_FIX_ALL_TAG).performClick() },
        opensWithout = { rule.onNodeWithTag(FORMAT_FIX_ALL_TAG).performClick() },
        leavesWithout = { rule.onNodeWithTag(FIX_ALL_CONFIRM_TAG).performClick() },
    ),
    Opening(
        row = 11,
        name = "Ver qué pasó",
        rests = Rests.FLOATING,
        titled = ACTION_WHAT_HAPPENED,
        shows = hasText("- [ ] otra", substring = true),
        arrive = { discard() },
        origin = { bounds(clickable(ACTION_WHAT_HAPPENED)) },
        tap = { clickable(ACTION_WHAT_HAPPENED).performClick() },
        opensWithout = { clickable(ACTION_WHAT_HAPPENED).performClick() },
        leavesWithout = { rule.runOnUiThread { viewModel.dismissDiscard() } },
    ),
    Opening(
        row = 11,
        name = "Ver qué pasó in the ritual",
        rests = Rests.FLOATING,
        titled = ACTION_WHAT_HAPPENED,
        shows = hasText("- [ ] otra", substring = true),
        arrive = { inTheRitual() },
        origin = { bounds(clickable(ACTION_WHAT_HAPPENED)) },
        tap = { clickable(ACTION_WHAT_HAPPENED).performClick() },
        opensWithout = { clickable(ACTION_WHAT_HAPPENED).performClick() },
        leavesWithout = { rule.runOnUiThread { viewModel.dismissDiscard() } },
    ),
    Opening(
        row = 12,
        name = "the time of a notification",
        rests = Rests.DOCKED,
        titled = TIME,
        shows = hasText(TIME) and hasClickAction(),
        arrive = { openSettings() },
        origin = { bounds(timeButton()) },
        tap = { timeButton().performClick() },
        reveal = { timeButton().performScrollTo() },
        opensWithout = {
            tapAndWait(timeButton())
            growTheBars(400, 0)
            rule.onNodeWithTag(SETTINGS_PATH_TAG).performScrollTo()
        },
    ),
    Opening(
        row = 13,
        name = "a day of the calendar",
        panes = TwoPanes,
        rests = Rests.FULL,
        titled = null,
        shows = hasText("vieja"),
        arrive = { revealDay(yesterday) },
        surface = { dayView(yesterday) },
        origin = { bounds(cell(yesterday)) },
        tap = { cell(yesterday).performClick() },
        opensWithout = {
            tapAndWait(cell(yesterday))
            described(DESCRIPTION_PREVIOUS_MONTH).performClick()
        },
        staysMarked = true,
        reveal = { revealDay(yesterday) },
    ),
    child("the composer of a subtask", ACTION_ADD_SUBTASK, CONFIRM_TASK),
    child("the composer of a subnote", ACTION_ADD_SUBNOTE, CONFIRM_NOTE),
    Opening(
        row = 16,
        name = "the confirmation of a delete over the edit panel",
        rests = Rests.DOCKED,
        titled = ACTION_DELETE,
        shows = hasTestTag(DELETE_CONFIRM_TAG),
        arrive = { tapAndWait(row("uno")) },
        origin = { bounds(deleteButton()) },
        tap = { deleteButton().performClick() },
        opensWithout = { deleteButton().performClick() },
        leavesWithout = { rule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick() },
    ),
)

/** The window of a form of the app, set before the activity starts. */
internal class ScreenOf(private val panes: PaneLayout) : ExternalResource() {
    override fun before() = RuntimeEnvironment.setQualifiers(if (panes == PaneLayout.TWO) "w933dp-h704dp" else "w411dp-h891dp")
}

/** Every opening in every form of the app that has it, with what a report calls it. */
internal fun everyOpening(): List<Array<Any>> =
    Openings.flatMap { opening -> opening.panes.map { arrayOf(opening, if (it == PaneLayout.TWO) "two panes" else "one pane", it) } }

/**
 * The one table of every opening ([Openings]) against the one mechanism (spec 18 §3.4 and §7: criteria 1 to 3, 19, 23, 26, 29
 * and 30). The walks are the same for all of them; a new opening is a new line of the table.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [36])
class MorphMatrixTest(opening: Any, @Suppress("UNUSED_PARAMETER") where: String, panes: Any) {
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

    /** The app, one tap away from the opening. */
    private fun launch() {
        app.launch(panes, opening.broken, glass = NoBlurGlassBackend)
        opening.arrive(app)
        rule.waitForIdle()
        opening.step(app)
        rule.waitForIdle()
    }

    private fun surface(): Rect? = opening.surface(app)

    private fun origin(): Rect = opening.origin(app)

    private fun open(): Rect {
        opening.tap(app)
        rule.waitForIdle()
        return checkNotNull(surface()) { "it is not open" }
    }

    // ---- Out of its origin and back ----

    private fun isTitled(node: SemanticsNode, title: String?) =
        title != null && anyAround(node) { it.config.getOrNull(SemanticsProperties.PaneTitle) == title }

    /** Everything there is, with where it is, but for what is in [origin] and what closes as it opens. */
    private fun neighbours(origin: Rect? = null): Map<Int, Rect> {
        val own = origin?.inflate(1f)
        return rule.onAllNodes(SemanticsMatcher("anything") { true }).fetchSemanticsNodes()
            .filter { it.layoutInfo.isPlaced && !isTitled(it, opening.leaving) }
            .associate { it.id to it.boundsInRoot }
            .filterValues { it != Rect.Zero && (own == null || !(own.contains(it.topLeft) && own.contains(it.bottomRight - Offset(0.5f, 0.5f)))) }
    }

    private class Frame(val surface: Rect?, val around: Map<Int, Rect>)

    private fun flight(change: () -> Unit): List<Frame> = rule.eachFrame(change = change) { Frame(surface(), neighbours()) }

    private fun assertNothingMoves(what: String, before: Map<Int, Rect>, flight: List<Frame>) {
        flight.forEachIndexed { i, frame ->
            for ((id, place) in before) {
                val now = frame.around[id] ?: continue
                assertTrue("$what, frame $i: something at $place goes to $now", sameBounds(place, now))
            }
        }
    }

    private fun assertRests(rest: Rect) {
        val pane = app.tagged(CONTENT_PANE_TAG)
        when (opening.rests) {
            Rests.DOCKED, Rests.TALL -> {
                assertEquals("docked, as wide as its pane", listOf(pane.left, pane.right, pane.bottom), listOf(rest.left, rest.right, rest.bottom))
                if (opening.rests == Rests.TALL) assertEquals("and as tall", pane.top, rest.top, 1f)
            }
            Rests.FLOATING -> assertTrue("in its pane, and on no edge of it: $rest", pane.deflate(8f).run { contains(rest.topLeft) && contains(rest.bottomRight) })
            Rests.ANCHORED -> assertTrue("in its pane, beside its origin: $rest", rest.width < pane.width && pane.contains(rest.center))
            Rests.FULL -> assertBounds("its whole pane", pane, rest)
        }
        app.waitFor { rule.onAllNodes(opening.shows).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun itComesOutOfItsOriginAndGoesBackToIt() {
        launch()
        val from = origin()
        val around = neighbours(from)
        assertTrue("there is something around", around.size > 3)

        val out = flight { opening.tap(app) }
        val rest = checkNotNull(surface()) { "it is not open" }
        assertBounds("the first frame is the origin", from, out.firstNotNullOf { it.surface })
        assertBounds("the last one is where it rests", rest, checkNotNull(out.last().surface))
        assertRests(rest)
        assertTrue("it takes a while", out.mapNotNull { it.surface }.count { !sameBounds(it, rest, 4f) } > 3)
        assertNothingMoves("opening", around, out)

        // Its origin is somewhere else by the time it closes.
        app.growTheBars(24, 24)
        opening.reveal(app)
        val open = neighbours(opening.returnsTo?.takeIf { opening.rests != Rests.FULL }?.invoke(app)).filterKeys { it in around }
        val full = checkNotNull(surface())
        val back = flight { app.back() }
        val closing = back.mapNotNull { it.surface }
        assertNull("it is gone", surface())
        val to = opening.returnsTo?.invoke(app)
        if (to == null) {
            assertFades(full, back.map { it.surface })
        } else {
            assertBounds("the last frame is the origin, where it is now", to, closing.last(), tolerance = 2f)
            assertTrue("it takes a while", closing.count { !sameBounds(it, full, 4f) } > 3)
            if (opening.leaving == null) assertTrue("the origin has moved: $from, $to", !sameBounds(from, to))
        }
        assertNothingMoves("closing", open, back)
    }

    // ---- With no origin ----

    /** What fades does not go anywhere: it is at [rest] in every one of [frames], only smaller, and then is not. */
    private fun assertFades(rest: Rect, frames: List<Rect?>) {
        val seen = frames.filterNotNull()
        assertTrue("there is a fade", seen.size > 3)
        seen.forEachIndexed { i, it ->
            val scale = it.width / rest.width
            assertTrue("in frame $i it is $scale as wide", scale in (MorphTokens.FADE_SCALE - 0.01f)..1.01f)
            assertEquals("in frame $i: x", rest.center.x, it.center.x, 1.5f)
            assertEquals("in frame $i: y", rest.center.y, it.center.y, 1.5f)
        }
        assertTrue("it ends smaller", seen.last().width < rest.width - 4f)
        assertNull("it is gone", frames.last())
    }

    @Test
    fun withItsOriginGoneItFadesWithTheShortScale() {
        launch()
        opening.opensWithout(app)
        rule.waitForIdle()
        val rest = checkNotNull(surface()) { "it is not open" }

        rule.mainClock.autoAdvance = false
        opening.leavesWithout(app)
        // No frame goes by while other threads still have something to do.
        val seen = List(60) {
            app.settle()
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            surface()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertFades(rest, seen)
    }

    // ---- Reduce motion ----

    @Test
    fun withReduceMotionNothingMoves() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launch()
        val out = rule.eachFrame(change = { opening.tap(app) }, read = ::surface)
        val rest = checkNotNull(surface()) { "it is not open" }
        val back = rule.eachFrame(change = { app.back() }, read = ::surface)
        (out + back).filterNotNull().forEachIndexed { i, it -> assertBounds("frame $i", rest, it, tolerance = 0.5f) }
        assertNull("it is gone", back.last())
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        val lasts = back.count { it != null }
        assertTrue("it closes in $lasts frames", lasts in fade..fade + 4)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withReduceMotionItOpensInTheShortFade() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launch()
        val before = windowPixels(rule.activity)
        val seen = rule.eachFrame(frames = 24, change = { opening.tap(app) }) { windowPixels(rule.activity) }
        val points = grid(checkNotNull(surface()).deflate(4f), 8f)
        fun apart(a: Bitmap, b: Bitmap) = points.sumOf { far(a.at(it), b.at(it)).toDouble() } / points.size
        val whole = apart(before, seen.last())
        assertTrue("there is something to see: $whole", whole > 0.005)
        val lasts = seen.indexOfFirst { apart(it, seen.last()) < whole * 0.02 } + 1
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        assertTrue("it is there in $lasts frames", lasts in fade..fade + 4)
    }

    // ---- What its scrim covers, and its origin ----

    private fun Bitmap.at(point: Offset): Color = Color(getPixel(point.x.toInt().coerceIn(0, width - 1), point.y.toInt().coerceIn(0, height - 1)))

    private fun far(a: Color, b: Color): Float = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    /** A point every [step] pixels of [area]. */
    private fun grid(area: Rect, step: Float): List<Offset> =
        generateSequence(area.top) { it + step }.takeWhile { it < area.bottom }
            .flatMap { y -> generateSequence(area.left) { it + step }.takeWhile { it < area.right }.map { x -> Offset(x, y) } }
            .toList()

    private fun Color.dimmed(): Color = (1 - MorphTokens.SCRIM_ALPHA).let { Color(red * it, green * it, blue * it) }

    /**
     * A row of the sidebar that nothing here selects, or null on one pane. Read before anything opens: under a sheet the
     * sidebar has no nodes for accessibility services, so none to find it by (review WR-01).
     */
    private fun sidebarRow(): Rect? = if (panes == PaneLayout.ONE) {
        null
    } else {
        bounds(rule.onAllNodes(hasAnyAncestor(hasTestTag(NAV_SIDEBAR_TAG)) and hasText("Terminadas")).onFirst())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun whatItCoversIsDimmedAndNothingElse() {
        app.launch(panes, opening.broken, glass = NoBlurGlassBackend)
        app.growTheBars(if (opening.rests == Rests.TALL) 120 else 48, 48)
        rule.waitForIdle()
        val sidebarRow = sidebarRow()
        opening.arrive(app)
        rule.waitForIdle()
        val before = windowPixels(rule.activity)
        val pane = app.tagged(CONTENT_PANE_TAG)
        opening.step(app)
        rule.waitForIdle()
        val from = origin()
        val place = open()
        val during = windowPixels(rule.activity)

        val covered = grid(pane.deflate(1f), 6f).filterNot { place.inflate(1f).contains(it) || from.inflate(2f).contains(it) }
        if (opening.hasScrim) {
            val (beside, clear) = covered.partition { place.inflate(SHADOW).contains(it) }
            assertTrue("it covers something: ${clear.size}", clear.size > 50)
            val off = clear.filter { far(before.at(it).dimmed(), during.at(it)) > 0.03f }
            assertTrue("${off.size} points of ${clear.size} are not as dimmed: ${off.take(5)}", off.isEmpty())
            assertTrue("no lighter in its shadow", beside.none { point -> before.at(point).dimmed().let { during.at(point).green > it.green + 0.05f } })
        } else {
            assertEquals("no scrim", 0, app.count(SHEET_SCRIM_TAG))
        }
        val lightest = grid(place, 1f).maxOf { during.at(it).green }
        assertTrue("it is not dimmed itself: $lightest", lightest > 0.75f)
        sidebarRow?.let { row ->
            val changed = grid(row, 2f).maxOf { far(before.at(it), during.at(it)) }
            assertTrue("the sidebar is as it was: $changed", changed < 0.02f)
        }

        app.back()
        rule.waitForIdle()
        val after = windowPixels(rule.activity)
        // All of it, its origin too.
        val changed = grid(bounds(rule.onRoot()).deflate(1f), 3f).filter { far(before.at(it), after.at(it)) > 0.02f }
        assertTrue("closed, all is as it was but for ${changed.size} points: ${changed.take(5)}", changed.isEmpty())
    }

    /** How much there is to see in [area]: how far from the first of its points the farthest is. */
    private fun Bitmap.contrast(area: Rect): Float = grid(area.deflate(2f), 1f).map { at(it) }.let { points -> points.maxOf { far(it, points.first()) } }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun itsOriginIsNotDrawnWhileItIsOpen() {
        launch()
        val from = origin()
        val before = windowPixels(rule.activity).contrast(from)
        assertTrue("there is something to see: $before", before > 0.2f)

        // In its first frames all there is in the place of the origin is what opens, with nothing on it yet.
        val out = rule.eachFrame(frames = 40, change = { opening.tap(app) }) { surface() to windowPixels(rule.activity).contrast(from) }
        val rest = checkNotNull(surface())
        if (opening.staysMarked) {
            assertTrue("the cell of a day stays as it is (ADR-208)", out.last().second > before * 0.5f)
            return
        }
        val least = out.filter { it.first != null }.minOf { it.second }
        assertTrue("its origin is not drawn: $least, and $before before", least < before * 0.45f)
        if (!rest.overlaps(from)) assertTrue("nor once it is open: ${out.last().second}", out.last().second < before * 0.45f)
    }

    // ---- Half way, the activity is recreated ----

    /** The clock stops [count] frames after [change]. */
    private fun midFlight(count: Int, change: () -> Unit) {
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        change()
        repeat(count) { app.oneFrame() }
    }

    private fun runAgain() {
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    private fun assertOpenAfterARecreationAsItOpens(next: PaneLayout) {
        launch()
        midFlight(6) { opening.tap(app) }
        val cut = checkNotNull(surface()) { "it is not opening" }
        app.recreateOneFrame(next)
        val seen = List(30) { surface().also { app.oneFrame() } }
        runAgain()
        val rest = checkNotNull(surface()) { "it is not open" }
        assertTrue("it was half way: $cut, to $rest", !sameBounds(cut, rest, 4f))
        // What is beside its origin is not seen until that has been laid out.
        val there = if (opening.rests == Rests.ANCHORED) seen.drop(3) else seen
        seen.filterNotNull().forEachIndexed { i, frame -> assertBounds("it does not move after it, frame $i", rest, frame, 0.5f) }
        assertTrue("it is always there", there.none { it == null })
        assertRests(rest)

        app.back()
        rule.waitForIdle()
        assertNull("and it can be closed", surface())
    }

    private fun assertClosedAfterARecreationAsItCloses(next: PaneLayout) {
        launch()
        val scrims = app.count(SHEET_SCRIM_TAG)
        open()
        midFlight(5) { app.back() }
        assertNotNull("it is closing", surface())
        app.recreateOneFrame(next)
        repeat(30) { i ->
            assertNull("it is not there, frame $i", surface())
            assertTrue("nor its scrim, frame $i", app.count(SHEET_SCRIM_TAG) <= scrims)
            app.oneFrame()
        }
        runAgain()
        assertNull(surface())
    }

    @Test
    fun recreatedAsItOpensItIsOpen() = assertOpenAfterARecreationAsItOpens(panes)

    @Test
    fun recreatedAsItClosesItIsClosed() = assertClosedAfterARecreationAsItCloses(panes)

    private val other = if (this.panes == PaneLayout.ONE) PaneLayout.TWO else PaneLayout.ONE

    @Test
    fun foldedAsItOpensItIsOpen() {
        if (opening.panes.size == 2) assertOpenAfterARecreationAsItOpens(other)
    }

    @Test
    fun foldedAsItClosesItIsClosed() {
        if (opening.panes.size == 2) assertClosedAfterARecreationAsItCloses(other)
    }
}
