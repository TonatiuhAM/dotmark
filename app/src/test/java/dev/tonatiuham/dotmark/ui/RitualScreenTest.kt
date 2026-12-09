package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.layout.SCREENS_MENU_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CHILD_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_EMPTY_TAG
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * RIT-01, RIT-02 and LAY-02 (the ritual entry) end to end over real temp files: the sixth menu entry and its mark, the
 * full-screen ritual without rail, "+" or skip control, the decisions by button, swipe and circle, the undo notice, the
 * closing message, "Salir" and back, the empty state and the card children (ADR-149, ADR-150, ADR-159). Synthetic text.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RitualScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 4)
    private val tomorrow = today.plusDays(1)
    private lateinit var file: File
    private lateinit var preferences: InMemoryPreferencesStore
    private lateinit var viewModel: AppViewModel

    /** "reciente" (12-03, newest) is the first card and "vieja" (12-01) the second; "de hoy" is not queued. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(LocalDate.of(2026, 12, 1)), "- [ ] vieja", "",
        dayHeading(LocalDate.of(2026, 12, 3)), "- [ ] reciente", "",
        dayHeading(today), "- [ ] de hoy",
    )

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun launch(lines: List<String> = journal) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(lines))
        preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        waitFor { count(SHELL_TITLE_TAG, byTag = true) > 0 }
    }

    private fun count(text: String, byTag: Boolean = false): Int =
        if (byTag) {
            rule.onAllNodesWithTag(text).fetchSemanticsNodes().size
        } else {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().size
        }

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

    private fun waitForText(text: String) = waitFor { count(text) > 0 }

    private fun waitForNoText(text: String) = waitFor { count(text) == 0 }

    private fun fileText(): String = file.readText()

    private fun lastRitualDate(): LocalDate? = runBlocking { preferences.settings().first().lastRitualDate }

    private val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))

    /** "Más" of the section capsule opens the screens menu (until the popover of 05.1-09). */
    private fun openMenu() {
        rule.onNode(hasContentDescription("Más") and inCapsule).performClick()
        rule.waitForIdle()
    }

    /** Pendientes, Notas and Terminadas have their own segment in the capsule (spec 17 §3.2). */
    private fun tapSegment(name: String) {
        rule.onNode(hasContentDescription(name) and inCapsule).performClick()
        rule.waitForIdle()
    }

    private fun chooseInMenu(name: String) {
        rule.onNode(hasTestTag(SCREENS_MENU_ENTRY_TAG) and hasText(name)).performClick()
        rule.waitForIdle()
    }

    private fun openRitual() {
        openMenu()
        chooseInMenu("Ritual de migración")
        waitFor { count(RITUAL_CARD_TAG, byTag = true) + count(RITUAL_EMPTY_TAG, byTag = true) > 0 }
    }

    private fun title(): String? =
        rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().firstOrNull()
            ?.config?.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }

    /** Waits until the decision button called [label] is enabled again, which is when the write of the last decision ended. */
    private fun waitForButton(label: String) = waitFor {
        rule.onAllNodes(hasText(label) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun theMenuEndsWithTheRitualEntryAndMarksItDoneOnlyWhenTheStoredDateIsToday() {
        launch()
        openMenu()
        val entries = rule.onAllNodesWithTag(SCREENS_MENU_ENTRY_TAG)
        entries.assertCountEquals(6)
        entries[5].assertTextEquals("Ritual de migración")
        assertEquals("a fresh install has no ritual date", 0, count("✓ hecho hoy"))
        viewModel.closeMenu()
        rule.waitForIdle()

        runBlocking { preferences.setLastRitualDate(today) }
        waitFor { viewModel.settings.value.lastRitualDate == today }
        openMenu()
        waitForText("✓ hecho hoy")
        entries[5].assertTextEquals("Ritual de migración", "✓ hecho hoy")
        viewModel.closeMenu()
        rule.waitForIdle()

        runBlocking { preferences.setLastRitualDate(today.minusDays(1)) }
        waitFor { viewModel.settings.value.lastRitualDate == today.minusDays(1) }
        openMenu()
        assertEquals("yesterday's ritual is not done today", 0, count("✓ hecho hoy"))
    }

    @Test
    fun theRitualIsFullScreenWithTheDecisionsAndNoCapsulePlusOrSkipControl() {
        launch()
        openRitual()

        rule.onNodeWithTag(RITUAL_CARD_TAG).assertIsDisplayed()
        assertEquals("the newest task is the first card", 1, count("reciente"))
        assertEquals("only the first card shows", 0, count("vieja"))
        listOf("Migrar", "Cancelar", "Hecha", "Salir").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        // The ritual has none of the floating controls (spec 17 §3.2): no "+", no capsule segment, no circle.
        listOf("Agregar", "Pendientes", "Más", "Filtros", "Configuración").forEach {
            rule.onAllNodesWithContentDescription(it).assertCountEquals(0)
        }
        rule.onAllNodesWithTag(SECTION_CAPSULE_TAG).assertCountEquals(0)
        listOf("Saltar", "Omitir").forEach {
            rule.onAllNodesWithText(it, substring = true, ignoreCase = true).assertCountEquals(0)
            rule.onAllNodesWithContentDescription(it, substring = true, ignoreCase = true).assertCountEquals(0)
        }
        assertEquals("entering writes nothing and stores no date", null, lastRitualDate())
    }

    @Test
    fun migrarThenHechaWriteBothDecisionsReturnToPendientesWithTheClosingMessageAndMarkTheMenu() {
        launch()
        openRitual()

        rule.onNodeWithText("Migrar").performClick()
        waitFor { fileText().contains("- [>] reciente") }
        waitForText("vieja")
        waitForButton("Hecha")
        assertTrue("the copy sits under tomorrow's heading", fileText().contains(dayHeading(tomorrow) + "\n- [ ] reciente"))

        rule.onNodeWithText("Hecha").performClick()
        waitFor { fileText().contains("- [x] vieja") }
        waitForText("Ritual completado")

        assertEquals("Pendientes", title())
        assertEquals(today, lastRitualDate())
        assertEquals("the ritual is gone", 0, count(RITUAL_CARD_TAG, byTag = true))
        assertTrue("the date is not in the markdown file", !fileText().contains("2026-12-04"))
        openMenu()
        waitForText("✓ hecho hoy")
    }

    @Test
    fun cancelarOffersUndoAndUndoRestoresTheBytesAndBringsTheCardBack() {
        launch()
        openRitual()
        val original = file.readBytes()

        rule.onNodeWithText("Cancelar").performClick()
        waitFor { fileText().contains("- [-] reciente") }
        waitForText("Tarea cancelada")
        rule.onNodeWithText("Deshacer").assertExists()
        waitForText("vieja")

        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        waitForText("reciente")
        assertEquals("the undone task is the first card again", 0, count("vieja"))
        waitForNoText("Deshacer")
    }

    @Test
    fun circleTapMarksTheTaskDone() {
        launch()
        openRitual()

        rule.onNodeWithContentDescription("Marcar como hecha").performClick()

        waitFor { fileText().contains("- [x] reciente") }
        waitForText("vieja")
    }

    @Test
    fun salirReturnsToPendientesWithTheFileUnchangedAndNoRitualDate() {
        launch()
        val original = file.readBytes()
        openRitual()

        rule.onNodeWithText("Salir").performClick()
        rule.waitForIdle()

        assertEquals("Pendientes", title())
        assertArrayEquals(original, file.readBytes())
        assertNull(lastRitualDate())
        // The next entry shows the same queue.
        openRitual()
        rule.onNodeWithTag(RITUAL_CARD_TAG).assertIsDisplayed()
        assertEquals(1, count("reciente"))
    }

    @Test
    fun salirAfterADecisionKeepsItWrittenAndStoresNoDate() {
        launch()
        openRitual()
        rule.onNodeWithText("Hecha").performClick()
        waitFor { fileText().contains("- [x] reciente") }
        waitForText("vieja")
        waitForButton("Hecha")

        rule.onNodeWithText("Salir").performClick()
        rule.waitForIdle()

        assertEquals("Pendientes", title())
        assertTrue(fileText().contains("- [x] reciente"))
        assertNull("leaving midway does not count as a ritual", lastRitualDate())
        openRitual()
        assertEquals("only what is still pending is queued", 1, count("vieja"))
    }

    @Test
    fun backFromTheRitualReturnsToTheScreenItWasOpenedFrom() {
        launch()
        tapSegment("Terminadas")
        assertEquals("Terminadas", title())
        val original = file.readBytes()
        openRitual()

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        assertEquals("Terminadas", title())
        assertArrayEquals(original, file.readBytes())
        assertNull(lastRitualDate())
    }

    @Test
    fun swipingTheCardRightPastTheThresholdMigratesIt() {
        launch()
        openRitual()

        rule.onNodeWithTag(RITUAL_CARD_TAG).performTouchInput {
            swipe(start = Offset(width * 0.3f, centerY), end = Offset(width * 0.95f, centerY), durationMillis = 300)
        }

        waitFor { fileText().contains("- [>] reciente") }
        waitForText("Tarea migrada")
        waitForText("vieja")
    }

    @Test
    fun swipingTheCardLeftPastTheThresholdCancelsIt() {
        launch()
        openRitual()

        rule.onNodeWithTag(RITUAL_CARD_TAG).performTouchInput {
            swipe(start = Offset(width * 0.7f, centerY), end = Offset(width * 0.05f, centerY), durationMillis = 300)
        }

        waitFor { fileText().contains("- [-] reciente") }
        waitForText("Tarea cancelada")
    }

    @Test
    fun withNoEarlierPendingTaskTheRitualShowsTheEmptyStateStoresTodayAndTheMenuMarksIt() {
        launch(
            listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1)), "- [x] hecha", "", dayHeading(today), "- [ ] de hoy"),
        )
        val original = file.readBytes()

        openRitual()

        rule.onNodeWithText("No hay pendientes anteriores").assertIsDisplayed()
        rule.onAllNodesWithText("Migrar").assertCountEquals(0)
        rule.onAllNodesWithText("Salir").assertCountEquals(1)
        waitFor { lastRitualDate() == today }
        assertArrayEquals("an empty ritual writes nothing to the file", original, file.readBytes())

        rule.onNodeWithText("Salir").performClick()
        rule.waitForIdle()
        assertEquals("Pendientes", title())
        openMenu()
        waitForText("✓ hecho hoy")
    }

    @Test
    fun theCardShowsTheDirectChildrenReadOnlyAndNotTheGrandchildren() {
        launch(
            listOf(
                "# 2026", "",
                dayHeading(LocalDate.of(2026, 12, 3)),
                "- [ ] \$CASA: padre largo",
                "\t- [x] hija hecha",
                "\t- nota hija",
                "\t- [ ] hija pendiente",
                "\t\t- [ ] nieta",
            ),
        )
        openRitual()

        rule.onNodeWithText("padre largo").assertIsDisplayed()
        rule.onNodeWithText("CASA").assertIsDisplayed()
        rule.onNodeWithText("hija hecha").assertExists()
        rule.onNodeWithText("nota hija").assertExists()
        rule.onNodeWithText("hija pendiente").assertExists()
        assertEquals("a grandchild is not on the card (ADR-159)", 0, count("nieta"))
        rule.onAllNodesWithTag(RITUAL_CHILD_TAG).assertCountEquals(3)
        // Read-only: only the circle of the card itself is an action.
        rule.onAllNodesWithContentDescription("Marcar como hecha").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("Marcar como pendiente").assertCountEquals(0)
    }

    @Test
    fun aDiscardedDecisionShowsTheBannerOverTheRitual() {
        launch()
        openRitual()

        val info = DiscardInfo(
            attempted = AttemptedAction(ActionKind.CANCEL, "- [ ] reciente"),
            lineBefore = listOf("- [ ] reciente"),
            lineNow = listOf("- [ ] otra"),
            reason = DiscardReason.TARGET_CHANGED,
        )
        rule.runOnUiThread { viewModel.handle(UseCaseResult.Warn(info)) }

        waitForText("No se aplicó el cambio: el archivo cambió mientras tanto.")
        rule.onNodeWithText("Ver qué pasó").assertIsDisplayed()
        rule.onNodeWithTag(RITUAL_CARD_TAG).assertIsDisplayed()
    }
}
