package dev.tonatiuham.dotmark.ui

import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.TaskUseCases
import dev.tonatiuham.dotmark.domain.UndoStack
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.ritual.Decision
import dev.tonatiuham.dotmark.ui.ritual.RitualEvent
import dev.tonatiuham.dotmark.ui.ritual.RitualPhase
import dev.tonatiuham.dotmark.ui.ritual.RitualViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

/**
 * RIT-01 and RIT-02 logic over real temp files: the queue order, every decision written through the anchored use cases,
 * the empty and completed endings with the stored date, exit without writing, the re-projection after an external
 * change and the busy guard (T-04-28, T-04-29). Synthetic text only.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RitualViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 4)
    private val clock = Clock { today }
    private val d1 = LocalDate.of(2026, 12, 1)
    private val d3 = LocalDate.of(2026, 12, 3)
    private val tomorrow = today.plusDays(1)

    private lateinit var file: File
    private lateinit var repository: FileRepository
    private lateinit var watcher: FakeFileWatcher
    private lateinit var preferences: InMemoryPreferencesStore
    private lateinit var viewModel: RitualViewModel
    private val results = mutableListOf<UseCaseResult>()
    private val events = mutableListOf<RitualEvent>()
    private val collectors = CoroutineScope(Dispatchers.Unconfined)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        collectors.cancel()
        if (::viewModel.isInitialized) viewModel.endAndWait()
        Dispatchers.resetMain()
    }

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** The journal of the examples: "vieja" on 12-01, "reciente" on 12-03 and "de hoy" on 12-04 (today, not queued). */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] vieja", "",
        dayHeading(d3), "- [ ] reciente", "",
        dayHeading(today), "- [ ] de hoy",
    )

    private fun openJournal(lines: List<String> = journal) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(lines))
        preferences = InMemoryPreferencesStore()
        watcher = FakeFileWatcher()
        repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking {
            repository.setActiveFile(file.absolutePath)
            repository.startObserving()
        }
        viewModel = RitualViewModel(repository, TaskUseCases(repository, UndoStack(), clock), preferences, clock)
        collectors.launch { viewModel.results.collect { results += it } }
        collectors.launch { viewModel.events.collect { events += it } }
        waitFor { viewModel.queue.value.isNotEmpty() || lines == EMPTY_JOURNAL }
    }

    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
        }
    }

    private fun active(): RitualPhase.Active = viewModel.phase.value as RitualPhase.Active

    private fun activeText(): String? = (viewModel.phase.value as? RitualPhase.Active)?.card?.text

    private fun lastRitualDate(): LocalDate? = runBlocking { preferences.settings().first().lastRitualDate }

    /** An editor outside the app rewrites the file; the watcher reports it and the repository reloads after its debounce. */
    private fun externalRewrite(lines: List<String>) {
        file.writeBytes(bytesOf(lines))
        watcher.emit(null)
    }

    @Test
    fun startGivesTheNewestEarlierTaskFirstAndNeverTodaysTask() {
        openJournal()
        assertEquals(RitualPhase.Inactive, viewModel.phase.value)

        viewModel.start()

        assertEquals("reciente", active().card.text)
        assertEquals(listOf("reciente", "vieja"), viewModel.queue.value.map { it.text })
        assertNull("a ritual that only started has no date", lastRitualDate())
    }

    @Test
    fun migratingThenFinishingTheQueueWritesBothDecisionsCompletesAndStoresTheDate() {
        openJournal()
        viewModel.start()

        viewModel.decide(active().card, Decision.MIGRATE)
        waitFor { activeText() == "vieja" }
        val afterMigrate = file.readText()
        assertTrue(afterMigrate.contains("- [>] reciente"))
        assertTrue("the copy sits under tomorrow's heading", afterMigrate.contains(dayHeading(tomorrow) + "\n- [ ] reciente"))
        assertEquals("nothing is stored while the queue has cards", null, lastRitualDate())

        viewModel.decide(active().card, Decision.DONE)
        waitFor { viewModel.phase.value == RitualPhase.Completed }

        assertTrue(file.readText().contains("- [x] vieja"))
        assertEquals(today, lastRitualDate())
        waitFor { events.isNotEmpty() }
        assertEquals(listOf<RitualEvent>(RitualEvent.Completed), events)
        assertEquals("the two decisions are the only results", 2, results.size)
        assertTrue(results.all { it is UseCaseResult.Done })
        assertTrue("the date never goes into the markdown file", !file.readText().contains("2026-12-04"))
    }

    @Test
    fun cancellingWritesTheCancelledStateAndOffersUndoOfThatKind() {
        openJournal()
        viewModel.start()

        viewModel.decide(active().card, Decision.CANCEL)
        waitFor { activeText() == "vieja" }

        assertTrue(file.readText().contains("- [-] reciente"))
        val done = results.single() as UseCaseResult.Done
        assertEquals(dev.tonatiuham.dotmark.domain.UndoKind.CANCELLED, done.offerUndo)
    }

    @Test
    fun startingWithNoEarlierPendingTaskIsEmptyAndStoresTodayAsTheRitualDate() {
        openJournal(EMPTY_JOURNAL)

        viewModel.start()

        waitFor { viewModel.phase.value == RitualPhase.Empty }
        assertEquals(today, lastRitualDate())
        assertTrue("an empty ritual is not a completion event", events.isEmpty())
    }

    @Test
    fun exitingBeforeAnyDecisionLeavesTheFileAndTheStoredDateUnchanged() {
        openJournal()
        val before = file.readBytes()
        viewModel.start()
        assertEquals("reciente", active().card.text)

        viewModel.exit()

        assertEquals(RitualPhase.Inactive, viewModel.phase.value)
        assertArrayEquals(before, file.readBytes())
        assertNull(lastRitualDate())
        assertTrue(results.isEmpty())

        // The next entry shows the same queue.
        viewModel.start()
        assertEquals(listOf("reciente", "vieja"), viewModel.queue.value.map { it.text })
        assertEquals("reciente", active().card.text)
    }

    @Test
    fun exitingAfterADecisionKeepsItWrittenAndTheNextEntryHoldsTheRest() {
        openJournal()
        viewModel.start()
        viewModel.decide(active().card, Decision.DONE)
        waitFor { activeText() == "vieja" }

        viewModel.exit()
        viewModel.start()

        assertTrue(file.readText().contains("- [x] reciente"))
        assertEquals("vieja", active().card.text)
        assertNull("exiting midway does not count as a ritual", lastRitualDate())
    }

    @Test
    fun anExternalChangeThatResolvesTheShownTaskMovesTheRitualToTheNextCard() {
        openJournal()
        viewModel.start()
        assertEquals("reciente", active().card.text)

        externalRewrite(
            listOf(
                "# 2026", "",
                dayHeading(d1), "- [ ] vieja", "",
                dayHeading(d3), "- [x] reciente", "",
                dayHeading(today), "- [ ] de hoy",
            ),
        )

        waitFor { activeText() == "vieja" }
        assertEquals(listOf("vieja"), viewModel.queue.value.map { it.text })
    }

    @Test
    fun aDecisionOnALineThatChangedOutsideIsReportedAndTheTaskIsShownAgainWithItsCurrentState() {
        openJournal()
        viewModel.start()
        val stale = active().card
        externalRewrite(
            listOf(
                "# 2026", "",
                dayHeading(d1), "- [ ] vieja", "",
                dayHeading(d3), "- [ ] reciente editada", "",
                dayHeading(today), "- [ ] de hoy",
            ),
        )
        waitFor { activeText() == "reciente editada" }
        val changed = file.readBytes()

        viewModel.decide(stale, Decision.CANCEL)
        waitFor { results.isNotEmpty() }

        assertTrue("the stale decision is discarded, not written elsewhere", results.single() is UseCaseResult.Warn)
        assertArrayEquals(changed, file.readBytes())
        assertEquals("reciente editada", active().card.text)
    }

    @Test
    fun theQueueRunningOutBecauseOfAnExternalChangeCompletesTheRitual() {
        openJournal()
        viewModel.start()

        externalRewrite(listOf("# 2026", "", dayHeading(d1), "- [x] vieja", "", dayHeading(d3), "- [x] reciente"))

        waitFor { viewModel.phase.value == RitualPhase.Completed }
        assertEquals(today, lastRitualDate())
    }

    @Test
    fun aSecondDecisionWhileTheFirstWriteRunsIsIgnored() {
        openJournal()
        viewModel.start()
        val first = active().card
        val second = viewModel.queue.value[1]

        // Main is unconfined here, so the first decision is already in flight when the second call arrives.
        viewModel.decide(first, Decision.DONE)
        viewModel.decide(second, Decision.CANCEL)
        waitFor { results.isNotEmpty() && !viewModel.busy.value }

        assertEquals(1, results.size)
        val text = file.readText()
        assertTrue(text.contains("- [x] reciente"))
        assertTrue("the ignored decision wrote nothing", text.contains("- [ ] vieja"))
    }

    @Test
    fun aSecondDecisionOnTheCardThatWasJustDecidedIsIgnoredNotReportedAsADiscard() {
        openJournal()
        viewModel.start()
        val first = active().card

        viewModel.decide(first, Decision.DONE)
        waitFor { results.isNotEmpty() && !viewModel.busy.value }
        // The card on screen is still the old one for a moment: tapping it again must not write or report anything.
        viewModel.decide(first, Decision.CANCEL)
        Thread.sleep(200)

        assertEquals(1, results.size)
        assertTrue(results.single() is UseCaseResult.Done)
        val text = file.readText()
        assertTrue(text.contains("- [x] reciente"))
        assertTrue("the ignored decision wrote nothing", text.contains("- [ ] vieja"))
    }

    @Test
    fun aDecisionBeforeStartOrAfterExitWritesNothing() {
        openJournal()
        val before = file.readBytes()
        val card = viewModel.queue.value.first()

        viewModel.decide(card, Decision.DONE)
        viewModel.start()
        viewModel.exit()
        viewModel.decide(card, Decision.DONE)

        assertArrayEquals(before, file.readBytes())
        assertTrue(results.isEmpty())
    }

    private companion object {
        /** Only today's and a future task: nothing earlier than today is pending. */
        val EMPTY_JOURNAL = listOf(
            "# 2026", "",
            dayHeading(LocalDate.of(2026, 12, 1)), "- [x] hecha", "",
            dayHeading(LocalDate.of(2026, 12, 4)), "- [ ] de hoy",
        )
    }
}
