package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.components.ACTION_CLOSE
import dev.tonatiuham.dotmark.ui.components.ACTION_WHAT_HAPPENED
import dev.tonatiuham.dotmark.ui.components.DISCARD_BANNER_TEXT
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.settings.SettingsCallbacks
import dev.tonatiuham.dotmark.ui.settings.SettingsScreen
import dev.tonatiuham.dotmark.ui.sheets.ACTION_ADD_SUBNOTE
import dev.tonatiuham.dotmark.ui.sheets.ACTION_ADD_SUBTASK
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.CONFIRM_NOTE
import dev.tonatiuham.dotmark.ui.sheets.CONFIRM_TASK
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_HOIST
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_LIST_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/** "Guardar hora": the button of the time picker and its spoken title. */
private const val TIME = "Guardar hora"

/** The spoken title of the edit panel. */
private const val EDIT = "Guardar cambios"

/** The spoken title of the list of problems, the button of its banner and the one of each problem. */
private const val PROBLEMS = "Problemas de formato"
private const val REVIEW = "Revisar"
private const val FIX = "Corregir"

/** The room around the panel of "Ver qué pasó", and the widest it gets. The tests have one pixel for each dp. */
private const val AROUND = 16f
private const val WIDEST = 560f

/**
 * The panels that are left (spec 18 §3.4): "Ver qué pasó" (row 11), over the lists and in the ritual, and the time picker of
 * the settings (row 12). Each comes out of its button and goes back to it. And the composer of a child (row 15), which comes out of
 * a button of the edit panel as that one closes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = OUTER_SCREEN)
class MorphPanelsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var app: LaunchedApp
    private lateinit var original: String

    private val viewModel: AppViewModel get() = app.viewModel

    private fun launch(panes: PaneLayout = PaneLayout.ONE, vararg after: String) {
        app = rule.launchApp(folder, panes, tasks = listOf("uno", "dos"), after = after.toList())
        original = app.file.readText()
    }

    private fun set(change: () -> Unit) {
        rule.runOnUiThread(change)
        rule.waitForIdle()
    }

    private fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun clickable(text: String) = rule.onNode(hasText(text) and hasClickAction())

    private fun tapScrim() {
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput { click(topCenter) }
    }

    private fun back(event: OnBackPressedDispatcher.() -> Unit = { onBackPressed() }) =
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.event() }

    private fun at(progress: Float) = BackEventCompat(0f, 400f, progress, BackEventCompat.EDGE_LEFT)

    /** A back gesture that gets as far as 0.8 and stays there. */
    private fun drag() {
        back { dispatchOnBackStarted(at(0f)) }
        rule.waitForIdle()
        back { dispatchOnBackProgressed(at(0.8f)) }
        rule.waitForIdle()
    }

    private fun frames(count: Int) = repeat(count) {
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
    }

    private fun assertNothingWritten() = assertEquals("nothing is written", original, app.file.readText())

    /** What fades does not go anywhere: it is at [rest] in every one of [frames], only smaller, and then is not. */
    private fun assertFades(what: String, rest: Rect, frames: List<Rect?>) {
        val seen = frames.filterNotNull()
        seen.forEachIndexed { i, it ->
            val scale = it.width / rest.width
            assertTrue("$what in frame $i is $scale as wide", scale in (MorphTokens.FADE_SCALE - 0.01f)..1.01f)
            assertEquals("$what in frame $i: x", rest.center.x, it.center.x, 1.5f)
            assertEquals("$what in frame $i: y", rest.center.y, it.center.y, 1.5f)
        }
        assertTrue("$what ends smaller", seen.last().width < rest.width - 4f)
        assertNull("$what is gone", frames.last())
    }

    /**
     * What is titled [title] comes out of [button] and, left in each of [ways], goes back to it, and nothing that has to be
     * [still] moves. Says where it is when it is open.
     */
    private fun assertIsItsButton(
        title: String,
        button: () -> Rect,
        open: () -> Unit,
        ways: List<Pair<String, () -> Unit>>,
        still: () -> List<Rect>,
    ): Rect {
        val from = button()
        val around = still()
        var rest = Rect.Zero

        class Seen(val panel: Rect?, val around: List<Rect>)
        fun fly(change: () -> Unit) = rule.eachFrame(change = change) { Seen(rule.surfaceBounds(title), still()) }
        for ((way, leave) in ways) {
            val opening = fly(open)
            rest = checkNotNull(rule.surfaceBounds(title)) { "$way: it is not open" }
            assertBounds("$way: the first frame is the button", from, opening.firstNotNullOf { it.panel })
            assertBounds("$way: the last one is at its place", rest, checkNotNull(opening.last().panel))

            val closing = fly(leave)
            assertBounds("$way: the last frame is the button", from, closing.mapNotNull { it.panel }.last(), tolerance = 2f)
            assertNull("$way: it is gone", rule.surfaceBounds(title))
            (opening + closing).forEachIndexed { i, seen -> assertEquals("$way: nothing around moves, frame $i", around, seen.around) }
        }
        assertBounds("the button is where it was", from, button())
        return rest
    }

    // ---- "Ver qué pasó" ----

    private val discarded = DiscardInfo(
        attempted = AttemptedAction(ActionKind.CANCEL, "- [ ] uno"),
        lineBefore = listOf("- [ ] uno"),
        lineNow = listOf("- [ ] uno editada"),
        reason = DiscardReason.TARGET_CHANGED,
    )

    /** A write is discarded, and the notice says so. */
    private fun discard() = set { viewModel.handle(UseCaseResult.Warn(discarded)) }

    private fun whatHappened(): Rect? = rule.surfaceBounds(ACTION_WHAT_HAPPENED)

    private fun openWhatHappened(): Rect {
        clickable(ACTION_WHAT_HAPPENED).performClick()
        rule.waitForIdle()
        return checkNotNull(whatHappened()) { "the panel is not open" }
    }

    private fun assertWhatHappenedIsItsButton(vararg still: () -> Rect) {
        val pane = tagged(CONTENT_PANE_TAG)
        val rest = assertIsItsButton(
            ACTION_WHAT_HAPPENED,
            button = { clickable(ACTION_WHAT_HAPPENED).fetchSemanticsNode().boundsInRoot },
            open = { clickable(ACTION_WHAT_HAPPENED).performClick() },
            ways = listOf(
                ACTION_CLOSE to { clickable(ACTION_CLOSE).performClick() },
                "the scrim" to ::tapScrim,
                "back" to { back() },
            ),
            still = { still.map { it() } },
        )
        assertEquals("in the middle of its pane", pane.center.x, rest.center.x, 1f)
        assertEquals("at most 560 dp wide", min(WIDEST, pane.width - 2 * AROUND), rest.width, 1f)
        assertEquals("over the bottom of its pane", pane.bottom - AROUND, rest.bottom, 1f)
        assertFalse(viewModel.discardOpen.value)
        assertNotNull("the notice stays", viewModel.discard.value)
        assertNothingWritten()
    }

    private val notice = { rule.onNodeWithText(DISCARD_BANNER_TEXT).fetchSemanticsNode().boundsInRoot }

    private fun assertWhatHappenedIsItsButtonOverTheList(panes: PaneLayout) {
        launch(panes)
        discard()
        assertWhatHappenedIsItsButton({ tagged(SHELL_TITLE_TAG) }, notice)
    }

    @Test
    fun verQuePasoIsItsButtonGrownAndGoesBackToIt() = assertWhatHappenedIsItsButtonOverTheList(PaneLayout.ONE)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun verQuePasoIsItsButtonGrownAndGoesBackToItOnTwoPanes() = assertWhatHappenedIsItsButtonOverTheList(PaneLayout.TWO)

    private val yesterday = arrayOf("", dayHeading(LocalDate.of(2026, 12, 1)), "- [ ] vieja")

    private fun openRitual() {
        set { viewModel.openRitual() }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(RITUAL_CARD_TAG).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun assertWhatHappenedIsItsButtonInTheRitual(panes: PaneLayout) {
        launch(panes, *yesterday)
        openRitual()
        discard()
        assertWhatHappenedIsItsButton({ tagged(RITUAL_CARD_TAG) }, notice)
        assertEquals("still in the ritual", Screen.Ritual, viewModel.screen.value)
    }

    @Test
    fun verQuePasoIsItsButtonGrownInTheRitualToo() = assertWhatHappenedIsItsButtonInTheRitual(PaneLayout.ONE)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun verQuePasoIsItsButtonGrownInTheRitualTooOnTwoPanes() = assertWhatHappenedIsItsButtonInTheRitual(PaneLayout.TWO)

    @Test
    fun withItsNoticeGoneVerQuePasoFades() {
        launch()
        discard()
        val rest = openWhatHappened()
        assertFades("the panel", rest, rule.eachFrame(change = { rule.runOnUiThread { viewModel.dismissDiscard() } }) { whatHappened() })
    }

    @Test
    fun theBackGestureMovesVerQuePasoAndClosesIt() {
        launch()
        discard()
        val rest = openWhatHappened()
        drag()
        assertTrue("it follows the finger", checkNotNull(whatHappened()).width < rest.width - 4f)
        back { dispatchOnBackCancelled() }
        rule.waitForIdle()
        assertBounds("let go early it stays", rest, checkNotNull(whatHappened()))
        drag()
        back()
        rule.waitForIdle()
        assertNull("let go late it closes", whatHappened())
        assertFalse(viewModel.discardOpen.value)
    }

    @Test
    fun aTapThatTurnsTheCloseOfVerQuePasoRoundOpensItAgain() {
        launch()
        discard()
        val rest = openWhatHappened()
        val ways = listOf<Pair<String, () -> Unit>>("beside it" to ::tapScrim, "on $ACTION_CLOSE" to { clickable(ACTION_CLOSE).performClick() })
        for ((where, tap) in ways) {
            rule.mainClock.autoAdvance = false
            tapScrim()
            frames(6)
            assertTrue("$where: it is closing", checkNotNull(whatHappened()).width < rest.width)
            tap()
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            assertBounds("a tap $where opens it again", rest, checkNotNull(whatHappened()) { "$where: it is gone" })
            assertTrue(viewModel.discardOpen.value)
        }
    }

    /** For a moment both screens are there, each with the panel: the one that goes does not take it with it. */
    @Test
    fun verQuePasoStaysOpenWhenTheRitualUnderItEnds() {
        launch(after = yesterday)
        openRitual()
        discard()
        openWhatHappened()
        set { viewModel.navigate(Screen.Home) }
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().size == 1 &&
                rule.onAllNodesWithTag(RITUAL_CARD_TAG).fetchSemanticsNodes().isEmpty()
        }
        rule.waitForIdle()
        assertTrue(viewModel.discardOpen.value)
        assertNotNull("it is there", whatHappened())

        back()
        rule.waitForIdle()
        assertNull("and back closes it", whatHappened())
        assertFalse(viewModel.discardOpen.value)
        assertEquals(0, rule.onAllNodesWithTag(SHEET_SCRIM_TAG).fetchSemanticsNodes().size)
    }

    // ---- The time picker ----

    private fun timeButton(kind: NotificationKind = NotificationKind.NIGHT) =
        rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + kind.name)

    private fun picker(): Rect? = rule.surfaceBounds(TIME)

    private fun openSettings() {
        set { viewModel.openSettings() }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SETTINGS_SCREEN_TAG).fetchSemanticsNodes().isNotEmpty() }
        timeButton().performScrollTo()
        rule.waitForIdle()
    }

    private fun openPicker(kind: NotificationKind = NotificationKind.NIGHT): Rect {
        timeButton(kind).performScrollTo().performClick()
        rule.waitForIdle()
        return checkNotNull(picker()) { "the picker is not open" }
    }

    private fun assertThePickerIsItsButton(panes: PaneLayout) {
        launch(panes)
        openSettings()
        val pane = tagged(CONTENT_PANE_TAG)
        val rest = assertIsItsButton(
            TIME,
            button = { timeButton().fetchSemanticsNode().boundsInRoot },
            open = { timeButton().performClick() },
            ways = listOf("the scrim" to ::tapScrim, "back" to { back() }),
            still = { listOf(timeButton(NotificationKind.AFTERNOON).fetchSemanticsNode().boundsInRoot, tagged(SETTINGS_SCREEN_TAG)) },
        )
        assertEquals("docked at the bottom", pane.bottom, rest.bottom, 1f)
        assertEquals("as wide as its pane", pane.left to pane.right, rest.left to rest.right)
        assertEquals("still in the settings", Screen.Settings, viewModel.screen.value)
        assertNothingWritten()
    }

    @Test
    fun theTimePickerIsItsButtonGrownAndGoesBackToIt() = assertThePickerIsItsButton(PaneLayout.ONE)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theTimePickerIsItsButtonGrownAndGoesBackToItOnTwoPanes() = assertThePickerIsItsButton(PaneLayout.TWO)

    @Test
    fun theBackGestureClosesThePickerAndThenTheSettings() {
        launch()
        openSettings()
        val rest = openPicker()
        drag()
        assertTrue("it follows the finger", checkNotNull(picker()).width < rest.width - 4f)
        back { dispatchOnBackCancelled() }
        rule.waitForIdle()
        assertBounds("let go early it stays", rest, checkNotNull(picker()))
        drag()
        back()
        rule.waitForIdle()
        assertNull("let go late it closes", picker())
        assertEquals(Screen.Settings, viewModel.screen.value)

        back()
        rule.waitForIdle()
        assertEquals("and the next one leaves the settings", Screen.Home, viewModel.screen.value)
    }

    /** The settings on their own, with what they store. */
    private class Stored {
        var settings by mutableStateOf(AppSettings())
        val times = mutableListOf<Pair<NotificationKind, LocalTime>>()

        fun store(kind: NotificationKind, time: LocalTime) {
            times += kind to time
            settings = settings.copy(notifications = settings.notifications.map { if (it.kind == kind) it.copy(time = time) else it })
        }

        fun hour(kind: NotificationKind): Int = settings.notification(kind).time.hour
    }

    @Composable
    private fun ShowSettings(stored: Stored) = MorphHost {
        SettingsScreen(
            settings = stored.settings,
            activePath = null,
            recentFiles = emptyList(),
            message = null,
            storageGranted = true,
            notificationsBlocked = false,
            callbacks = SettingsCallbacks(onNotificationTime = stored::store),
        )
    }

    private fun choose(hour: Int) {
        rule.onNodeWithContentDescription("$hour hours").performClick()
        rule.waitForIdle()
        assertShows(hour)
    }

    private fun assertShows(hour: Int) {
        rule.onNode(hasContentDescription("Select hour") and hasContentDescription("$hour hours")).assertExists()
    }

    @Test
    fun guardarHoraStoresTheTimeOnceAndAnyOtherWayStoresNothing() {
        val stored = Stored()
        rule.setContent { ShowSettings(stored) }
        val ways = listOf<Pair<String, () -> Unit>>("the scrim" to ::tapScrim, "back" to { back() })
        for ((way, leave) in ways) {
            openPicker()
            assertShows(stored.hour(NotificationKind.NIGHT))
            choose(8)
            leave()
            rule.waitForIdle()
            assertNull("$way: it is closed", picker())
            assertEquals("$way stores nothing", emptyList<Any>(), stored.times)
        }

        openPicker()
        assertShows(stored.hour(NotificationKind.NIGHT))
        choose(8)
        val place = clickable(TIME).fetchSemanticsNode().boundsInRoot.center
        rule.mainClock.autoAdvance = false
        repeat(2) { rule.onRoot().performTouchInput { click(place) } }
        frames(3)
        rule.onRoot().performTouchInput { click(place) }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals("it is stored once", listOf(NotificationKind.NIGHT to LocalTime.of(8, 0)), stored.times)
        assertNull("it is closed", picker())

        openPicker()
        assertShows(8)
        back()
        rule.waitForIdle()
        openPicker(NotificationKind.AFTERNOON)
        assertShows(stored.hour(NotificationKind.AFTERNOON))
        assertEquals(1, stored.times.size)
    }

    @Test
    fun aSecondQuickTapOnTheTimeButtonStoresNothing() {
        val stored = Stored()
        rule.setContent { ShowSettings(stored) }
        val place = timeButton().performScrollTo().fetchSemanticsNode().boundsInRoot.center
        for (between in listOf(0, 1, 2, 4, 6, 8, 10, 14)) {
            rule.mainClock.autoAdvance = false
            rule.onRoot().performTouchInput { click(place) }
            frames(between)
            rule.onRoot().performTouchInput { click(place) }
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            assertEquals("after $between frames", emptyList<Any>(), stored.times)
            if (picker() != null) back()
            rule.waitForIdle()
        }
    }

    @Test
    fun aPickerThatClosesOpensAgainWithTheHourItHad() {
        val stored = Stored()
        rule.setContent { ShowSettings(stored) }
        val rest = openPicker()
        choose(8)
        rule.mainClock.autoAdvance = false
        tapScrim()
        frames(6)
        assertTrue("it is closing", checkNotNull(picker()).width < rest.width)
        tapScrim()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertBounds("it is open again", rest, checkNotNull(picker()))
        assertShows(8)
        assertEquals(emptyList<Any>(), stored.times)
    }

    /** A fold recreates everything: the picker that is open keeps its hour, and the next one starts from what is stored. */
    @Test
    fun afterAFoldThePickerOfAnotherOpeningShowsTheStoredTime() {
        val stored = Stored()
        val restoration = StateRestorationTester(rule)
        restoration.setContent { ShowSettings(stored) }
        openPicker()
        choose(8)

        restoration.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        assertNotNull("it is open", picker())
        assertShows(8)
        back()
        rule.waitForIdle()
        for (kind in listOf(NotificationKind.NIGHT, NotificationKind.AFTERNOON)) {
            openPicker(kind)
            assertShows(stored.hour(kind))
            back()
            rule.waitForIdle()
        }
        assertEquals(emptyList<Any>(), stored.times)
    }

    // ---- The composer of a child ----

    private fun editPanel(): Rect? = rule.surfaceBounds(EDIT)

    private fun rowOf(text: String) = rule.onAllNodes(hasAnyAncestor(hasTestTag(SHELL_LIST_TAG)) and hasClickAction() and hasText(text)).onFirst()

    /** Opens the edit panel of the first entry. */
    private fun openEdit(): Rect {
        rowOf("uno").performClick()
        rule.waitForIdle()
        return checkNotNull(editPanel()) { "the edit panel is not open" }
    }

    /** What is on the screen in one frame. */
    private class Seen(val edit: Rect?, val composer: Rect?)

    private fun fly(composer: String, change: () -> Unit): List<Seen> =
        rule.eachFrame(change = change) { Seen(editPanel(), rule.surfaceBounds(composer)) }

    /** A child of the first entry: the action that opens its composer, what the composer is titled, and the line it writes. */
    private class ChildCase(val action: String, val kind: NewEntryKind, val composer: String, val line: String)

    private val children = listOf(
        ChildCase(ACTION_ADD_SUBTASK, NewEntryKind.TASK, CONFIRM_TASK, "\t- [ ] hija"),
        ChildCase(ACTION_ADD_SUBNOTE, NewEntryKind.NOTE, CONFIRM_NOTE, "\t- hija"),
    )

    private fun assertTheChildComposerIsBornFromItsButton(case: ChildCase, panes: PaneLayout) {
        launch(panes)
        val place = rowOf("uno").fetchSemanticsNode().boundsInRoot
        val edit = openEdit()
        val button = clickable(case.action).fetchSemanticsNode().boundsInRoot

        fun open(): Rect {
            val opening = fly(case.composer) { clickable(case.action).performClick() }
            val rest = checkNotNull(rule.surfaceBounds(case.composer)) { "the composer is not open" }
            assertBounds("the first frame is the button", button, opening.firstNotNullOf { it.composer })
            assertBounds("the last one is at its place", rest, checkNotNull(opening.last().composer))
            assertFades("the edit panel", edit, opening.map { it.edit })
            return rest
        }
        val rest = open()
        val pane = tagged(CONTENT_PANE_TAG)
        assertEquals("docked, as wide as its pane", listOf(pane.left, pane.right, pane.bottom), listOf(rest.left, rest.right, rest.bottom))
        val state = checkNotNull(viewModel.composer.value)
        assertEquals("its kind and its parent", case.kind to "uno", state.kind to state.parent?.row?.text)
        assertNull("the edit panel is closed", viewModel.editTarget.value)

        // Its origin is gone with the edit panel.
        assertFades("the composer", rest, fly(case.composer) { back() }.map { it.composer })
        assertEquals("the row is in its gap", place, rowOf("uno").fetchSemanticsNode().boundsInRoot)
        assertEquals(0, rule.onAllNodesWithTag(SHEET_SCRIM_TAG).fetchSemanticsNodes().size)
        assertNothingWritten()

        openEdit()
        open()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")
        val confirm = tagged(COMPOSER_CONFIRM_TAG).center
        rule.mainClock.autoAdvance = false
        repeat(2) { rule.onRoot().performTouchInput { click(confirm) } }
        frames(3)
        rule.onRoot().performTouchInput { click(confirm) }
        rule.mainClock.autoAdvance = true
        // Asking what is on the screen first lets the main thread run.
        rule.waitUntil(5_000) { rule.surfaceBounds(case.composer) == null && !viewModel.busy.value && viewModel.composer.value == null }
        rule.waitForIdle()
        assertEquals("one child, once", original.replace("- [ ] uno\n", "- [ ] uno\n${case.line}\n"), app.file.readText())
    }

    @Test
    fun theChildComposerIsBornFromItsButton() = assertTheChildComposerIsBornFromItsButton(children[0], PaneLayout.ONE)

    @Test
    fun theComposerOfASubnoteIsBornFromItsButtonToo() = assertTheChildComposerIsBornFromItsButton(children[1], PaneLayout.ONE)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theChildComposerIsBornFromItsButtonOnTwoPanes() = assertTheChildComposerIsBornFromItsButton(children[0], PaneLayout.TWO)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theRowIsSeenAgainWhenTheChildComposerCloses() {
        launch()
        val place = rowOf("uno").fetchSemanticsNode().boundsInRoot
        fun row(): Bitmap = Bitmap.createBitmap(windowPixels(rule.activity), place.left.toInt(), place.top.toInt(), place.width.toInt(), place.height.toInt())
        val before = row()
        openEdit()
        clickable(ACTION_ADD_SUBTASK).performClick()
        rule.waitForIdle()
        assertFalse("the composer dims it", before.sameAs(row()))
        back()
        rule.waitForIdle()
        assertTrue("it is as it was", before.sameAs(row()))
    }

    /** Wherever the composer is in its flight, and wherever the edit panel is in its own, it opens and closes as at rest. */
    @Test
    fun theChildComposerOpensAndClosesInTheMiddleOfAFlight() {
        launch()
        val edit = openEdit()
        val button = clickable(ACTION_ADD_SUBTASK).fetchSemanticsNode().boundsInRoot.center
        clickable(ACTION_ADD_SUBTASK).performClick()
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(CONFIRM_TASK))
        back()
        rule.waitForIdle()

        var opened = 0
        for (after in listOf(0, 1, 2, 4, 8, 14)) {
            // It closes before it has opened.
            assertBounds("the edit panel", edit, openEdit())
            rule.mainClock.autoAdvance = false
            rule.onRoot().performTouchInput { click(button) }
            frames(after)
            back()
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            assertEquals("after $after frames nothing is open", listOf(null, null), listOf(editPanel(), rule.surfaceBounds(CONFIRM_TASK)))
            assertEquals(0, rule.onAllNodesWithTag(SHEET_SCRIM_TAG).fetchSemanticsNodes().size)

            // It opens before the edit panel has: the tap is on "Añadir subtarea" where it is at that frame. Where it will rest
            // is, in the middle of the flight, on whatever of the panel passes there, which with the home blocks (ADR-248) can
            // be another button of it, seen already.
            rule.mainClock.autoAdvance = false
            rowOf("uno").performClick()
            frames(after + 14)
            val now = clickable(ACTION_ADD_SUBTASK).fetchSemanticsNode().boundsInRoot.center
            rule.onRoot().performTouchInput { click(now) }
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            if (viewModel.composer.value != null) {
                opened++
                assertBounds("after $after frames the composer is at its place", rest, checkNotNull(rule.surfaceBounds(CONFIRM_TASK)))
                assertNull("and the edit panel is gone", editPanel())
            }
            // A tap on what is not seen yet does nothing, and one beside the panel, which is still small, closes it.
            if (viewModel.composer.value != null || viewModel.editTarget.value != null) back()
            rule.waitForIdle()
            assertNull(editPanel())
            assertNull(rule.surfaceBounds(CONFIRM_TASK))
        }
        assertTrue("the composer opened in the middle of a flight $opened times", opened >= 2)
        assertNothingWritten()
    }

    @Test
    fun withReduceMotionTheChildComposerAndTheEditPanelOnlyFade() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launch()
        val edit = openEdit()
        val opening = fly(CONFIRM_TASK) { clickable(ACTION_ADD_SUBTASK).performClick() }
        val rest = checkNotNull(rule.surfaceBounds(CONFIRM_TASK))
        val closing = fly(CONFIRM_TASK) { back() }
        opening.mapNotNull { it.edit }.forEach { assertBounds("the edit panel does not move", edit, it, tolerance = 0.5f) }
        (opening + closing).mapNotNull { it.composer }.forEach { assertBounds("the composer does not move", rest, it, tolerance = 0.5f) }
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        val lasts = listOf(opening.count { it.edit != null }, closing.count { it.composer != null })
        lasts.forEach { assertTrue("$lasts frames", it in fade..fade + 4) }
        assertNull(opening.last().edit)
        assertNull(closing.last().composer)
    }

    // ---- All of them together ----

    /** Every panel of the app is a [MorphSurface]: nothing calls the old sheet. */
    @Test
    fun noSheetIsLeftOutsideTheMechanism() {
        val sources = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.toList()
        assertTrue("there is something to look at", sources.any { it.name == "AppRoot.kt" })
        val callers = sources.filter { source ->
            val code = source.readText().replace(Regex("/\\*[\\s\\S]*?\\*/"), "").replace(Regex("//[^\n]*"), "")
            source.name != "GlassSheet.kt" && Regex("""\bGlassSheet\s*\(""").containsMatchIn(code)
        }
        assertEquals(emptyList<String>(), callers.map { it.name })
    }

    private fun problems(): Rect? = rule.surfaceBounds(PROBLEMS)

    private fun assertNothingIsOpen(after: String) {
        rule.waitForIdle()
        assertEquals("$after: nothing is open", emptyList<Rect>(), listOfNotNull(editPanel(), whatHappened(), problems()))
        assertEquals("$after: no scrim is left", 0, rule.onAllNodesWithTag(SHEET_SCRIM_TAG).fetchSemanticsNodes().size)
    }

    private fun waitForWrite(done: () -> Boolean) {
        rule.waitUntil(5_000) {
            // Asking what is on the screen first lets the main thread run.
            rule.onAllNodesWithTag(SHEET_SCRIM_TAG).fetchSemanticsNodes()
            !viewModel.busy.value && done()
        }
        rule.waitForIdle()
    }

    private fun click(text: String) {
        clickable(text).performClick()
        rule.waitForIdle()
    }

    /** "Corregir" of the only problem in the list; the row of the entry has another one. */
    private fun clickFix() {
        rule.onNode(hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG)) and hasText(FIX) and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    /** Something else writes the file while a panel is open. */
    private fun writeOutside(change: (String) -> String): String = change(app.file.readText()).also { app.file.writeText(it) }

    @Test
    fun aDiscardedEditVerQuePasoAndTheFormatListOneAfterAnother() {
        launch(after = arrayOf("  - [ ] torcida", "- [ ] tres"))
        openEdit()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("uno y medio")
        // Another line of its day changes too, so the entry counts as gone and the panel closes (ADR-257 (c)).
        var expected = writeOutside { it.replace("- [ ] uno", "- [ ] fuera").replace("- [ ] dos", "- [ ] dos de fuera") }
        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        waitForWrite { viewModel.discard.value != null && viewModel.editTarget.value == null }
        assertNothingIsOpen("the edit is discarded")
        assertEquals(expected, app.file.readText())

        openWhatHappened()
        click(ACTION_CLOSE)
        assertNothingIsOpen(ACTION_WHAT_HAPPENED)

        click(REVIEW)
        val list = checkNotNull(problems())
        clickFix()
        click(FIX_HOIST)
        expected = expected.replace("  - [ ] torcida", "- [ ] torcida")
        waitForWrite { app.file.readText() == expected && viewModel.fixChoice.value == null }
        assertBounds("the list stays", list, checkNotNull(problems()))
        back()
        assertNothingIsOpen(PROBLEMS)

        waitForWrite { rule.onAllNodesWithText("fuera").fetchSemanticsNodes().isNotEmpty() }
        rowOf("fuera").performClick()
        rule.waitForIdle()
        assertNotNull(editPanel())
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("dentro")
        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        expected = expected.replace("- [ ] fuera", "- [ ] dentro")
        waitForWrite { app.file.readText() == expected && viewModel.editTarget.value == null }
        assertNothingIsOpen("the edit is saved")

        openWhatHappened()
        back()
        assertNothingIsOpen(ACTION_WHAT_HAPPENED)
        assertEquals(expected, app.file.readText())
    }

    /** The list of problems and what corrects one close at once, and the panel that says why is the next one. */
    @Test
    fun aDiscardedCorrectionThenVerQuePasoThenAnEdit() {
        launch(after = arrayOf("  - [ ] torcida", "- [ ] tres"))
        click(REVIEW)
        clickFix()
        val expected = writeOutside { it.replace("  - [ ] torcida", "  - [ ] otra") }
        click(FIX_HOIST)
        waitForWrite { viewModel.discard.value != null && viewModel.fixChoice.value == null }
        assertNothingIsOpen("the correction is discarded")

        openWhatHappened()
        tapScrim()
        assertNothingIsOpen(ACTION_WHAT_HAPPENED)
        openEdit()
        back()
        assertNothingIsOpen("the edit panel")
        click(REVIEW)
        assertNotNull(problems())
        back()
        assertNothingIsOpen(PROBLEMS)
        assertEquals(expected, app.file.readText())
    }

    /** One panel opens while another is still closing: it ends at its place, the other one is gone, and it closes as ever. */
    @Test
    fun anyOfThemOpensWhileAnyOtherCloses() {
        launch(after = arrayOf("  - [ ] torcida", "- [ ] tres"))
        discard()

        class Panel(val name: String, val open: () -> Unit, val bounds: () -> Rect?)
        // Through the action and not a touch, which the panel that closes takes.
        val panels = listOf(
            Panel("the edit panel", { rowOf("uno").performSemanticsAction(SemanticsActions.OnClick) }, ::editPanel),
            Panel(ACTION_WHAT_HAPPENED, { clickable(ACTION_WHAT_HAPPENED).performSemanticsAction(SemanticsActions.OnClick) }, ::whatHappened),
            Panel(PROBLEMS, { clickable(REVIEW).performSemanticsAction(SemanticsActions.OnClick) }, ::problems),
        )
        val rests = panels.associateWith {
            it.open()
            rule.waitForIdle()
            val rest = checkNotNull(it.bounds()) { "${it.name} is not open" }
            back()
            assertNothingIsOpen(it.name)
            rest
        }
        for (first in panels) for (then in panels - first) for (after in listOf(0, 2, 5, 9)) {
            val what = "${first.name}, then ${then.name} after $after frames"
            first.open()
            rule.waitForIdle()
            rule.mainClock.autoAdvance = false
            back()
            frames(after)
            then.open()
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            assertNull("$what: the first is gone", first.bounds())
            assertBounds(what, rests.getValue(then), checkNotNull(then.bounds()) { "$what: it is not open" })
            assertEquals("$what: one scrim", 1, rule.onAllNodesWithTag(SHEET_SCRIM_TAG).fetchSemanticsNodes().size)
            back()
            assertNothingIsOpen(what)
        }
        assertNothingWritten()
    }
}
