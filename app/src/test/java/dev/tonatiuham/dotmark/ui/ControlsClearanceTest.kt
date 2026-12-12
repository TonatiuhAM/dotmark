package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The floating controls cover no content (spec 17 §3.6, §3.7; ADR-247), on the closed Fold's screen: on one pane no text,
 * tag, date or tappable part of a row sits under the Configuración or Filtros circle, the capsule or the "+", on either
 * hand, on Pendientes and on Terminadas, at the top, in the middle and at the bottom of the list; right-handed the row's
 * tappable body stops 76 dp before its end. The list leaves no room for the circles under the title: wherever they are, the
 * first item follows the title, even if the circles are over the first card (ADR-249 (a)). At the bottom the last item
 * ends above the "+".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class ControlsClearanceTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var viewModel: AppViewModel

    private val today = LocalDate.of(2026, 12, 11)
    private val long = "revisar con calma el presupuesto del trimestre y mandar las correcciones al equipo antes del viernes"

    /** A week of days, each with long tasks, tags, a nested pair, a note and done tasks (one nested). */
    private fun journal(): List<String> {
        val out = mutableListOf("# 2026", "")
        for (back in 6 downTo 0) {
            out += dayHeading(today.minusDays(back.toLong()))
            out += "- [ ] \$CASA: tarea $back $long"
            out += "\t- [ ] hija $back $long"
            out += "- [ ] \$TRABAJO: corta $back"
            out += "- \$IDEAS: nota $back $long"
            out += "- [x] \$CASA: hecha $back $long"
            out += "- [x] otra hecha $back"
            out += "\t- [x] subhecha $back"
        }
        return out
    }

    private fun launch(leftHanded: Boolean) {
        val file = folder.newFile("bujo.md")
        file.writeBytes(journal().joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        runBlocking { preferences.setLeftHanded(leftHanded) }
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        rule.setContent { AppRoot(viewModel) }
        waitFor { titles() > 0 && viewModel.settings.value.leftHanded == leftHanded }
    }

    private fun titles(): Int = rule.onAllNodes(hasTestTag(SHELL_TITLE_TAG)).fetchSemanticsNodes().size

    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun dp(value: Int): Float = with(rule.density) { value.dp.toPx() }

    private fun bounds(description: String): Rect = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    /** The floating controls of one pane, by name. */
    private fun controls(): Map<String, Rect> =
        listOf("Configuración", "Filtros", "Agregar").associateWith(::bounds) +
            ("la cápsula" to rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().boundsInRoot)

    private val inList = hasAnyAncestor(hasTestTag(SHELL_LIST_TAG))

    private fun visible(node: SemanticsNode): Boolean = node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

    private fun label(node: SemanticsNode): String =
        (node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
            ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
            ?: "?").take(40)

    private fun <T> androidx.compose.ui.semantics.SemanticsConfiguration.getOrNull(key: androidx.compose.ui.semantics.SemanticsPropertyKey<T>): T? =
        if (contains(key)) get(key) else null

    /** Every text (tags and dates included) and every tappable part of the list's rows clears every floating control. */
    private fun assertNothingUnderTheControls(where: String) {
        rule.waitForIdle()
        val controls = controls()
        val texts = rule.onAllNodes(inList and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().filter(::visible)
        val taps = rule.onAllNodes(inList and hasClickAction()).fetchSemanticsNodes().filter(::visible)
        assertTrue("$where: the list shows rows", texts.size > 4 && taps.size > 4)
        for ((what, nodes) in listOf("text" to texts, "tappable part" to taps)) {
            nodes.forEach { node ->
                controls.forEach { (name, control) ->
                    assertFalse(
                        "$where: the $what «${label(node)}» ${node.boundsInRoot} is under $name $control",
                        node.boundsInRoot.overlaps(control),
                    )
                }
            }
        }
    }

    private fun scrollTo(fraction: Float) {
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val count = list.fetchSemanticsNode().config[SemanticsProperties.CollectionInfo].rowCount
        list.performScrollToIndex(((count - 1) * fraction).toInt())
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
    }

    private fun everySection(hand: String) {
        for (list in listOf(ListScreen.PENDIENTES, ListScreen.TERMINADAS)) {
            rule.runOnIdle { viewModel.navigate(Screen.Entries(list)) }
            waitFor { rule.onAllNodes(hasText(list.displayName()) and hasTestTag(SHELL_TITLE_TAG)).fetchSemanticsNodes().isNotEmpty() }
            rule.mainClock.advanceTimeBy(2_000)
            assertNothingUnderTheControls("$hand, $list, top")
            scrollTo(0.5f)
            assertNothingUnderTheControls("$hand, $list, middle")
            scrollTo(1f)
            assertNothingUnderTheControls("$hand, $list, bottom")
        }
    }

    @Test
    fun rightHandedNothingOfARowIsUnderAFloatingControl() {
        launch(leftHanded = false)
        everySection("right-handed")
    }

    @Test
    fun leftHandedNothingOfARowIsUnderAFloatingControl() {
        launch(leftHanded = true)
        everySection("left-handed")
    }

    /** The tappable body of the row with text [value]: the clickable node that merges it. */
    private fun body(value: String): Rect =
        rule.onNode(hasText(value, substring = true) and hasClickAction()).fetchSemanticsNode().boundsInRoot

    private fun title(): Rect = rule.onNodeWithTag(SHELL_TITLE_TAG).fetchSemanticsNode().boundsInRoot

    @Test
    fun rightHandedTheTappableBodyOfARowReachesItsCardEndBeforeTheControlsColumn() {
        // Trial "controls column" (ADR-249, A prueba): no 76 dp band; the card itself ends 82 dp from the edge.
        launch(leftHanded = false)
        assertEquals("the body reaches the row end (the title's right)", title().right, body("tarea 0 ").right, 1f)
        assertEquals("the row ends 82 dp from the window's edge", rule.onRoot().fetchSemanticsNode().boundsInRoot.right - dp(82), title().right, 1f)
        // Where the text ends is unchanged: ListMarginTest (12 dp more, 104 dp from the window's edge).
    }

    /** The top of the first item after the title: a row's body or, on Pendientes, the header of its first block (ADR-248). */
    private fun firstBodyTop(): Float =
        rule.onAllNodes(inList and (hasClickAction() or blockHeader)).fetchSemanticsNodes().filter(::visible).minOf { it.boundsInRoot.top }

    private val blockHeader = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading) and !hasTestTag(SHELL_TITLE_TAG)

    @Test
    fun rightHandedAtRestTheFirstItemFollowsTheTitleUnderTheCircles() {
        launch(leftHanded = false)
        assertTrue("the circles are at the top", bounds("Filtros").bottom > firstBodyTop())
        assertEquals("no room is left for the circles under the title", title().bottom + dp(12), firstBodyTop(), 1f)
    }

    @Test
    fun leftHandedAtRestTheFirstItemFollowsTheTitleUnderTheCircles() {
        launch(leftHanded = true)
        assertTrue("the circles are at the top", bounds("Filtros").bottom > firstBodyTop())
        assertEquals("no room is left for the circles under the title", title().bottom + dp(12), firstBodyTop(), 1f)
    }

    @Test
    @Config(qualifiers = "w411dp-h440dp")
    fun withTheCirclesOverTheCapsuleTheFirstItemFollowsTheTitle() {
        launch(leftHanded = false)
        val filtros = bounds("Filtros")
        val capsule = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("this window puts the circles over the capsule", filtros.bottom < capsule.top)
        assertEquals("no room is left for them under the title", title().bottom + dp(12), firstBodyTop(), 1f)
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun onTwoPanesTheFirstItemFollowsTheTitle() {
        launch(leftHanded = false)
        assertEquals(title().bottom + dp(12), firstBodyTop(), 1f)
    }

    @Test
    fun rightHandedTheLastItemOfTerminadasEndsAboveThePlus() {
        launch(leftHanded = false)
        rule.runOnIdle { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        rule.mainClock.advanceTimeBy(2_000)
        scrollTo(1f)
        val last = rule.onAllNodes(inList and hasClickAction()).fetchSemanticsNodes().filter(::visible).maxOf { it.boundsInRoot.bottom }
        assertTrue("the last item $last ends above the + ${bounds("Agregar").top}", last <= bounds("Agregar").top)
    }
}
