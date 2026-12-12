package dev.tonatiuham.dotmark.ui

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_HEADER_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.layout.thumbSideOf
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_LEFT_HANDED_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate


private const val INNER_SCREEN = "w933dp-h704dp"

/**
 * LAY-06 and SC-07 under Robolectric (spec 14 section 3.6, D-08 to D-11, Q2): with "Modo zurdo" on, the "+", the section
 * capsule, the Configuración and Filtros circles (spec 17 §3.7, NAV-17, ADR-226) and the "Más" popover of the outer screen
 * (which opens on the content side of the capsule: to its right when left-handed), the ritual buttons and
 * the inner panes mirror, live and on both screens; on the inner
 * screen the floating sidebar goes to the right with nothing inside it changing side, and there is no rail or popover (spec 17
 * section 3.7). Nothing else changes side (swipes keep their directions, D-11). The bounds are those of the semantics nodes in the root; the window has no insets.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LeftHandedTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 4)
    private lateinit var file: File
    private lateinit var preferences: InMemoryPreferencesStore
    private lateinit var viewModel: AppViewModel

    /** "reciente" (12-03, newest) is the first ritual card and "vieja" (12-01) the second; "a" and "b" are today's. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(LocalDate.of(2026, 12, 1)), "- [ ] vieja", "",
        dayHeading(LocalDate.of(2026, 12, 3)), "- [ ] reciente", "",
        dayHeading(today), "- [ ] a", "- [ ] b",
    )

    /** Opens the app over [journal] with "Modo zurdo" already [leftHanded] in the store. */
    private fun launch(leftHanded: Boolean) {
        file = folder.newFile("bujo.md")
        file.writeBytes(journal.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        preferences = InMemoryPreferencesStore()
        runBlocking { preferences.setLeftHanded(leftHanded) }
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        waitFor { count(SHELL_TITLE_TAG, byTag = true) > 0 && viewModel.settings.value.leftHanded == leftHanded }
    }

    private fun count(text: String, byTag: Boolean = false): Int =
        if (byTag) rule.onAllNodesWithTag(text).fetchSemanticsNodes().size else rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    /** Polls [condition] in real time: file writes run on another thread, so the test clock alone could give up early. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun described(description: String): Rect = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun window(): Rect = rule.onRoot().fetchSemanticsNode().boundsInRoot

    private fun dp(value: Int): Float = with(rule.density) { value.dp.toPx() }

    /** The one-pane circles under the title, top to bottom (spec 17 §3.2). */
    private val circles = listOf("Configuración", "Filtros")

    /** The capsule's four segments, top to bottom; the order is vertical and never mirrored (ADR-226). */
    private val segments = listOf("Pendientes", "Notas", "Terminadas", "Más")

    /** The capsule's segments and the "+" below it. */
    private val bottomStack = segments + "Agregar"

    private val controls = circles + bottomStack

    private val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))

    private fun capsule(): Rect = tagged(SECTION_CAPSULE_TAG)

    /** "Más" of the capsule opens the popover (spec 17 §3.2, D8). */
    private fun openMore() {
        rule.onNode(hasContentDescription("Más") and inCapsule).performClick()
        rule.waitForIdle()
    }

    private fun fileText() = file.readText()

    /** The popover's glass surface, by its pane title "Más" (spec 17 §4.5). */
    private fun popover(): Rect = rule.onNode(hasPaneTitle("Más")).fetchSemanticsNode().boundsInRoot

    /** The "Más" segment of the capsule. */
    private fun moreSegment(): Rect = rule.onNode(hasContentDescription("Más") and inCapsule).fetchSemanticsNode().boundsInRoot

    // ---- Outer screen: "+", capsule, "Más" popover, undo notice (D-09, Q2) ----

    @Test
    fun rightHandedKeepsTheCirclesAtTheTopEndAndTheCapsuleAndThePlusAtTheBottomEnd() {
        launch(leftHanded = false)
        val window = window()
        circles.forEach {
            val b = described(it)
            assertTrue("$it is in the end half", b.left >= window.center.x)
            assertTrue("$it is in the upper half", b.bottom <= window.center.y)
            assertEquals("$it is 18 dp from the end edge", window.right - dp(18), b.right, 1f)
        }
        bottomStack.forEach {
            val b = described(it)
            assertTrue("$it is in the end half", b.left >= window.center.x)
        }
        // The capsule is centered in the lower part (spec 17 §3.2); its top segment may reach above the middle of this
        // 470 dp window, so the capsule's center is checked, not each segment.
        assertTrue("the capsule is in the lower half", capsule().center.y >= window.center.y)
        assertTrue("the + is in the lower half", described("Agregar").top >= window.center.y)
        assertEquals("the capsule is 18 dp from the end edge", window.right - dp(18), capsule().right, 1f)
        assertEquals("the + is Spacing.lg from the end edge", window.right - dp(16), described("Agregar").right, 1f)
    }

    @Test
    fun leftHandedPlacesTheCirclesAtTheTopStartAndTheCapsuleAndThePlusAtTheBottomStartWithTargetsOf48dp() {
        launch(leftHanded = true)
        val window = window()
        controls.forEach {
            val b = described(it)
            assertTrue("$it is in the start half", b.right <= window.center.x)
            assertTrue("$it is at least 48 dp wide", b.width >= dp(48) - 0.5f)
            assertTrue("$it is at least 48 dp tall", b.height >= dp(48) - 0.5f)
        }
        // ADR-189, ADR-226: the circles mirror to the left edge at the same 18 dp (ADR-234), under the title.
        circles.forEach {
            val b = described(it)
            assertTrue("$it is in the upper half", b.bottom <= window.center.y)
            assertEquals("$it is 18 dp from the start edge", window.left + dp(18), b.left, 1f)
        }
        assertTrue("the capsule is in the lower half", capsule().center.y >= window.center.y)
        assertTrue("the + is in the lower half", described("Agregar").top >= window.center.y)
        // ADR-226, ADR-234: the capsule mirrors to the left edge at 18 dp and the "+" under it keeps its 16 dp.
        assertEquals("the capsule is 18 dp from the start edge", window.left + dp(18), capsule().left, 1f)
        segments.forEach { assertEquals("$it is a segment of the capsule's width", capsule().left, described(it).left, 1f) }
        assertEquals("the + is Spacing.lg from the start edge", window.left + dp(16), described("Agregar").left, 1f)
        assertTrue("the + is under the capsule", described("Agregar").top >= capsule().bottom)
    }

    @Test
    fun leftHandedTheCirclesAreAtTheVeryTopLevelWithTheTitleWhichEndsBeforeThem() {
        // ADR-250 (b), spec 17 §3.2 and §3.7: mirrored, the circles still start at listTop (0 here), level with the title.
        launch(leftHanded = true)
        val settings = described("Configuración")
        val title = tagged(SHELL_TITLE_TAG)
        assertEquals("Configuración starts at listTop", 0f, settings.top, 1f)
        assertTrue("Configuración is level with the title", settings.top <= title.top && settings.bottom >= title.top)
        assertTrue("the title starts after the controls' column", title.left >= settings.right)
    }

    @Test
    fun leftHandedKeepsTheSameOrderAndGapAsRightHanded() {
        launch(leftHanded = true)
        val tops = controls.map { described(it).top }
        assertEquals("Configuración, Filtros, Pendientes, Notas, Terminadas, Más, then the + below them", tops.sorted(), tops)
        assertEquals("the gap between the circles is unchanged", dp(12), described("Filtros").top - described("Configuración").bottom, 1f)
        assertEquals("the gap between the capsule and the + is the same 12 dp", dp(12), described("Agregar").top - capsule().bottom, 1f)
    }

    /** NAV-28, ADR-234: the capsule, the circles and the "+" share one vertical axis, 44 dp from the thumb-side edge. */
    private fun assertOneAxis(leftHanded: Boolean) {
        launch(leftHanded)
        val axis = if (leftHanded) window().left + dp(44) else window().right - dp(44)
        (circles.map { it to described(it) } + listOf("the capsule" to capsule(), "the +" to described("Agregar"))).forEach { (name, bounds) ->
            assertEquals("the center of $name is on the shared axis", axis, bounds.center.x, 0.5f)
        }
    }

    @Test
    fun rightHandedTheCapsuleTheCirclesAndThePlusShareTheirAxis() {
        assertOneAxis(leftHanded = false)
    }

    @Test
    fun leftHandedTheCapsuleTheCirclesAndThePlusShareTheirAxis() {
        assertOneAxis(leftHanded = true)
    }

    @Test
    @Config(qualifiers = "w411dp-h440dp")
    fun inAShortWindowRightHandedTheCapsuleTheCirclesAndThePlusShareTheirAxis() {
        // ADR-231: the circles are in the bottom stack, above the capsule.
        assertOneAxis(leftHanded = false)
    }

    @Test
    @Config(qualifiers = "w411dp-h440dp")
    fun inAShortWindowLeftHandedTheCapsuleTheCirclesAndThePlusShareTheirAxis() {
        assertOneAxis(leftHanded = true)
    }

    @Test
    fun leftHandedPopoverOpensToTheRightOfTheCapsule() {
        // Spec 17 §3.7, ADR-226: left-handed, the popover opens on the content side, to the right of the capsule, 8 dp away,
        // its bottom at the "Más" segment's bottom; its width is 200 to 280 dp (UI-SPEC P-2).
        launch(leftHanded = true)
        openMore()
        assertEquals("the popover has its three rows", 3, count(MORE_ENTRY_TAG, byTag = true))
        val popover = popover()
        assertEquals("8 dp right of the capsule", capsule().right + dp(8), popover.left, 1f)
        assertEquals("its bottom is the Más segment's", moreSegment().bottom, popover.bottom, 1f)
        assertTrue("it is 200 to 280 dp wide", popover.width >= dp(200) - 1f && popover.width <= dp(280) + 1f)
        assertTrue("it is left of the window's right edge", popover.right <= window().right)
    }

    @Test
    fun rightHandedPopoverOpensToTheLeftOfTheCapsule() {
        launch(leftHanded = false)
        openMore()
        val popover = popover()
        assertEquals("8 dp left of the capsule", capsule().left - dp(8), popover.right, 1f)
        assertEquals("its bottom is the Más segment's", moreSegment().bottom, popover.bottom, 1f)
        assertTrue("it is right of the window's left edge", popover.left >= window().left)
    }

    @Test
    fun leftHandedTheButtonsOfThePanelOfATaskDoNotChangeSide() {
        launch(leftHanded = true)
        rule.onNodeWithText("a").performClick()
        waitFor { count("Borrar") > 0 }
        val (subtask, subnote) = button("Añadir subtarea") to button("Añadir subnota")
        assertTrue("$subtask, $subnote", subtask.right < subnote.left && subtask.top == subnote.top)
        val (delete, save) = button("Borrar") to button("Guardar cambios")
        assertTrue("$delete, $save", delete.right < save.left && delete.left == subtask.left && save.right == subnote.right)
    }

    @Test
    fun leftHandedUndoNoticeSitsRightOfThePlusStack() {
        launch(leftHanded = true)
        // Left-handed the list inset moves the whole row content off the controls on the left (ADR-233), so a touch works.
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { count("Deshacer") > 0 }
        val plus = described("Agregar")
        val undo = rule.onNodeWithText("Deshacer").fetchSemanticsNode().boundsInRoot
        assertTrue("the notice is right of the + stack (Q2)", undo.left > plus.right)
        assertEquals("the notice keeps its bottom anchor", true, undo.bottom > window().center.y)
        assertTrue("the wording is unchanged", count("Tarea completada") > 0)
    }

    @Test
    fun turningModoZurdoOnInSettingsMirrorsTheLayoutAtOnceWithoutRestarting() {
        launch(leftHanded = false)
        val before = currentActivity()
        assertTrue("the + starts at the end", described("Agregar").left >= window().center.x)
        circles.forEach { assertTrue("$it starts at the end", described(it).left >= window().center.x) }
        assertTrue("the capsule starts at the end", capsule().left >= window().center.x)

        rule.onNodeWithContentDescription("Configuración").performClick()
        waitFor { count(SETTINGS_LEFT_HANDED_TAG, byTag = true) > 0 }
        rule.onNodeWithTag(SETTINGS_LEFT_HANDED_TAG).performClick()
        waitFor { viewModel.settings.value.leftHanded }
        rule.runOnUiThread { viewModel.onBack() }
        waitFor { count(SHELL_TITLE_TAG, byTag = true) > 0 }

        assertTrue("the + moved to the start", described("Agregar").right <= window().center.x)
        circles.forEach { assertEquals("$it moved to the start edge at once", window().left + dp(18), described(it).left, 1f) }
        assertEquals("the capsule moved to the start edge at once", window().left + dp(18), capsule().left, 1f)
        assertEquals("its segments keep their order", segments.map { described(it).top }.sorted(), segments.map { described(it).top })
        assertSame("the activity was not recreated", before, currentActivity())
    }

    private fun currentActivity(): Activity = rule.activity

    @Test
    fun leftHandedRightSwipeStillMigratesNotCancels() {
        launch(leftHanded = true)
        swipeRow("a", 0.6f)
        waitFor { fileText().lines().contains("- [>] a") }
        assertTrue("a right swipe writes [>] and not [-]", !fileText().lines().contains("- [-] a"))
    }

    @Test
    fun leftHandedLeftSwipeStillCancelsNotMigrates() {
        launch(leftHanded = true)
        swipeRow("b", -0.6f)
        waitFor { fileText().lines().contains("- [-] b") }
        assertTrue("a left swipe writes [-] and not [>]", !fileText().lines().contains("- [>] b"))
    }

    // ---- The thumb side value ----

    @Test
    fun thumbSideFollowsTheSetting() {
        assertEquals(ThumbSide.Start, thumbSideOf(leftHanded = true))
        assertEquals(ThumbSide.End, thumbSideOf(leftHanded = false))
    }

    // ---- The ritual (D-10) ----

    private fun openRitual() {
        openMore()
        rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText("Ritual de migración")).performClick()
        waitFor { count(RITUAL_CARD_TAG, byTag = true) > 0 }
    }

    private fun button(label: String): Rect = rule.onNodeWithText(label).fetchSemanticsNode().boundsInRoot

    @Test
    fun rightHandedRitualKeepsHechaCancelarMigrarAtTheBottomEndAndSalirAtTheTopStart() {
        launch(leftHanded = false)
        openRitual()
        val window = window()
        assertTrue("Hecha, Cancelar, Migrar from the left", button("Hecha").left < button("Cancelar").left && button("Cancelar").left < button("Migrar").left)
        assertEquals("Migrar is Spacing.lg from the end edge", window.right - dp(16), button("Migrar").right, 1f)
        assertEquals("Salir is at the top start", window.left + dp(8), button("Salir").left, 1f)
    }

    @Test
    fun leftHandedRitualShowsMigrarCancelarHechaAtTheBottomStartAndSalirAtTheTopEnd() {
        launch(leftHanded = true)
        openRitual()
        val window = window()
        val labels = listOf("Migrar", "Cancelar", "Hecha").sortedBy { button(it).left }
        assertEquals("Migrar is nearest the left thumb", listOf("Migrar", "Cancelar", "Hecha"), labels)
        assertEquals("Migrar is Spacing.lg from the start edge", window.left + dp(16), button("Migrar").left, 1f)
        labels.forEach {
            assertTrue("$it is at the bottom", button(it).top >= window.center.y)
            assertTrue("$it is at least 48 dp tall", button(it).height >= dp(48) - 0.5f)
        }
        assertEquals("Salir is at the top end", window.right - dp(8), button("Salir").right, 1f)
        assertTrue("Salir is at the top", button("Salir").top < window.center.y)
    }

    @Test
    fun leftHandedMigrarWritesTheMigrationOfTheCardsTask() {
        launch(leftHanded = true)
        openRitual()
        rule.onNodeWithText("Migrar").performClick()
        waitFor { fileText().lines().contains("- [>] reciente") }
        assertTrue("only Migrar was applied", !fileText().lines().contains("- [x] reciente") && !fileText().lines().contains("- [-] reciente"))
    }

    @Test
    fun leftHandedCancelarAndHechaEachWriteTheirOwnDecision() {
        launch(leftHanded = true)
        openRitual()
        rule.onNodeWithText("Cancelar").performClick()
        waitFor { fileText().lines().contains("- [-] reciente") }
        waitFor { rule.onAllNodesWithText("Hecha").fetchSemanticsNodes().isNotEmpty() && count("vieja") > 0 }
        rule.onNodeWithText("Hecha").performClick()
        waitFor { fileText().lines().contains("- [x] vieja") }
        assertTrue("Cancelar wrote [-] for the first card", fileText().lines().contains("- [-] reciente"))
    }

    // ---- The inner screen (D-08, D-09, D-10, D-12) ----

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun rightHandedInnerScreenKeepsTheNavigationPaneOnTheLeft() {
        launch(leftHanded = false)
        assertTrue("the navigation pane is on the left", tagged(NAV_PANE_TAG).right <= tagged(CONTENT_PANE_TAG).left + 1f)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftHandedInnerScreenPutsTheContentOnTheLeftAtTwoThirdsAndTheNavigationOnTheRight() {
        launch(leftHanded = true)
        val window = window()
        val content = tagged(CONTENT_PANE_TAG)
        val nav = tagged(NAV_PANE_TAG)
        assertEquals("the content pane starts at the window's left edge", window.left, content.left, 1f)
        assertEquals("the content pane is 2/3", window.width * 2f / 3f, content.width, 1f)
        assertEquals("the navigation pane is 1/3", window.width / 3f, nav.width, 1f)
        assertTrue("the navigation pane is on the right", nav.left >= content.right - 1f)
    }

    /**
     * "Pantallas" of the old rail, the one-pane Filtros circle and the capsule's "Más": none exists on two panes (spec 17
     * §3.1, §3.3).
     */
    private val removedRailControls = listOf("Pantallas", "Filtros", "Más")

    private fun hasPaneTitle(title: String) =
        SemanticsMatcher("has the pane title $title") { it.config.getOrNull(SemanticsProperties.PaneTitle) == title }

    /** The floating sidebar is 8 dp inside the navigation pane on every side (Robolectric has no system bars, P-4). */
    private fun assertSidebarFloatsInsideThePane() {
        val nav = tagged(NAV_PANE_TAG)
        val sidebar = tagged(NAV_SIDEBAR_TAG)
        assertEquals("8 dp from the pane's left edge", nav.left + dp(8), sidebar.left, 1f)
        assertEquals("8 dp from the pane's right edge", nav.right - dp(8), sidebar.right, 1f)
        assertEquals("8 dp from the pane's top", nav.top + dp(8), sidebar.top, 1f)
        assertEquals("8 dp from the pane's bottom", nav.bottom - dp(8), sidebar.bottom, 1f)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftHandedInnerScreenPutsTheSidebarAtTheRightEdgeInsetEightDpAndThePlusAtTheBottomStartOfTheContentPane() {
        launch(leftHanded = true)
        val content = tagged(CONTENT_PANE_TAG)
        assertSidebarFloatsInsideThePane()
        assertEquals("the sidebar is 8 dp from the window's right edge", window().right - dp(8), tagged(NAV_SIDEBAR_TAG).right, 1f)
        removedRailControls.forEach { assertEquals("no $it control on two panes", 0, rule.onAllNodesWithContentDescription(it).fetchSemanticsNodes().size) }
        // Nothing inside the sidebar changes side (ADR-191): the gear stays at the end of its header.
        val gear = described("Configuración")
        assertEquals("the gear is at the end of the header", tagged(NAV_HEADER_TAG).right, gear.right, 1f)
        assertTrue("the gear is at the top of the sidebar", gear.top < tagged(NAV_SIDEBAR_TAG).center.y)
        assertTrue("the gear is at least 48 dp", gear.width >= dp(48) - 0.5f && gear.height >= dp(48) - 0.5f)
        val plus = described("Agregar")
        assertTrue("the + is inside the content pane", plus.left >= content.left - 1f && plus.right <= content.right + 1f)
        assertTrue("the + is in the start half of the content pane", plus.right <= content.center.x)
        assertTrue("the + is at the bottom of the content pane", plus.top >= content.center.y)
        assertTrue("the + is at least 48 dp", plus.width >= dp(48) - 0.5f && plus.height >= dp(48) - 0.5f)
        assertEquals("the + is Spacing.lg from the window's left edge", window().left + dp(16), plus.left, 1f)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftHandedInnerScreenHasNoRailAndNoMenu() {
        launch(leftHanded = true)
        removedRailControls.forEach { assertEquals("no $it control on two panes", 0, rule.onAllNodesWithContentDescription(it).fetchSemanticsNodes().size) }
        // A menu state on two panes is closed at once and no popover is drawn for it (spec 17 section 6).
        rule.runOnUiThread { viewModel.openMenu() }
        waitFor { !viewModel.menuOpen.value }
        assertEquals("no popover pane is drawn", 0, rule.onAllNodes(hasPaneTitle("Más")).fetchSemanticsNodes().size)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun turningModoZurdoOnWithThePhoneOpenMovesTheSidebarAndThePlusAtOnce() {
        launch(leftHanded = false)
        assertSidebarFloatsInsideThePane()
        assertEquals("the sidebar starts 8 dp from the window's left edge", window().left + dp(8), tagged(NAV_SIDEBAR_TAG).left, 1f)
        runBlocking { preferences.setLeftHanded(true) }
        waitFor { viewModel.settings.value.leftHanded }
        waitFor { tagged(NAV_PANE_TAG).left >= tagged(CONTENT_PANE_TAG).right - 1f }
        assertSidebarFloatsInsideThePane()
        assertEquals("the sidebar moved to the right edge", window().right - dp(8), tagged(NAV_SIDEBAR_TAG).right, 1f)
        val sidebar = tagged(NAV_SIDEBAR_TAG)
        val gear = described("Configuración")
        assertTrue("the gear moved with the sidebar", gear.left >= sidebar.left - 1f && gear.right <= sidebar.right + 1f)
        assertTrue("the + moved to the start of the content pane", described("Agregar").right <= tagged(CONTENT_PANE_TAG).center.x)
        removedRailControls.forEach { assertEquals("still no $it control", 0, rule.onAllNodesWithContentDescription(it).fetchSemanticsNodes().size) }
    }

    /** On two panes the ritual opens from its row in the sidebar's "Pantallas" rows (spec 17 section 3.3). */
    private fun openRitualFromTheSidebar() {
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + "RITUAL").performClick()
        waitFor { count(RITUAL_CARD_TAG, byTag = true) > 0 }
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftHandedInnerScreenRitualHasItsButtonsAtTheContentPanesBottomStartAndSalirAtItsTopEnd() {
        launch(leftHanded = true)
        openRitualFromTheSidebar()
        val content = tagged(CONTENT_PANE_TAG)
        assertEquals("Migrar is Spacing.lg from the content pane's start edge", content.left + dp(16), button("Migrar").left, 1f)
        assertTrue("Migrar, Cancelar, Hecha from the left", button("Migrar").left < button("Cancelar").left && button("Cancelar").left < button("Hecha").left)
        assertEquals("Salir is at the content pane's top end", content.right - dp(8), button("Salir").right, 1f)
    }

    /** Swipes the row whose text is [text] by [fraction] of the list width; negative is a left swipe. */
    private fun swipeRow(text: String, fraction: Float) {
        val y = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center.y
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val width = list.fetchSemanticsNode().size.width.toFloat()
        list.performTouchInput {
            // Left-handed, a right swipe starts clear of the capsule and the circles on the left (spec 17 §3.6, ADR-247).
            val startX = if (fraction > 0f) width * 0.3f else width * 0.9f
            swipe(start = Offset(startX, y), end = Offset(startX + width * fraction, y), durationMillis = 300)
        }
        rule.waitForIdle()
    }
}
