package dev.tonatiuham.dotmark.ui.morph

import android.provider.Settings
import androidx.activity.ComponentActivity
import dev.tonatiuham.dotmark.ui.sheets.CONFIRM_TASK
import androidx.compose.ui.unit.toSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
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
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassParams
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_GEAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.RITUAL_MENU_ENTRY
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_EXIT
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.ritual.RitualPhase
import dev.tonatiuham.dotmark.ui.ritual.RitualViewModel
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.states.STATE_CARD_TAG
import java.time.LocalDate
import kotlin.math.abs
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

private const val OUTER_SCREEN = "w411dp-h891dp"
private const val INNER_SCREEN = "w933dp-h704dp"

/** A window of one pane with no room for the circles under the title: they are over the capsule (spec 17 §6). */
private const val SHORT_SCREEN = "w411dp-h440dp"

private const val SETTINGS = "Configuración"
private const val MARK_DONE = "Marcar como hecha"

/** Says what is marked as a source of glass now and what is drawn as glass, each with the source it has and where it is. */
internal class WatchedGlass : GlassBackend {
    class Mark(val source: GlassSource, val params: GlassParams?) : Modifier.Node(), LayoutAwareModifierNode {
        lateinit var marks: MutableList<Mark>
        private var place: LayoutCoordinates? = null
        val bounds: Rect? get() = place?.takeIf { it.isAttached }?.boundsInRoot()

        /** Where it is laid out and how big, with nothing cut off by what it is in. */
        val placed: Rect? get() = place?.takeIf { it.isAttached }?.let { Rect(it.positionInRoot(), it.size.toSize()) }

        override fun onPlaced(coordinates: LayoutCoordinates) {
            place = coordinates
        }

        override fun onAttach() {
            marks += this
        }

        override fun onDetach() {
            marks -= this
        }
    }

    private class Element(val marks: MutableList<Mark>, val source: GlassSource, val params: GlassParams?) : ModifierNodeElement<Mark>() {
        override fun create() = Mark(source, params).also { it.marks = marks }

        override fun update(node: Mark) = Unit

        // One of another source or of other params is another one.
        override fun equals(other: Any?) = other is Element && other.source === source && other.params == params

        override fun hashCode() = System.identityHashCode(source)
    }

    val sources = mutableListOf<Mark>()
    val surfaces = mutableListOf<Mark>()

    @Composable
    override fun rememberSource(): GlassSource = remember { GlassSource() }

    override fun Modifier.glassSource(source: GlassSource): Modifier = then(Element(sources, source, null))

    override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier =
        then(Element(surfaces, source, params)).clip(params.shape)
}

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
        glass: GlassBackend? = null,
    ) {
        app = rule.launchApp(folder, panes, leftHanded, glass, tasks, after)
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

    /** The back arrow of the settings (spec 15 section 4.1, ADR-245), which does what back does. */
    private fun tapTheArrow() {
        rule.onNodeWithContentDescription("Atrás").performClick()
    }

    /**
     * The settings come out of their control to [rest] and, left by back or by what [leave] does, go back to it, and the list is
     * where it was.
     */
    private fun assertTheSettingsAreTheirControlGrown(rest: Rect, leave: () -> Unit = ::back) {
        val from = control()
        val title = tagged(SHELL_TITLE_TAG)

        val opening = settingsFlight(::tapControl)
        assertBounds("the first frame is the control", from, opening.firstNotNullOf { it })
        assertBounds("open", rest, tagged(SETTINGS_SCREEN_TAG))
        assertTrue("it takes a while", opening.filterNotNull().count { it.width < rest.width - 4f } > 3)

        val closing = settingsFlight(leave)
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
    fun theBackArrowTakesTheSettingsBackIntoTheirCircleAsBackDoes() {
        launch()
        assertTheSettingsAreTheirControlGrown(window(), leave = ::tapTheArrow)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesTheBackArrowTakesTheSettingsBackIntoTheGearAsBackDoes() {
        launch(PaneLayout.TWO)
        assertTheSettingsAreTheirControlGrown(tagged(CONTENT_PANE_TAG), leave = ::tapTheArrow)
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

    /**
     * On two panes the settings open beside the gear, not over it: a tap where the gear is, as they open or close, turns them
     * round there too (spec 18 §3.5, criterion 22; review WR-02).
     */
    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesATapOnTheGearTurnsTheSettingsRound() {
        launch(PaneLayout.TWO)
        val gear = control().center
        midFlight(10, ::tapControl)
        assertTrue("they are flying", count(SETTINGS_SCREEN_TAG) == 1 && tagged(SETTINGS_SCREEN_TAG).width < tagged(CONTENT_PANE_TAG).width - 4f)
        touch(listOf(gear))
        settle()
        assertEquals("as they open: they close", Screen.Home, viewModel.screen.value)
        assertEquals(0, count(SETTINGS_SCREEN_TAG))

        openSettings()
        midFlight(5, ::back)
        touch(listOf(gear))
        settle()
        assertEquals("as they close: they open again", Screen.Settings, viewModel.screen.value)
        assertBounds("at their place", tagged(CONTENT_PANE_TAG), tagged(SETTINGS_SCREEN_TAG))

        // At rest a tap on the gear leaves them as they are.
        touch(listOf(gear))
        rule.waitForIdle()
        assertEquals(Screen.Settings, viewModel.screen.value)
        assertBounds("still at their place", tagged(CONTENT_PANE_TAG), tagged(SETTINGS_SCREEN_TAG))
        assertNothingWritten()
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

    // ---- The ritual ----

    /** A day before today, with one task to decide on or two. */
    private fun launchRitual(panes: PaneLayout = PaneLayout.ONE, leftHanded: Boolean = false, old: List<String> = listOf("vieja")) =
        launch(panes, leftHanded, after = listOf("", dayHeading(LocalDate.of(2026, 12, 1))) + old.map { "- [ ] $it" })

    private fun ritualFlight(change: () -> Unit): List<Rect?> = rule.eachFrame(change = change) { seen(RITUAL_SCREEN_TAG) }

    private fun more(): Rect = described("Más")

    private fun ritualRow() = rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText(RITUAL_MENU_ENTRY))

    private fun openMenu() {
        rule.onNodeWithContentDescription("Más").performClick()
        rule.waitForIdle()
    }

    private fun openRitual() {
        openMenu()
        ritualRow().performClick()
        waitForTheCard()
    }

    private fun decided(vararg tasks: String): String = tasks.fold(original) { text, task -> text.replace("- [ ] $task", "- [x] $task") }

    private fun decideDone(vararg tasks: String) {
        rule.onNodeWithText("Hecha").performClick()
        rule.waitUntil(5_000) { app.file.readText() == decided(*tasks) }
    }

    /** Until the ritual has ended: what ends it runs in the main thread, which only idles for what asks for it. */
    private fun waitForHome() = rule.waitUntil(5_000) {
        rule.waitForIdle()
        viewModel.screen.value == Screen.Home
    }

    private val storedDate: LocalDate? get() = viewModel.settings.value.lastRitualDate

    /** The ritual comes out of its row as the menu fades, and left in [way] goes back to "Más", over the screen it leads to. */
    private fun assertTheRitualIsItsRowGrown(leftHanded: Boolean = false, leadsTo: Screen = Screen.Home, way: () -> Unit) {
        launchRitual(leftHanded = leftHanded)
        val top = tagged(SHELL_TITLE_TAG).top
        set { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        openMenu()
        val row = ritualRow().fetchSemanticsNode().boundsInRoot
        val menu = checkNotNull(rule.surfaceBounds("Más"))

        class Frame(val ritual: Rect?, val menu: Rect?)
        val opening = rule.eachFrame(change = { ritualRow().performClick() }) { Frame(seen(RITUAL_SCREEN_TAG), rule.surfaceBounds("Más")) }
        assertBounds("the first frame is the row", row, opening.firstNotNullOf { it.ritual })
        assertBounds("open", window(), tagged(RITUAL_SCREEN_TAG))
        assertTrue("it takes a while", opening.mapNotNull { it.ritual }.count { it.width < window().width - 4f } > 3)
        val fading = opening.mapNotNull { it.menu }
        for (it in fading) {
            assertTrue("the menu fades: $it", it.width in menu.width * (MorphTokens.FADE_SCALE - 0.01f)..menu.width + 0.5f)
            assertEquals("at its place", menu.center.x, it.center.x, 1.5f)
        }
        assertNull("the menu is gone", opening.last().menu)
        for (tag in listOf(SHELL_LIST_TAG, SHELL_TITLE_TAG, SECTION_CAPSULE_TAG)) assertEquals(tag, 0, count(tag))
        waitForTheCard()
        assertNothingWritten()

        val closing = rule.eachFrame(change = way) {
            seen(RITUAL_SCREEN_TAG) to rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().map { it.boundsInRoot.top }
        }
        assertBounds("the last frame is Más", more(), closing.mapNotNull { it.first }.last(), tolerance = 2f)
        assertTrue("it takes a while", closing.mapNotNull { it.first }.count { it.width < window().width - 4f } > 3)
        for ((i, frame) in closing.withIndex()) frame.second.forEach { assertEquals("what is under it does not slide, frame $i", top, it, 0.5f) }
        assertEquals("it is gone", 0, count(RITUAL_SCREEN_TAG))
        assertEquals(leadsTo, viewModel.screen.value)
        assertEquals("it is left", RitualPhase.Inactive, ritualPhase())
    }

    private val salir: () -> Unit = { rule.onNodeWithText(RITUAL_EXIT).performClick() }

    @Test
    fun theRitualIsItsRowGrownAndBackTakesItToMas() {
        assertTheRitualIsItsRowGrown(leadsTo = Screen.Entries(ListScreen.TERMINADAS), way = ::back)
        assertNothingWritten()
        assertNull("no date", storedDate)
    }

    @Test
    fun theRitualIsItsRowGrownAndSalirTakesItToMas() {
        assertTheRitualIsItsRowGrown(leftHanded = true, way = salir)
        assertNothingWritten()
        assertNull("no date", storedDate)
    }

    @Test
    fun theRitualIsItsRowGrownAndItsLastCardTakesItToMas() {
        assertTheRitualIsItsRowGrown {
            rule.onNodeWithText("Hecha").performClick()
            waitForHome()
        }
        assertEquals(decided("vieja"), app.file.readText())
        assertEquals("the date of today", LocalDate.of(2026, 12, 2), storedDate)
    }

    @Test
    fun withTheMenuNeverOpenTheRitualComesOutOfMas() {
        launchRitual()
        val more = more()
        val opening = ritualFlight { rule.runOnUiThread { viewModel.openRitual() } }
        assertBounds("the first frame is Más", more, opening.firstNotNullOf { it })
    }

    @Test
    fun leftAsItOpensTheRitualGoesToMasWithNoJump() {
        launchRitual()
        openMenu()
        midFlight(9) { ritualRow().performClick() }
        val frames = ritualFlight(::back).filterNotNull()
        assertBounds("the last frame is Más", more(), frames.last(), tolerance = 2f)
        frames.zipWithNext().forEachIndexed { i, (a, b) -> assertTrue("frame $i jumps from $a to $b", abs(a.height - b.height) < 250f) }
        assertEquals(Screen.Home, viewModel.screen.value)
        assertEquals(0, count(MORE_ENTRY_TAG))
    }

    /** Left in [way] after one decision and opened again as it shrinks: a ritual like any other, and the only one. */
    private fun assertItStartsAnewAsItShrinks(way: () -> Unit, again: (more: Offset) -> Unit) {
        launchRitual(old = listOf("vieja", "otra"))
        val more = more().center
        openRitual()
        decideDone("vieja")
        waitForTheCard()

        midFlight(5, way)
        assertEquals("it is left", RitualPhase.Inactive, ritualPhase())
        again(more)
        settle()
        rule.mainClock.advanceTimeBy(2_000)
        waitForTheCard()
        assertEquals(Screen.Ritual, viewModel.screen.value)
        assertEquals("what was decided is written once", decided("vieja"), app.file.readText())
        assertNull("no date yet", storedDate)
        assertEquals("one screen of it", 1, count(RITUAL_SCREEN_TAG))

        decideDone("vieja", "otra")
        waitForHome()
        rule.waitForIdle()
        assertEquals("and the date", LocalDate.of(2026, 12, 2), storedDate)
        assertEquals(0, count(RITUAL_SCREEN_TAG))
    }

    @Test
    fun leftByBackAndOpenedAgainAsItShrinksTheRitualStartsAnew() {
        assertItStartsAnewAsItShrinks(::back) { more -> touch(listOf(more)) }
    }

    @Test
    fun leftBySalirAndOpenedAgainAsItShrinksTheRitualStartsAnew() =
        assertItStartsAnewAsItShrinks(salir) { rule.runOnUiThread { viewModel.openRitual() } }

    @Test
    fun nothingOfTheRitualDecidesAsItShrinks() {
        launchRitual(old = listOf("vieja", "otra"))
        openRitual()
        val buttons = listOf("Hecha", "Cancelar", "Migrar").map { rule.onNodeWithText(it).fetchSemanticsNode().boundsInRoot.center }
        for (frames in listOf(2, 5, 9)) {
            midFlight(frames, ::back)
            assertEquals("the card is still there", 1, count(RITUAL_CARD_TAG))
            touch(buttons)
            // As TalkBack does it.
            rule.onAllNodes(hasText("Hecha")).fetchSemanticsNodes().forEach { node ->
                rule.runOnUiThread { node.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() }
            }
            settle()
            assertNothingWritten()
            assertEquals(Screen.Home, viewModel.screen.value)
            openRitual()
        }
    }

    @Test
    fun nothingUnderTheRitualCanBeReachedAsItOpensOrCloses() {
        launchRitual()
        val circles = rule.onAllNodesWithContentDescription(MARK_DONE).fetchSemanticsNodes().map { it.boundsInRoot.center }.filter { it.y > 250f }
        for (frames in listOf(2, 6)) {
            openMenu()
            midFlight(frames) { ritualRow().performClick() }
            touch(circles)
            settle()
            waitForTheCard()
            assertNothingWasTouched("opening, frame $frames")
            midFlight(frames, ::back)
            touch(circles)
            settle()
            assertNothingWasTouched("closing, frame $frames")
        }
    }

    @Test
    fun inAReadOnlyFileTheRowOfTheRitualOnlyClosesTheMenu() {
        launchRitual()
        app.file.appendBytes(byteArrayOf(0xE9.toByte(), '\n'.code.toByte()))
        original = app.file.readText()
        set { viewModel.retry() }
        rule.waitUntil(5_000) { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        rule.waitForIdle()
        openMenu()
        val frames = ritualFlight { ritualRow().performClick() }
        assertTrue(frames.all { it == null })
        assertFalse(viewModel.menuOpen.value)
        assertEquals(Screen.Home, viewModel.screen.value)
        assertNothingWritten()
    }

    @Test
    fun withReduceMotionTheRitualOnlyFades() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launchRitual()
        openMenu()
        val opening = ritualFlight { ritualRow().performClick() }
        waitForTheCard()
        val closing = ritualFlight(::back)
        (opening + closing).filterNotNull().forEachIndexed { i, it -> assertBounds("frame $i", window(), it) }
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        assertTrue("${closing.filterNotNull().size} frames", closing.filterNotNull().size in fade..fade + 4)
        assertNull("it ends closed", closing.last())
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesTheRitualSlidesAndDoesNotGrow() {
        launchRitual(PaneLayout.TWO)
        val pane = tagged(CONTENT_PANE_TAG)
        val row = NAV_SCREEN_TAG_PREFIX + "RITUAL"
        for (frame in ritualFlight { rule.onNodeWithTag(row).performClick() }.filterNotNull()) {
            assertEquals("its left", pane.left, frame.left, 0.5f)
            assertEquals("its right", pane.right, frame.right, 0.5f)
        }
        assertBounds("open", pane, tagged(RITUAL_SCREEN_TAG))
    }

    /** The ritual goes on in the other form: no decision is lost and no other ritual begins. */
    private fun assertItGoesOnInTheOtherForm(from: PaneLayout, to: PaneLayout) {
        launchRitual(from, old = listOf("vieja", "otra"))
        set { viewModel.openRitual() }
        waitForTheCard()
        decideDone("vieja")
        set { app.layout = to }
        waitForTheCard()
        assertEquals(Screen.Ritual, viewModel.screen.value)
        assertEquals(1, count(RITUAL_SCREEN_TAG))
        assertBounds("it fills the content", tagged(CONTENT_PANE_TAG), tagged(RITUAL_SCREEN_TAG))
        decideDone("vieja", "otra")
        waitForHome()
        rule.waitForIdle()
        assertEquals(0, count(RITUAL_SCREEN_TAG))
        assertEquals(1, count(SHELL_TITLE_TAG))
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun unfoldedTheRitualGoesOn() = assertItGoesOnInTheOtherForm(PaneLayout.ONE, PaneLayout.TWO)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun foldedTheRitualGoesOn() = assertItGoesOnInTheOtherForm(PaneLayout.TWO, PaneLayout.ONE)

    // ---- Their glass ----

    /**
     * Of [tag]'s screen while it flies, [open]ed and left: it is glass with nothing behind it, so the screen below is never
     * recorded nor blurred (ADR-244), and then it is the screen.
     */
    private fun assertItFliesAsGlass(glass: WatchedGlass, tag: String, radius: Float, open: () -> Unit) {
        val before = glass.sources.map { it.source }
        val pane = tagged(CONTENT_PANE_TAG)

        // What the screen itself has for its own controls is as big as it, and never as big as the pane while it flies.
        fun recorded() = glass.sources.filter { mark -> before.none { it === mark.source } && mark.bounds == pane }

        class Frame(val screen: Rect, val corner: Float, val source: GlassSource)
        fun fly(way: String, change: () -> Unit): List<Frame> {
            val frames = rule.eachFrame(change = change) {
                val screen = seen(tag)?.takeIf { it.width < pane.width - 4f } ?: return@eachFrame null
                assertEquals("$way: the screen below is not recorded", 0, recorded().size)
                // With nothing behind it, unlike the glass of what opens it, which is in its place in the first frame.
                val surface = glass.surfaces.single { mark ->
                    mark.bounds?.let { sameBounds(it, screen) } == true && glass.sources.none { it.source === mark.source }
                }
                val outline = checkNotNull(surface.params).shape.createOutline(screen.size, LayoutDirection.Ltr, Density(1f))
                Frame(screen, (outline as Outline.Rounded).roundRect.topLeftCornerRadius.x, surface.source)
            }
            assertTrue("$way: it flies", frames.filterNotNull().size > 3)
            return frames.filterNotNull()
        }

        fun assertIsTheScreen(source: GlassSource) =
            assertTrue("at rest it is not glass", glass.surfaces.none { it.source === source })

        val opening = fly("opening", open)
        assertIsTheScreen(opening.last().source)
        assertEquals("its corners start as those of what opens it", radius, opening.first().corner, 1f)
        opening.zipWithNext().forEach { (a, b) -> assertTrue("and follow its size", (b.screen.height > a.screen.height) == (b.corner < a.corner)) }

        val closing = fly("closing", ::back)
        assertIsTheScreen(closing.last().source)
        assertEquals("and end as they started", radius, closing.last().corner, 2f)
    }

    // ---- What they come out of, not drawn ----

    /** Where the glass circles are laid out and how big, the hidden one too: the "+", Filtros and Configuración. */
    private fun circles(glass: WatchedGlass): List<Rect> =
        glass.surfaces.filter { it.params?.shape == CircleShape }.mapNotNull { it.placed }.sortedWith(compareBy({ it.top }, { it.left }))

    /**
     * While what [open] opens flies there and back, the glass circle it comes out of, which is not drawn, is laid out as at
     * rest, as the other circles are: at its own size, in its own place. Laid out at the size of the flight, its shadow
     * would be built anew in every frame for nothing that is seen (review CR-01).
     */
    private fun assertTheCirclesStayAsTheyAreWhileItFlies(glass: WatchedGlass, flying: () -> Boolean, open: () -> Unit) {
        val rest = circles(glass)
        assertEquals("the +, Filtros and Configuración", 3, rest.size)
        for ((way, change) in listOf("opening" to open, "closing" to ::back)) {
            val frames = rule.eachFrame(change = change) { flying() to circles(glass) }
            assertTrue("$way: it flies", frames.count { it.first } > 3)
            frames.forEachIndexed { i, (_, now) ->
                assertEquals("$way, frame $i: the circles", rest.size, now.size)
                rest.zip(now).forEach { (was, it) -> assertBounds("$way, frame $i: a circle", was, it) }
            }
        }
    }

    @Test
    fun theCircleOfTheSettingsKeepsItsOwnSizeAndPlaceWhileTheyFly() {
        val glass = WatchedGlass()
        launch(glass = glass)
        val window = window()
        assertTheCirclesStayAsTheyAreWhileItFlies(glass, { seen(SETTINGS_SCREEN_TAG)?.let { it.width < window.width - 4f } == true }, ::tapControl)
    }

    @Test
    fun thePlusKeepsItsOwnSizeAndPlaceWhileTheComposerFlies() {
        val glass = WatchedGlass()
        launch(glass = glass)
        val window = window()
        assertTheCirclesStayAsTheyAreWhileItFlies(glass, { rule.surfaceBounds(CONFIRM_TASK)?.let { it.width < window.width - 4f } == true }) {
            rule.onNodeWithContentDescription("Agregar").performClick()
        }
    }

    /** The gear the settings come out of on two panes, which is not drawn, keeps its own size and place too (review CR-01). */
    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesTheGearKeepsItsOwnSizeAndPlaceWhileTheSettingsFly() {
        launch(PaneLayout.TWO)
        fun gear(): Rect = rule.onNodeWithTag(NAV_GEAR_TAG).fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }
        val rest = gear()
        val pane = tagged(CONTENT_PANE_TAG)
        for ((way, change) in listOf("opening" to ::tapControl, "closing" to ::back)) {
            val frames = rule.eachFrame(change = change) { (seen(SETTINGS_SCREEN_TAG)?.let { it.width < pane.width - 4f } == true) to gear() }
            assertTrue("$way: they fly", frames.count { it.first } > 3)
            frames.forEachIndexed { i, (_, now) -> assertBounds("$way, frame $i: the gear", rest, now) }
        }
    }

    @Test
    fun theSettingsFlyAsGlass() {
        val glass = WatchedGlass()
        launch(glass = glass)
        assertItFliesAsGlass(glass, SETTINGS_SCREEN_TAG, radius = 26f, ::tapControl)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesTheSettingsFlyAsGlass() {
        val glass = WatchedGlass()
        launch(PaneLayout.TWO, glass = glass)
        assertItFliesAsGlass(glass, SETTINGS_SCREEN_TAG, radius = 24f, ::tapControl)
    }

    @Test
    fun theRitualFliesAsGlass() {
        val glass = WatchedGlass()
        launch(after = yesterday, glass = glass)
        assertItFliesAsGlass(glass, RITUAL_SCREEN_TAG, radius = 26f) { rule.runOnUiThread { viewModel.openRitual() } }
    }
}
