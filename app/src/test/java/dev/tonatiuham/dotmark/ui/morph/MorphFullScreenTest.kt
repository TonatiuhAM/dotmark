package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_GEAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.ritual.RitualPhase
import dev.tonatiuham.dotmark.ui.ritual.RitualViewModel
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.states.STATE_CARD_TAG
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val OUTER_SCREEN = "w411dp-h891dp"
private const val INNER_SCREEN = "w933dp-h704dp"

/** A window of one pane with no room for the circles under the title: they are over the capsule (spec 17 §6). */
private const val SHORT_SCREEN = "w411dp-h440dp"

private const val SETTINGS = "Configuración"
private const val MARK_DONE = "Marcar como hecha"

/**
 * The full screens of spec 18 §3.4 in the real app (MORPH-08): Configuración (row 3) and, on one pane, the ritual (row 5)
 * come out of what opens them and go back, over the screen they were opened from, which stays as it was and out of reach.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = OUTER_SCREEN)
class MorphFullScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var app: LaunchedApp
    private lateinit var original: String

    private val viewModel: AppViewModel get() = app.viewModel

    private fun launch(
        panes: PaneLayout = PaneLayout.ONE,
        leftHanded: Boolean = false,
        tasks: List<String> = (1..30).map { "tarea $it" },
        after: List<String> = emptyList(),
    ) {
        app = rule.launchApp(folder, panes, leftHanded, tasks = tasks, after = after)
        original = app.file.readText()
    }

    private val yesterday = listOf("", dayHeading(LocalDate.of(2026, 12, 1)), "- [ ] vieja")

    private fun set(change: () -> Unit) {
        rule.runOnUiThread(change)
        rule.waitForIdle()
    }

    private fun count(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Where what is tagged [tag] can be seen, or null when it is not there. */
    private fun seen(tag: String): Rect? =
        rule.onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull { it.layoutInfo.isPlaced }?.boundsInRoot

    private fun tagged(tag: String): Rect = checkNotNull(seen(tag)) { "there is no $tag" }

    private fun described(description: String): Rect = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun window(): Rect = rule.onRoot().fetchSemanticsNode().boundsInRoot

    private fun back() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    /** Does [change] and stops the clock [frames] frames later; [settle] lets it run again. */
    private fun midFlight(frames: Int, change: () -> Unit) {
        rule.mainClock.autoAdvance = false
        change()
        repeat(frames) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
    }

    private fun settle() {
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    private fun assertNothingWritten() = assertEquals("nothing is written", original, app.file.readText())

    // ---- Configuración ----

    /** The frames of the settings as [change] opens or closes them. */
    private fun settingsFlight(change: () -> Unit): List<Rect?> = rule.eachFrame(change = change) { seen(SETTINGS_SCREEN_TAG) }

    /** The one control that opens the settings: the circle on one pane and the gear on two. */
    private fun control(): Rect = described(SETTINGS)

    private fun tapControl() {
        rule.onNodeWithContentDescription(SETTINGS).performClick()
    }

    private fun openSettings() {
        tapControl()
        rule.waitForIdle()
        assertEquals("the settings are open", 1, count(SETTINGS_SCREEN_TAG))
    }

    /** The settings come out of their control to [rest] and, left by back, go back to it, and the list is where it was. */
    private fun assertTheSettingsAreTheirControlGrown(rest: Rect) {
        val from = control()
        val title = tagged(SHELL_TITLE_TAG)

        val opening = settingsFlight(::tapControl)
        assertBounds("the first frame is the control", from, opening.firstNotNullOf { it })
        assertBounds("open", rest, tagged(SETTINGS_SCREEN_TAG))
        assertTrue("it takes a while", opening.filterNotNull().count { it.width < rest.width - 4f } > 3)

        val closing = settingsFlight(::back)
        assertBounds("the last frame is the control", from, closing.mapNotNull { it }.last(), tolerance = 2f)
        assertEquals("they are gone", 0, count(SETTINGS_SCREEN_TAG))
        assertBounds("the control is where it was", from, control())
        assertBounds("so is the list", title, tagged(SHELL_TITLE_TAG))
        assertEquals(Screen.Home, viewModel.screen.value)
        assertNothingWritten()
    }

    @Test
    fun theSettingsAreTheirCircleGrownToTheWholeWindow() {
        launch()
        assertTheSettingsAreTheirControlGrown(window())
    }

    @Test
    fun theSettingsAreTheirCircleGrownToTheWholeWindowLeftHanded() {
        launch(leftHanded = true)
        assertTheSettingsAreTheirControlGrown(window())
    }

    @Test
    @Config(qualifiers = SHORT_SCREEN)
    fun inAShortWindowTheyAreTheCircleOverTheCapsuleGrown() {
        launch()
        val gap = tagged(SECTION_CAPSULE_TAG).top - described("Filtros").bottom
        assertEquals("it is over the capsule", 12f, gap, 1f)
        assertTheSettingsAreTheirControlGrown(window())
    }

    private fun assertOnTwoPanesTheyAreTheGearGrownToTheContentPane(leftHanded: Boolean) {
        launch(PaneLayout.TWO, leftHanded)
        val sidebar = tagged(NAV_SIDEBAR_TAG)
        assertTheSettingsAreTheirControlGrown(tagged(CONTENT_PANE_TAG))

        openSettings()
        assertBounds("the sidebar is where it was", sidebar, tagged(NAV_SIDEBAR_TAG))
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.NOTAS.name).performClick()
        rule.waitForIdle()
        assertEquals("and it can be used", Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesTheSettingsAreTheGearGrownToTheContentPane() = assertOnTwoPanesTheyAreTheGearGrownToTheContentPane(leftHanded = false)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesTheSettingsAreTheGearGrownToTheContentPaneLeftHanded() =
        assertOnTwoPanesTheyAreTheGearGrownToTheContentPane(leftHanded = true)

    @Test
    fun theListKeepsItsPlaceWhileTheSettingsAreOpen() {
        launch(after = listOf("- [x] terminada"))
        rule.waitUntil(5_000) { viewModel.recentDone.value?.rows?.size == 1 }
        // The end of the list, so anything that left it meanwhile would move it.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("Ver todas"))
        rule.waitForIdle()
        fun places() = listOf("terminada", "tarea 30").map { rule.onNodeWithText(it).fetchSemanticsNode().boundsInRoot }
        val before = places()

        // The scroll took the circle away.
        set { viewModel.openSettings() }
        val closing = rule.eachFrame(change = ::back) { if (count(SHELL_LIST_TAG) == 0) null else places() }

        assertTrue("the list is there as they close", closing.filterNotNull().size > 50)
        closing.filterNotNull().forEachIndexed { i, it -> assertEquals("frame $i", before, it) }
    }

    private fun assertNothingUnderIsRead() {
        for (tag in listOf(SHELL_LIST_TAG, SHELL_TITLE_TAG, SECTION_CAPSULE_TAG)) assertEquals(tag, 0, count(tag))
        for (name in listOf("Agregar", "Filtros", MARK_DONE, SETTINGS)) {
            assertEquals(name, 0, rule.onAllNodesWithContentDescription(name).fetchSemanticsNodes().size)
        }
    }

    /** The places of what does something when it is touched in the list, and of its controls but the one of the settings. */
    private fun placesOfTheList(): List<Offset> =
        rule.onAllNodesWithContentDescription(MARK_DONE).fetchSemanticsNodes().take(8).map { it.boundsInRoot.center } +
            listOf("Filtros", "Agregar", "Más", "Notas").map { described(it).center } +
            (1..6).map { rule.onNodeWithText("tarea $it").fetchSemanticsNode().boundsInRoot.center }

    private fun touch(places: List<Offset>) {
        rule.onRoot().performTouchInput { places.forEach { click(it) } }
    }

    private fun assertNothingWasTouched(whenever: String) {
        assertFalse("$whenever: no menu", viewModel.menuOpen.value)
        assertNull("$whenever: no composer", viewModel.composer.value)
        assertNull("$whenever: no edit", viewModel.editTarget.value)
        assertNull("$whenever: no filter", viewModel.filterSheet.value)
        assertTrue("$whenever: no row changes", viewModel.overrides.value.isEmpty())
        assertNothingWritten()
    }

    @Test
    fun nothingUnderTheSettingsCanBeReachedWhileTheyOpenAreOpenOrClose() {
        launch()
        val all = placesOfTheList()
        openSettings()
        assertNothingUnderIsRead()
        // Where the settings themselves do something, with what their small controls take around them, is theirs.
        val own = rule.onAllNodes(hasClickAction() or isToggleable()).fetchSemanticsNodes().map { it.boundsInRoot }
        val places = all.filter { place -> own.none { it.inflate(24f).contains(place) } }
        assertTrue("there are places to touch", places.size > 2)
        touch(places)
        rule.waitForIdle()
        assertNothingWasTouched("open")
        assertEquals(Screen.Settings, viewModel.screen.value)
        assertEquals("alone they have no scrim", 0, count(SHEET_SCRIM_TAG))

        for (frames in listOf(2, 4, 8, 14)) {
            midFlight(frames, ::back)
            assertEquals("closing, frame $frames", Screen.Home, viewModel.screen.value)
            touch(places)
            settle()
            assertNothingWasTouched("closing, frame $frames")
            assertEquals("closing, frame $frames", Screen.Home, viewModel.screen.value)

            midFlight(frames, ::tapControl)
            touch(places)
            settle()
            assertNothingWasTouched("opening, frame $frames")
            assertEquals("opening, frame $frames", Screen.Settings, viewModel.screen.value)
        }
    }

    @Test
    fun aTapOnTheCircleTurnsTheSettingsRound() {
        launch()
        val circle = control().center
        midFlight(10, ::tapControl)
        touch(listOf(circle))
        settle()
        assertEquals("as they open: they close", Screen.Home, viewModel.screen.value)
        assertEquals(0, count(SETTINGS_SCREEN_TAG))

        openSettings()
        midFlight(5, ::back)
        touch(listOf(circle))
        settle()
        assertEquals("as they close: they open again", Screen.Settings, viewModel.screen.value)
        assertBounds("at their place", window(), tagged(SETTINGS_SCREEN_TAG))
    }

    @Test
    fun overAFileThatIsMissingTheSettingsOpenAndBackReturnsToItsCard() {
        launch()
        app.file.delete()
        set { viewModel.retry() }
        rule.waitUntil(5_000) { viewModel.repositoryState.value is RepositoryState.NotFound }
        rule.waitForIdle()
        assertEquals(1, count(STATE_CARD_TAG))

        // There is no control of them on that screen: nothing to come out of.
        settingsFlight { rule.runOnUiThread { viewModel.openSettings() } }
        assertBounds("they fill the window", window(), tagged(SETTINGS_SCREEN_TAG))
        assertEquals("the card is under them", 0, count(STATE_CARD_TAG))

        back()
        rule.waitForIdle()
        assertEquals(0, count(SETTINGS_SCREEN_TAG))
        assertEquals(1, count(STATE_CARD_TAG))
    }

    @Test
    fun theSettingsStayOpenWhenTheFileGoesMissingUnderThem() {
        launch()
        openSettings()
        app.file.delete()
        val frames = settingsFlight {
            rule.runOnUiThread { viewModel.retry() }
            rule.waitUntil(5_000) { viewModel.repositoryState.value is RepositoryState.NotFound }
        }
        frames.forEachIndexed { i, it -> assertEquals("frame $i", window(), it) }
        back()
        rule.waitForIdle()
        assertEquals(1, count(STATE_CARD_TAG))
    }

    @Test
    fun inAReadOnlyFileTheSettingsAreTheirCircleGrown() {
        launch()
        app.file.appendBytes(byteArrayOf(0xE9.toByte(), '\n'.code.toByte()))
        original = app.file.readText()
        set { viewModel.retry() }
        rule.waitUntil(5_000) { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        rule.waitForIdle()
        assertTheSettingsAreTheirControlGrown(window())
    }

    private fun assertTheyCloseOntoTheControlOfTheNewForm(from: PaneLayout, to: PaneLayout) {
        launch(from)
        openSettings()
        set { app.layout = to }
        assertBounds("they fill the content", tagged(CONTENT_PANE_TAG), tagged(SETTINGS_SCREEN_TAG))

        val closing = settingsFlight(::back)
        assertBounds("the last frame is the control there is now", control(), closing.mapNotNull { it }.last(), tolerance = 2f)
        assertEquals(if (to == PaneLayout.TWO) 1 else 0, count(NAV_GEAR_TAG))
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun unfoldedWhileOpenTheSettingsCloseOntoTheGear() = assertTheyCloseOntoTheControlOfTheNewForm(PaneLayout.ONE, PaneLayout.TWO)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun foldedWhileOpenTheSettingsCloseOntoTheCircle() = assertTheyCloseOntoTheControlOfTheNewForm(PaneLayout.TWO, PaneLayout.ONE)

    /** Left in any way that is not back, the settings fade where they are (ADR-231 (b)), and the list under them does not slide. */
    private fun assertTheSettingsFadeInPlace(leave: () -> Unit, ends: Screen, title: String) {
        val top = tagged(SHELL_TITLE_TAG).top
        openSettings()
        val rest = tagged(CONTENT_PANE_TAG)

        class Frame(val settings: Rect?, val titles: List<Float>)
        val frames = rule.eachFrame(change = leave) {
            Frame(seen(SETTINGS_SCREEN_TAG), rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().map { it.boundsInRoot.top })
        }

        val fading = frames.mapNotNull { it.settings }
        fading.forEachIndexed { i, it -> assertBounds("frame $i", rest, it) }
        val fade = MotionTokens.FADE_MS / FRAME_MS
        assertTrue("they fade for ${fading.size} frames", fading.size in fade..fade + 6)
        assertEquals("and then they are gone", 0, count(SETTINGS_SCREEN_TAG))
        for (frame in frames) frame.titles.forEach { assertEquals("the list does not slide", top, it, 0.5f) }
        assertEquals(ends, viewModel.screen.value)
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals(title)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftByARowOfTheSidebarTheSettingsFadeInPlace() {
        launch(PaneLayout.TWO)
        val notas = NAV_SCREEN_TAG_PREFIX + ListScreen.NOTAS.name
        assertTheSettingsFadeInPlace({ rule.onNodeWithTag(notas).performClick() }, Screen.Entries(ListScreen.NOTAS), "Notas")
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftByTheRowTheyWereOpenedFromTheSettingsFadeInPlaceToo() {
        launch(PaneLayout.TWO)
        val pendientes = NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name
        assertTheSettingsFadeInPlace({ rule.onNodeWithTag(pendientes).performClick() }, Screen.Home, "Pendientes")
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftByATagOfTheSidebarTheSettingsFadeInPlace() {
        launch(PaneLayout.TWO, tasks = listOf("\$CASA: una", "otra"))
        rule.waitUntil(5_000) { count(NAV_TAG_TAG_PREFIX + "CASA") == 1 }
        assertTheSettingsFadeInPlace({ rule.onNodeWithTag(NAV_TAG_TAG_PREFIX + "CASA").performClick() }, Screen.Home, "Pendientes")
    }

    private fun ritualPhase(): RitualPhase = ViewModelProvider(rule.activity)[RitualViewModel::class.java].phase.value

    private fun waitForTheCard() {
        rule.waitUntil(5_000) { count(RITUAL_CARD_TAG) == 1 }
        rule.waitForIdle()
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesTheRitualIsLeftForTheSettingsAndStartedAgainAfterThem() {
        launch(PaneLayout.TWO, tasks = listOf("hoy"), after = yesterday)
        set { viewModel.openRitual() }
        waitForTheCard()
        assertTrue(ritualPhase() is RitualPhase.Active)

        openSettings()
        assertEquals("the ritual is left", RitualPhase.Inactive, ritualPhase())
        assertEquals(0, count(RITUAL_CARD_TAG))

        val closing = settingsFlight(::back)
        assertBounds("the last frame is the gear", control(), closing.mapNotNull { it }.last(), tolerance = 2f)
        waitForTheCard()
        assertEquals(Screen.Ritual, viewModel.screen.value)
        assertTrue("the ritual is started again", ritualPhase() is RitualPhase.Active)
        assertNothingWritten()
        rule.onNodeWithText("Hecha").performClick()
        rule.waitUntil(5_000) { app.file.readText() == original.replace("- [ ] vieja", "- [x] vieja") }
    }
}
