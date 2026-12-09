package dev.tonatiuham.dotmark.ui.nav

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The section capsule alone (spec 17 §3.2, §4.4, §4.5; D9, D14; NAV-01, NAV-04, NAV-09, NAV-10, NAV-19): one 52 x 208 dp
 * glass capsule whose four 52 x 52 dp segments are the tabs Pendientes, Notas, Terminadas and "Más" from top to bottom in
 * one selectable group. The shown section is the only selected segment; Migradas, Canceladas and the ritual select "Más"
 * with the section's name as its state; a day view selects none. A tap only calls its callback, once. The capsule reports
 * the pill's target slot and visibility as the test semantics of plan 05.1-06.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavCapsuleTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val pendientes = Screen.Entries(ListScreen.PENDIENTES)
    private val notas = Screen.Entries(ListScreen.NOTAS)
    private val migradas = Screen.Entries(ListScreen.MIGRADAS)
    private val canceladas = Screen.Entries(ListScreen.CANCELADAS)
    private val day = Screen.Day(LocalDate.of(2026, 12, 1))

    private var screen: Screen by mutableStateOf(pendientes)
    private val sections = mutableListOf<ListScreen>()
    private var mores = 0

    private fun launch(start: Screen) {
        screen = start
        rule.setContent {
            DotmarkTheme(themeMode = ThemeMode.DARK) {
                val indicator = rememberSectionIndicatorState(screen, NavForm.ONE_PANE)
                Box(Modifier.fillMaxSize()) {
                    SectionCapsule(
                        shown = screen,
                        indicator = indicator,
                        onSection = { sections += it },
                        onMore = { mores++ },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    /** Shows [to]; a state written outside composition reaches it once the global snapshot is applied. */
    private fun show(to: Screen) {
        rule.runOnUiThread {
            screen = to
            Snapshot.sendApplyNotifications()
        }
        rule.waitForIdle()
    }

    private fun dp(value: Float): Float = with(rule.density) { value.dp.toPx() }

    private fun capsule(): SemanticsNode = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode()

    private val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    /** The capsule's tab segments, top to bottom. */
    private fun segments(): List<SemanticsNode> =
        rule.onAllNodes(isTab and inCapsule).fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }

    private fun name(node: SemanticsNode): String? = node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()

    private fun segment(name: String): SemanticsNode = rule.onNode(hasContentDescription(name) and inCapsule).fetchSemanticsNode()

    private fun selected(name: String): Boolean = segment(name).config.getOrNull(SemanticsProperties.Selected) == true

    private fun state(name: String): String? = segment(name).config.getOrNull(SemanticsProperties.StateDescription)

    private val names = listOf("Pendientes", "Notas", "Terminadas", "Más")

    private fun selectedNames(): List<String> = names.filter(::selected)

    @Test
    fun theCapsuleIs52By208dpWithFourTabSegmentsOf52dpInOrder() {
        launch(pendientes)
        val bounds = capsule().boundsInRoot
        assertEquals("the capsule is 52 dp wide", dp(52f), bounds.width, 0.5f)
        assertEquals("the capsule is 208 dp tall", dp(208f), bounds.height, 0.5f)
        val segments = segments()
        assertEquals("Pendientes, Notas, Terminadas, Más from top to bottom", names, segments.map(::name))
        segments.forEachIndexed { index, node ->
            val segment = node.boundsInRoot
            assertEquals("${name(node)} is 52 dp wide", dp(52f), segment.width, 0.5f)
            assertEquals("${name(node)} is 52 dp tall", dp(52f), segment.height, 0.5f)
            assertEquals("${name(node)} is the segment $index of the capsule", bounds.top + dp(52f) * index, segment.top, 0.5f)
        }
    }

    @Test
    fun onNotasOnlyNotasIsSelectedAndMasHasNoState() {
        launch(notas)
        assertEquals(listOf("Notas"), selectedNames())
        assertEquals(null, state("Más"))
    }

    @Test
    fun onCanceladasOnlyMasIsSelectedAndItsStateIsCanceladas() {
        launch(canceladas)
        assertEquals(listOf("Más"), selectedNames())
        assertEquals("Canceladas", state("Más"))
    }

    @Test
    fun onMigradasAndOnTheRitualMasIsSelectedWithTheSectionsName() {
        // D9, ADR-232: on one pane the ritual case is the unit test of the section-to-segment mapping.
        launch(migradas)
        assertEquals(listOf("Más"), selectedNames())
        assertEquals("Migradas", state("Más"))
        show(Screen.Ritual)
        assertEquals(listOf("Más"), selectedNames())
        assertEquals("Ritual de migración", state("Más"))
    }

    @Test
    fun onADayViewNoSegmentIsSelectedAndMasHasNoState() {
        launch(day)
        assertEquals(emptyList<String>(), selectedNames())
        assertEquals(null, state("Más"))
    }

    @Test
    fun aSelectionFollowsTheShownScreen() {
        launch(pendientes)
        assertEquals(listOf("Pendientes"), selectedNames())
        show(Screen.Entries(ListScreen.TERMINADAS))
        assertEquals(listOf("Terminadas"), selectedNames())
    }

    @Test
    fun tappingASegmentCallsItsCallbackOnceAndMasCallsOnMore() {
        launch(day)
        listOf("Pendientes", "Notas", "Terminadas").forEach { rule.onNode(hasContentDescription(it) and inCapsule).performClick() }
        rule.waitForIdle()
        assertEquals(listOf(ListScreen.PENDIENTES, ListScreen.NOTAS, ListScreen.TERMINADAS), sections)
        assertEquals("no segment but Más opens the menu", 0, mores)
        rule.onNode(hasContentDescription("Más") and inCapsule).performClick()
        rule.waitForIdle()
        assertEquals("Más calls onMore once", 1, mores)
        assertEquals("Más does not change the section", 3, sections.size)
    }

    @Test
    fun theCapsuleReportsThePillSlotAndItsVisibility() {
        launch(migradas)
        assertEquals(3, capsule().config.getOrNull(PillSlot))
        assertEquals(true, capsule().config.getOrNull(PillVisible))
        show(notas)
        assertEquals(1, capsule().config.getOrNull(PillSlot))
        show(day)
        assertEquals(null, capsule().config.getOrNull(PillSlot))
        assertEquals(false, capsule().config.getOrNull(PillVisible))
        assertTrue("the capsule stays on a day view", capsule().boundsInRoot.height > 0f)
    }
}
