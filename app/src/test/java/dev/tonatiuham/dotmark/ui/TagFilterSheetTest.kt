package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.components.SectionHeader
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.ActiveFilterRow
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.TagFilterSheet
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

/**
 * TAG-02 and TAG-03 pieces in isolation (spec 09 sections 3.3 and 3.4, ADR-092, ADR-153): the filter sheet builds exactly
 * the [TagFilter] the user selected and confirms it with "Aplicar filtro", the chip row shows and edits the active
 * filter, and the section header names a tag or "sin tag".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TagFilterSheetTest {
    @get:Rule val rule = createComposeRule()

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 12, 15)
    }

    private val applied = mutableListOf<Pair<TagFilter, Boolean>>()
    private val appliedDays = mutableListOf<DayFilter?>()
    private val changed = mutableListOf<TagFilter>()
    private var cleared = 0

    private fun showSheet(
        available: List<String> = listOf("CASA", "PSICO"),
        current: TagFilter = TagFilter(),
        grouped: Boolean = false,
        days: DayFilter? = null,
        showDays: Boolean = false,
        entryDays: List<MonthGroup> = emptyList(),
    ) {
        rule.setContent {
            DotmarkTheme {
                TagFilterSheet(
                    available = available,
                    current = current,
                    grouped = grouped,
                    tagColor = { Color.Magenta },
                    onApply = { filter, day, group ->
                        applied += filter to group
                        appliedDays += day
                    },
                    onDismiss = {},
                    days = days,
                    showDays = showDays,
                    today = TODAY,
                    entryDays = entryDays,
                )
            }
        }
    }

    private var removedDay = 0

    private fun showRow(filter: TagFilter, dayLabel: String? = null, daySpoken: String? = null) {
        rule.setContent {
            DotmarkTheme {
                ActiveFilterRow(
                    filter = filter,
                    tagColor = { Color.Magenta },
                    onChange = { changed += it },
                    onClear = { cleared++ },
                    dayLabel = dayLabel,
                    onRemoveDay = { removedDay++ },
                    daySpoken = daySpoken,
                )
            }
        }
    }

    private fun include(tag: String) = rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + tag)

    private fun exclude(tag: String) = rule.onNodeWithTag(FILTER_EXCLUDE_TAG_PREFIX + tag)

    // The popover scrolls inside when it does not fit, and the day block makes it taller: the button is scrolled to first.
    private fun apply() = rule.onNodeWithTag(FILTER_APPLY_TAG).performScrollTo().performClick()

    @Test
    fun theSheetShowsItsLabelsAndStartsOnYWithNothingSelected() {
        showSheet()

        rule.onNodeWithText("Incluir").assertIsDisplayed()
        rule.onNodeWithText("Excluir").assertIsDisplayed()
        rule.onNodeWithText("Agrupar por tag").assertIsDisplayed()
        rule.onNodeWithText("Aplicar filtro").assertIsDisplayed()
        rule.onNodeWithText("Y (todos)").assertIsSelected()
        rule.onNodeWithText("O (alguno)").assertIsNotSelected()
        // Each tag of the file is offered in both areas, so it appears twice and neither is selected.
        rule.onAllNodesWithText("CASA").assertCountEquals(2)
        rule.onAllNodesWithText("PSICO").assertCountEquals(2)
        include("CASA").assertIsOff()
        exclude("CASA").assertIsOff()
        rule.onNodeWithTag(FILTER_GROUP_TAG).assertIsOff()
    }

    @Test
    fun withShowDaysTheDiaBlockIsAboveIncluirAndWithoutItThereIsNoDiaText() {
        showSheet(showDays = true)

        val dia = rule.onNodeWithText("Día").fetchSemanticsNode().boundsInRoot.top
        val incluir = rule.onNodeWithText("Incluir").fetchSemanticsNode().boundsInRoot.top
        assertTrue("«Día» is above «Incluir»", dia < incluir)
        rule.onNodeWithText("Hoy").assertIsDisplayed()
        rule.onNodeWithText("Ayer").assertIsDisplayed()
        rule.onNodeWithText("Últimos 7 días").assertIsDisplayed()
    }

    @Test
    fun withoutShowDaysThereIsNoDiaBlock() {
        showSheet(showDays = false)

        rule.onNodeWithText("Día").assertDoesNotExist()
        rule.onNodeWithText("Ayer").assertDoesNotExist()
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").assertDoesNotExist()
    }

    @Test
    fun choosingAShortcutAppliesNothingUntilAplicarFiltroWhichReportsTheDayWithTheTagsAndTheGroupMode() {
        showSheet(showDays = true)

        rule.onNodeWithText("Ayer").performClick()
        include("CASA").performClick()
        rule.onNodeWithTag(FILTER_GROUP_TAG).performClick()
        assertTrue("nothing is applied yet", applied.isEmpty())
        apply()

        assertEquals(listOf(TagFilter(setOf("CASA")) to true), applied)
        assertEquals(listOf<DayFilter?>(DayFilter.Yesterday), appliedDays)
    }

    @Test
    fun aRangePickedInTheCalendarIsReportedWithTheTagsTheCombinerAndTheGroupModeOnlyAtAplicarFiltro() {
        showSheet(showDays = true, entryDays = listOf(MonthGroup(YearMonth.of(2026, 12), listOf(LocalDate.of(2026, 12, 8)))))

        rule.onNodeWithText("Otro día o rango").performClick()
        rule.onNodeWithTag(DAY_RANGE_DAY_TAG_PREFIX + LocalDate.of(2026, 12, 12)).performClick()
        rule.onNodeWithTag(DAY_RANGE_DAY_TAG_PREFIX + LocalDate.of(2026, 12, 8)).performClick()
        // The calendar made the popover taller than the window: each control is scrolled to before it is tapped.
        include("CASA").performScrollTo().performClick()
        rule.onNodeWithText("O (alguno)").performScrollTo().performClick()
        rule.onNodeWithTag(FILTER_GROUP_TAG).performScrollTo().performClick()
        assertTrue("nothing is applied yet", applied.isEmpty())
        apply()

        assertEquals(listOf(TagFilter(setOf("CASA"), Combiner.OR, emptySet()) to true), applied)
        assertEquals(listOf<DayFilter?>(DayFilter.Range(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 12))), appliedDays)
    }

    @Test
    fun theDayOfTheCurrentViewStartsSelectedAndATapOnItRemovesIt() {
        showSheet(days = DayFilter.Today, showDays = true)

        rule.onNodeWithText("Hoy").assertIsSelected()
        rule.onNodeWithText("Ayer").assertIsNotSelected()
        rule.onNodeWithText("Hoy").performClick()
        apply()

        assertEquals(listOf<DayFilter?>(null), appliedDays)
    }

    @Test
    fun tappingATagUnderIncluirAndApplyingCallsOnApplyWithThatTag() {
        showSheet()

        include("CASA").performClick()
        include("CASA").assertIsOn()
        apply()

        assertEquals(listOf(TagFilter(setOf("CASA"), Combiner.AND, emptySet()) to false), applied)
    }

    @Test
    fun tappingAnIncludedTagAgainUnselectsItInsteadOfAddingItTwice() {
        showSheet()

        include("CASA").performClick()
        include("CASA").performClick()
        include("CASA").assertIsOff()
        apply()

        assertEquals(listOf(TagFilter() to false), applied)
    }

    @Test
    fun aTagIsInOnlyOneOfTheTwoAreasSelectingItInTheOtherMovesIt() {
        showSheet()

        include("CASA").performClick()
        exclude("CASA").performClick()
        include("CASA").assertIsOff()
        exclude("CASA").assertIsOn()
        apply()
        assertEquals(TagFilter(emptySet(), Combiner.AND, setOf("CASA")), applied.last().first)

        // And back: choosing it under Incluir takes it out of Excluir.
        include("CASA").performClick()
        exclude("CASA").assertIsOff()
        include("CASA").assertIsOn()
        apply()
        assertEquals(TagFilter(setOf("CASA"), Combiner.AND, emptySet()), applied.last().first)
    }

    @Test
    fun choosingOAndApplyingGivesTheOrCombiner() {
        showSheet()

        rule.onNodeWithText("O (alguno)").performClick()
        rule.onNodeWithText("O (alguno)").assertIsSelected()
        rule.onNodeWithText("Y (todos)").assertIsNotSelected()
        include("CASA").performClick()
        include("PSICO").performClick()
        apply()

        assertEquals(listOf(TagFilter(setOf("CASA", "PSICO"), Combiner.OR, emptySet()) to false), applied)
    }

    @Test
    fun theSheetStartsFromTheCurrentFilterAndApplyingItUntouchedGivesTheSameFilter() {
        val current = TagFilter(setOf("PSICO"), Combiner.OR, setOf("CASA"))
        showSheet(current = current, grouped = true)

        include("PSICO").assertIsOn()
        exclude("CASA").assertIsOn()
        rule.onNodeWithText("O (alguno)").assertIsSelected()
        rule.onNodeWithTag(FILTER_GROUP_TAG).assertIsOn()
        apply()
        apply()

        assertEquals(listOf(current to true, current to true), applied)
    }

    @Test
    fun theGroupSwitchIsAppliedTogetherWithTheFilter() {
        showSheet()

        rule.onNodeWithTag(FILTER_GROUP_TAG).performClick()
        rule.onNodeWithTag(FILTER_GROUP_TAG).assertIsOn()
        apply()

        assertEquals(listOf(TagFilter() to true), applied)
    }

    @Test
    fun aTagThatLeftTheFileIsNotOfferedAndNotKeptInTheAppliedFilter() {
        showSheet(available = listOf("PSICO"), current = TagFilter(setOf("CASA", "PSICO"), Combiner.AND, setOf("URGENTE")))

        rule.onAllNodesWithText("CASA").assertCountEquals(0)
        rule.onAllNodesWithText("URGENTE").assertCountEquals(0)
        apply()

        assertEquals(listOf(TagFilter(setOf("PSICO"), Combiner.AND, emptySet()) to false), applied)
    }

    @Test
    fun theChipRowShowsTheIncludedTagsTheCombinerAndTheExcludedOnes() {
        showRow(TagFilter(setOf("CASA", "PSICO"), Combiner.OR, setOf("URGENTE")))

        rule.onNodeWithText("CASA").assertIsDisplayed()
        rule.onNodeWithText("PSICO").assertIsDisplayed()
        rule.onNodeWithText("NO URGENTE").assertIsDisplayed()
        rule.onNodeWithText("O").assertIsDisplayed()
        rule.onAllNodesWithText("Y").assertCountEquals(0)
        rule.onNodeWithText("Quitar filtro").assertIsDisplayed()
    }

    @Test
    fun theAndCombinerIsLabelledY() {
        showRow(TagFilter(setOf("CASA", "PSICO"), Combiner.AND, emptySet()))

        rule.onNodeWithText("Y").assertIsDisplayed()
        rule.onAllNodesWithText("O").assertCountEquals(0)
    }

    @Test
    fun removingAChipCallsOnChangeWithoutThatTag() {
        showRow(TagFilter(setOf("CASA", "PSICO"), Combiner.OR, setOf("URGENTE")))

        rule.onNodeWithText("CASA").performClick()
        rule.onNodeWithText("NO URGENTE").performClick()

        assertEquals(
            listOf(
                TagFilter(setOf("PSICO"), Combiner.OR, setOf("URGENTE")),
                TagFilter(setOf("CASA", "PSICO"), Combiner.OR, emptySet()),
            ),
            changed,
        )
    }

    @Test
    fun quitarFiltroCallsOnClear() {
        showRow(TagFilter(setOf("CASA"), Combiner.AND, emptySet()))

        rule.onNodeWithText("Quitar filtro").performClick()

        assertEquals(1, cleared)
        assertTrue(changed.isEmpty())
    }

    @Test
    fun anInactiveFilterShowsNoRowAtAll() {
        showRow(TagFilter())

        rule.onAllNodesWithTag(ACTIVE_FILTER_ROW_TAG).assertCountEquals(0)
        rule.onAllNodesWithText("Quitar filtro").assertCountEquals(0)
    }

    @Test
    fun theRowShowsWithOnlyADayAndItsChipIsTheOneThatRemovesIt() {
        showRow(TagFilter(), dayLabel = "Ayer")

        rule.onAllNodesWithTag(ACTIVE_FILTER_ROW_TAG).assertCountEquals(1)
        rule.onNodeWithText("Ayer").assertIsDisplayed()
        rule.onNodeWithText("Quitar filtro").assertIsDisplayed()
        rule.onNodeWithText("Ayer").performClick()

        assertEquals("only the day is removed", 1, removedDay)
        assertEquals(0, cleared)
        assertTrue(changed.isEmpty())
    }

    @Test
    fun theDayChipGoesFirstWithNoCombinerBetweenItAndTheTagsAndQuitarFiltroClearsEverything() {
        showRow(TagFilter(setOf("CASA", "PSICO"), Combiner.AND, emptySet()), dayLabel = "08.Dic.Mar\u00A0– 12.Dic.Sab")

        val day = rule.onNodeWithText("08.Dic.Mar\u00A0– 12.Dic.Sab").fetchSemanticsNode().boundsInRoot
        val casa = rule.onNodeWithText("CASA").fetchSemanticsNode().boundsInRoot
        assertTrue("the day chip is before the tags", day.top < casa.top || (day.top == casa.top && day.left < casa.left))
        rule.onAllNodesWithText("Y").assertCountEquals(1)
        rule.onNodeWithText("Quitar filtro").performClick()

        assertEquals(1, cleared)
        assertEquals(0, removedDay)
    }

    @Test
    fun theDayChipIsSpokenWithItsFilterNameAndNotInUppercase() {
        showRow(TagFilter(), dayLabel = "Hoy", daySpoken = "Filtro por día: Hoy")

        rule.onNodeWithContentDescription("Filtro por día: Hoy").assertIsDisplayed().performClick()
        rule.onNodeWithText("Hoy").assertIsDisplayed()

        assertEquals(1, removedDay)
    }

    @Test
    fun theSectionHeaderNamesTheTagOrSinTag() {
        rule.setContent {
            DotmarkTheme {
                SectionHeader(tag = "PSICO", color = Color.Magenta)
                SectionHeader(tag = null, color = Color.Gray)
            }
        }

        rule.onNodeWithText("PSICO").assertIsDisplayed()
        rule.onNodeWithText("sin tag").assertIsDisplayed()
    }
}
