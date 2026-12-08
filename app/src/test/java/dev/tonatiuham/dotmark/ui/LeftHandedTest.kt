package dev.tonatiuham.dotmark.ui

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.SCREENS_MENU_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.layout.plusOrigin
import dev.tonatiuham.dotmark.ui.layout.thumbSideOf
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
 * LAY-06 and SC-07 under Robolectric (spec 14 section 3.6, D-08 to D-11, Q2): with "Modo zurdo" on, the "+", the rail, the
 * screens menu, the ritual buttons and the inner panes mirror, live and on both screens, and nothing else changes side
 * (swipes keep their directions, D-11). The bounds are those of the semantics nodes in the root; the window has no insets.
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

    private val controls = listOf("Pantallas", "Filtrar", "Configuración", "Agregar")

    private fun openMenu() {
        rule.onNodeWithContentDescription("Pantallas").performClick()
        rule.waitForIdle()
    }

    private fun fileText() = file.readText()

    /**
     * From the window edge on the thumb side to the near edge of a menu entry: the panel's Spacing.lg margin plus its inner
     * inset (24 dp, measured with the right-handed layout, which this test class also pins).
     */
    private fun menuEdgeToEntry(): Float = dp(16 + 24)

    // ---- Outer screen: "+", rail, screens menu, undo notice (D-09, Q2) ----

    @Test
    fun rightHandedKeepsThePlusAndTheRailAtTheBottomEnd() {
        launch(leftHanded = false)
        val window = window()
        controls.forEach {
            val b = described(it)
            assertTrue("$it is in the end half", b.left >= window.center.x)
            assertTrue("$it is in the lower half", b.top >= window.center.y)
        }
        assertEquals("the + is Spacing.lg from the end edge", window.right - dp(16), described("Agregar").right, 1f)
    }

    @Test
    fun leftHandedPlacesThePlusAndTheRailAtTheBottomStartWithTargetsOf48dp() {
        launch(leftHanded = true)
        val window = window()
        controls.forEach {
            val b = described(it)
            assertTrue("$it is in the start half", b.right <= window.center.x)
            assertTrue("$it is in the lower half", b.top >= window.center.y)
            assertTrue("$it is at least 48 dp wide", b.width >= dp(48) - 0.5f)
            assertTrue("$it is at least 48 dp tall", b.height >= dp(48) - 0.5f)
        }
        assertEquals("the + is Spacing.lg from the start edge", window.left + dp(16), described("Agregar").left, 1f)
        // The rail's buttons sit inside the rail's own padding, which starts at the same Spacing.lg.
        listOf("Pantallas", "Filtrar", "Configuración").forEach {
            assertEquals("$it is left-aligned in the stack", window.left + dp(16 + 8), described(it).left, 1f)
        }
    }

    @Test
    fun leftHandedKeepsTheSameOrderAndGapAsRightHanded() {
        launch(leftHanded = true)
        val tops = controls.map { described(it).top }
        assertEquals("the rail top to bottom, then the + below it", tops.sorted(), tops)
        assertEquals("the gap between the rail and the + is unchanged", dp(16), described("Agregar").top - described("Configuración").bottom, 1f)
    }

    @Test
    fun leftHandedMenuOpensFromTheStartEdgeAndKeepsItsWidth() {
        launch(leftHanded = true)
        val window = window()
        openMenu()
        val entries = rule.onAllNodesWithTag(SCREENS_MENU_ENTRY_TAG)
        assertEquals("the menu has its six entries", 6, entries.fetchSemanticsNodes().size)
        val first = entries[0].fetchSemanticsNode().boundsInRoot
        assertEquals("the panel's left bound is the start padding", window.left + menuEdgeToEntry(), first.left, 1f)
        assertTrue("the panel is not at the end", first.right < window.right - menuEdgeToEntry() - 1f)
        val expectedWidth = minOf(window.width * 0.8f, dp(320)) - 2 * (menuEdgeToEntry() - dp(16))
        assertEquals("the panel is 80% of the window, at most 320 dp", expectedWidth, first.width, 1f)
    }

    @Test
    fun rightHandedMenuStillOpensFromTheEndEdge() {
        launch(leftHanded = false)
        val window = window()
        openMenu()
        val first = rule.onAllNodesWithTag(SCREENS_MENU_ENTRY_TAG)[0].fetchSemanticsNode().boundsInRoot
        assertEquals("the panel's right bound is the end padding", window.right - menuEdgeToEntry(), first.right, 1f)
    }

    @Test
    fun leftHandedUndoNoticeSitsRightOfThePlusStack() {
        launch(leftHanded = true)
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

        rule.onNodeWithContentDescription("Configuración").performClick()
        waitFor { count(SETTINGS_LEFT_HANDED_TAG, byTag = true) > 0 }
        rule.onNodeWithTag(SETTINGS_LEFT_HANDED_TAG).performClick()
        waitFor { viewModel.settings.value.leftHanded }
        rule.runOnUiThread { viewModel.onBack() }
        waitFor { count(SHELL_TITLE_TAG, byTag = true) > 0 }

        assertTrue("the + moved to the start", described("Agregar").right <= window().center.x)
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
    fun thumbSideFollowsTheSettingAndTheSheetOriginIsThePlusCorner() {
        assertEquals(ThumbSide.Start, thumbSideOf(leftHanded = true))
        assertEquals(ThumbSide.End, thumbSideOf(leftHanded = false))
        assertEquals("a sheet grows from the bottom end corner", 1f, ThumbSide.End.plusOrigin().pivotFractionX, 0f)
        assertEquals("a sheet grows from the bottom start corner", 0f, ThumbSide.Start.plusOrigin().pivotFractionX, 0f)
        assertEquals("both corners are at the bottom", 1f, ThumbSide.Start.plusOrigin().pivotFractionY, 0f)
    }

    // ---- The ritual (D-10) ----

    private fun openRitual() {
        openMenu()
        rule.onNode(hasTestTag(SCREENS_MENU_ENTRY_TAG) and hasText("Ritual de migración")).performClick()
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

    private val railControls = listOf("Pantallas", "Filtrar", "Configuración")

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftHandedInnerScreenPutsTheRailAtTheBottomEndOfThePanelAndThePlusAtTheBottomStartOfTheContentPane() {
        launch(leftHanded = true)
        val nav = tagged(NAV_PANE_TAG)
        val content = tagged(CONTENT_PANE_TAG)
        railControls.forEach {
            val b = described(it)
            assertTrue("$it is inside the navigation pane", b.left >= nav.left - 1f && b.right <= nav.right + 1f)
            assertTrue("$it is in the end half of the navigation pane", b.left >= nav.center.x)
            assertTrue("$it is at the bottom of the navigation pane", b.top >= nav.center.y)
            assertTrue("$it is at least 48 dp", b.width >= dp(48) - 0.5f && b.height >= dp(48) - 0.5f)
        }
        assertEquals("the rail is Spacing.lg from the window's right edge", window().right - dp(16), described("Configuración").right + dp(8), 1f)
        val plus = described("Agregar")
        assertTrue("the + is inside the content pane", plus.left >= content.left - 1f && plus.right <= content.right + 1f)
        assertTrue("the + is in the start half of the content pane", plus.right <= content.center.x)
        assertTrue("the + is at the bottom of the content pane", plus.top >= content.center.y)
        assertTrue("the + is at least 48 dp", plus.width >= dp(48) - 0.5f && plus.height >= dp(48) - 0.5f)
        assertEquals("the + is Spacing.lg from the window's left edge", window().left + dp(16), plus.left, 1f)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftHandedInnerScreenMenuIs320dpAndAnchoredAtTheWindowsBottomEndOverThePanel() {
        launch(leftHanded = true)
        val window = window()
        val content = tagged(CONTENT_PANE_TAG)
        openMenu()
        val first = rule.onAllNodesWithTag(SCREENS_MENU_ENTRY_TAG)[0].fetchSemanticsNode().boundsInRoot
        assertEquals("the panel ends at the window's end padding, the rail's corner", window.right - menuEdgeToEntry(), first.right, 1f)
        assertEquals("the panel is capped at 320 dp", dp(320) - 2 * (menuEdgeToEntry() - dp(16)), first.width, 1f)
        assertTrue("the panel reaches over the edge of the content pane", first.left < content.right)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun turningModoZurdoOnWithThePhoneOpenMovesThePanelTheRailTheMenuAndThePlusAtOnce() {
        launch(leftHanded = false)
        assertTrue("the rail starts in the left panel", described("Filtrar").right <= tagged(NAV_PANE_TAG).right + 1f)
        runBlocking { preferences.setLeftHanded(true) }
        waitFor { viewModel.settings.value.leftHanded }
        waitFor { tagged(NAV_PANE_TAG).left >= tagged(CONTENT_PANE_TAG).right - 1f }
        val nav = tagged(NAV_PANE_TAG)
        assertTrue("the rail moved with the panel", described("Filtrar").left >= nav.left - 1f && described("Filtrar").right <= nav.right + 1f)
        assertTrue("the + moved to the start of the content pane", described("Agregar").right <= tagged(CONTENT_PANE_TAG).center.x)
        openMenu()
        val first = rule.onAllNodesWithTag(SCREENS_MENU_ENTRY_TAG)[0].fetchSemanticsNode().boundsInRoot
        assertEquals("the menu now opens at the end", window().right - menuEdgeToEntry(), first.right, 1f)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun leftHandedInnerScreenRitualHasItsButtonsAtTheContentPanesBottomStartAndSalirAtItsTopEnd() {
        launch(leftHanded = true)
        openRitual()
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
            val startX = if (fraction > 0f) width * 0.2f else width * 0.9f
            swipe(start = Offset(startX, y), end = Offset(startX + width * fraction, y), durationMillis = 300)
        }
        rule.waitForIdle()
    }
}
