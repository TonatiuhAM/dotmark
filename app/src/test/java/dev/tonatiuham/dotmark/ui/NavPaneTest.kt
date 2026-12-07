package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SECTION_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
 * LAY-04, the Tags section of the left panel (D-05..D-07) on the inner screen: the tags of the file as chips in alphabetical
 * order between Pantallas and Fechas, a tap that filters the screen shown (and a second tap that clears it), the selected
 * state exposed on the chip, a tap from the settings that opens Pendientes, and the empty sections that show their header
 * and nothing else. Real temp files; synthetic text only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = INNER_SCREEN)
class NavPaneTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val d1 = LocalDate.of(2026, 12, 1)

    private lateinit var file: File
    private lateinit var viewModel: AppViewModel

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Three tags written out of alphabetical order, one entry each, and an untagged one. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] \$TRABAJO: informe", "- [ ] \$CASA: limpiar", "- [ ] \$AMIGOS: cena", "- [ ] suelta",
    )

    private fun launch(lines: List<String> = journal) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(lines))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 && countTag(NAV_SECTION_TAG_PREFIX + "Fechas") > 0 }
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Polls [condition] in real time: file reads and writes run on another thread and the test clock does not wait. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun chip(tag: String) = rule.onNodeWithTag(NAV_TAG_TAG_PREFIX + tag)

    /** The chips of the Tags section: the nodes whose test tag starts with the chip prefix. */
    private fun chipCount(): Int = rule.onAllNodes(hasTestTagPrefix(NAV_TAG_TAG_PREFIX)).fetchSemanticsNodes().size

    private fun hasTestTagPrefix(prefix: String) =
        SemanticsMatcher("test tag starts with $prefix") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true }

    private fun top(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    private fun pendientesView() = viewModel.views.value.getValue(ViewKey.OfList(ListScreen.PENDIENTES))

    @Test
    fun theTagsOfTheFileAreChipsInAlphabeticalOrderBetweenPantallasAndFechas() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }

        val bounds = listOf("AMIGOS", "CASA", "TRABAJO").map { it to rule.onNodeWithTag(NAV_TAG_TAG_PREFIX + it).fetchSemanticsNode().boundsInRoot }
        assertEquals("alphabetical, wrapping like text", bounds.sortedWith(compareBy({ it.second.top }, { it.second.left })), bounds)
        assertEquals("only the tags of the file", 3, chipCount())
        assertEquals("the Tags header is there once", 1, countTag(NAV_SECTION_TAG_PREFIX + "Tags"))
        val ritual = top(NAV_SCREEN_TAG_PREFIX + "RITUAL")
        val header = top(NAV_SECTION_TAG_PREFIX + "Tags")
        val fechas = top(NAV_SECTION_TAG_PREFIX + "Fechas")
        assertTrue("Tags follows Pantallas and precedes Fechas", ritual < header && header < fechas)
        assertTrue("the chips are under the Tags header and above Fechas", bounds.all { header < it.second.top && it.second.bottom < fechas })
    }

    @Test
    fun tappingATagFiltersTheShownListAndTappingItAgainClearsTheFilterWritingNothing() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "TRABAJO") > 0 }
        val before = file.readBytes()
        chip("TRABAJO").assertIsNotSelected()
        assertEquals("every entry is listed before the tap", listOf(1, 1, 1, 1), listOf("informe", "limpiar", "cena", "suelta").map { count(it) })

        chip("TRABAJO").performClick()

        waitFor { count("limpiar") == 0 }
        assertEquals("only the tagged entries", 1, count("informe"))
        assertEquals(0, count("cena") + count("suelta"))
        chip("TRABAJO").assertIsSelected()
        chip("CASA").assertIsNotSelected()
        assertEquals(setOf("TRABAJO"), pendientesView().filter.included)

        chip("TRABAJO").performClick()

        waitFor { count("limpiar") == 1 }
        assertEquals("every entry is listed again", listOf(1, 1, 1, 1), listOf("informe", "limpiar", "cena", "suelta").map { count(it) })
        chip("TRABAJO").assertIsNotSelected()
        assertArrayEquals("a tag tap never writes", before, file.readBytes())
    }

    @Test
    fun aTagTapFromTheSettingsShowsPendientesFilteredByIt() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }
        rule.runOnUiThread { viewModel.navigate(Screen.Settings) }
        waitFor { viewModel.screen.value == Screen.Settings }

        chip("CASA").performClick()

        waitFor { viewModel.screen.value == Screen.Home && count("limpiar") > 0 }
        assertEquals(TagFilter(included = setOf("CASA")), pendientesView().filter)
        assertEquals(0, count("informe") + count("cena") + count("suelta"))
        chip("CASA").assertIsSelected()
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Pendientes")
    }

    @Test
    fun aFileWithAHeadingAndNoTagsShowsTheTagsHeaderAndNoChip() {
        launch(listOf("# 2026", "", dayHeading(d1), "- [ ] sin tags"))

        assertEquals(1, countTag(NAV_SECTION_TAG_PREFIX + "Tags"))
        assertEquals("no chip and no placeholder", 0, chipCount())
        assertEquals(1, countTag(NAV_DAY_TAG_PREFIX + d1))
    }

    @Test
    fun aFileWithNoDayShowsTheFechasHeaderAndNoRow() {
        launch(listOf("# 2026"))

        assertEquals(1, countTag(NAV_SECTION_TAG_PREFIX + "Tags"))
        assertEquals(1, countTag(NAV_SECTION_TAG_PREFIX + "Fechas"))
        assertEquals(0, countTag(NAV_DAY_TAG_PREFIX + d1))
    }

    @Test
    fun everyChipBoxIsAtLeast48DpSquare() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }

        for (tag in listOf("AMIGOS", "CASA", "TRABAJO")) {
            chip(tag).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
    }
}
