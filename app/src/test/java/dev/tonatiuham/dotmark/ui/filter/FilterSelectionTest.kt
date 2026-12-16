package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.runtime.saveable.SaverScope
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random

/**
 * NAV-15 (spec 17 section 3.3, ADR-224): the include / exclude / combiner / group selection of the filter, the one set of
 * rules behind the filter sheet and the inline filter of the sidebar (spec 09 section 3.3). Pure JVM: the property case
 * replays random sequences through [FilterSelection] and through a copy of the sheet's own rules and compares the filters.
 */
class FilterSelectionTest {
    private val available = listOf("AMIGOS", "CASA", "PSICO", "TRABAJO")

    @Test
    fun includingATagAddsItAndTakesItOutOfExcluded() {
        val start = FilterSelection(excluded = listOf("CASA"))

        val next = start.toggleInclude("CASA")

        assertEquals(listOf("CASA"), next.included)
        assertEquals(emptyList<String>(), next.excluded)
    }

    @Test
    fun includingAnIncludedTagAgainRemovesIt() {
        val next = FilterSelection().toggleInclude("CASA").toggleInclude("CASA")

        assertEquals(emptyList<String>(), next.included)
        assertEquals(emptyList<String>(), next.excluded)
    }

    @Test
    fun excludingMirrorsIncluding() {
        val moved = FilterSelection(included = listOf("CASA", "PSICO")).toggleExclude("CASA")
        assertEquals(listOf("PSICO"), moved.included)
        assertEquals(listOf("CASA"), moved.excluded)

        val removed = moved.toggleExclude("CASA")
        assertEquals(listOf("PSICO"), removed.included)
        assertEquals(emptyList<String>(), removed.excluded)
    }

    @Test
    fun theCombinerAndTheGroupModeAreKeptAsChosen() {
        val next = FilterSelection().withCombiner(Combiner.OR).withGrouped(true)

        assertEquals(Combiner.OR, next.combiner)
        assertTrue(next.grouped)
        assertFalse(next.withGrouped(false).grouped)
        assertEquals(Combiner.AND, next.withCombiner(Combiner.AND).combiner)
    }

    @Test
    fun choosingADaySetsItChoosingTheSameOneRemovesItAndAnotherOneReplacesIt() {
        val chosen = FilterSelection().chooseDay(DayFilter.Yesterday)
        assertEquals(DayFilter.Yesterday, chosen.days)

        assertEquals(null, chosen.chooseDay(DayFilter.Yesterday).days)
        assertEquals(DayFilter.LastSevenDays, chosen.chooseDay(DayFilter.LastSevenDays).days)
    }

    @Test
    fun theDayAndTheTagsDoNotTouchEachOther() {
        val start = FilterSelection(included = listOf("CASA"), excluded = listOf("PSICO"), combiner = Combiner.OR, grouped = true)

        val withDay = start.chooseDay(DayFilter.Today)

        assertEquals(start, withDay.copy(days = null))
        assertEquals(DayFilter.Today, withDay.toggleInclude("AMIGOS").toggleExclude("CASA").withCombiner(Combiner.AND).withGrouped(false).days)
        assertEquals(null, withDay.chooseDay(DayFilter.Today).copy(days = null).days)
        assertEquals(start, withDay.chooseDay(DayFilter.Today))
    }

    @Test
    fun fromTakesTheDayAndToFilterLeavesItOut() {
        val selection = FilterSelection.from(TagFilter(setOf("CASA")), grouped = false, days = DayFilter.LastSevenDays)

        assertEquals(DayFilter.LastSevenDays, selection.days)
        assertEquals(TagFilter(setOf("CASA")), selection.toFilter(available))
        assertEquals(null, FilterSelection.from(TagFilter(), grouped = false).days)
    }

    private val canSave = SaverScope { true }

    private fun saved(selection: FilterSelection): Any = with(SelectionSaver) { canSave.save(selection) }!!

    @Test
    fun aSelectionWithADayIsTheSameAfterItIsSavedAndRestored() {
        val days = listOf(DayFilter.Today, DayFilter.Yesterday, DayFilter.LastSevenDays, DayFilter.Range(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 12)))

        days.forEach { day ->
            val selection = FilterSelection(listOf("CASA"), listOf("PSICO"), Combiner.OR, grouped = true, days = day)

            assertEquals(selection, SelectionSaver.restore(saved(selection)))
        }
        val none = FilterSelection(listOf("CASA"))
        assertEquals(none, SelectionSaver.restore(saved(none)))
    }

    @Test
    fun aSavedSelectionWithNoDayStillRestores() {
        // The shape the draft was saved in before the day existed: tags, combiner and group mode only.
        val before = listOf(arrayListOf("CASA"), arrayListOf("PSICO"), "OR", true)

        val restored = runCatching { SelectionSaver.restore(before) }.getOrNull()

        assertEquals(FilterSelection(listOf("CASA"), listOf("PSICO"), Combiner.OR, grouped = true), restored)
    }

    @Test
    fun aSavedDayThatIsNotADayRestoresAsNoDay() {
        val broken = listOf(arrayListOf("CASA"), arrayListOf<String>(), "AND", false, "range:ayer:hoy")

        assertEquals(FilterSelection(listOf("CASA")), runCatching { SelectionSaver.restore(broken) }.getOrNull())
    }

    @Test
    fun toFilterKeepsTheAvailableTagsInTheirOrderWithTheCombiner() {
        val selection = FilterSelection(
            included = listOf("TRABAJO", "AMIGOS"),
            excluded = listOf("PSICO"),
            combiner = Combiner.OR,
            grouped = true,
        )

        val filter = selection.toFilter(available)

        assertEquals(listOf("AMIGOS", "TRABAJO"), filter.included.toList())
        assertEquals(setOf("PSICO"), filter.excluded)
        assertEquals(Combiner.OR, filter.combiner)
        assertTrue("the group mode goes with the filter", selection.grouped)
    }

    @Test
    fun fromNormalizesTheTagsOfTheCurrentFilterAsTheSheetDoes() {
        val selection = FilterSelection.from(TagFilter(setOf("casa"), Combiner.OR, setOf("Psico")), grouped = true)

        assertEquals(FilterSelection(listOf("CASA"), listOf("PSICO"), Combiner.OR, grouped = true), selection)
        assertEquals(TagFilter(setOf("CASA"), Combiner.OR, setOf("PSICO")), selection.toFilter(available))
    }

    @Test
    fun aTagOfTheCurrentFilterThatLeftTheFileIsNotApplied() {
        val selection = FilterSelection.from(TagFilter(setOf("CASA", "VIEJO"), Combiner.AND, setOf("URGENTE")), grouped = false)

        assertEquals(TagFilter(setOf("CASA"), Combiner.AND, emptySet()), selection.toFilter(available))
    }

    @Test
    fun availableTagsAreComparedUppercased() {
        val filter = FilterSelection(included = listOf("CASA")).toFilter(listOf("casa", "psico"))

        assertEquals(setOf("CASA"), filter.included)
    }

    /**
     * The sheet's rules as they were written inside `TagFilterSheet` before the extraction: four mutable values, the two
     * toggles and "Aplicar filtro". The reference the property case compares [FilterSelection] with.
     */
    private class SheetReference(current: TagFilter, grouped: Boolean) {
        var included = current.included.map { it.uppercase(Locale.ROOT) }
        var excluded = current.excluded.map { it.uppercase(Locale.ROOT) }
        var combiner = current.combiner
        var group = grouped

        fun toggleInclude(tag: String) {
            if (tag in included) {
                included = included - tag
            } else {
                included = included + tag
                excluded = excluded - tag
            }
        }

        fun toggleExclude(tag: String) {
            if (tag in excluded) {
                excluded = excluded - tag
            } else {
                excluded = excluded + tag
                included = included - tag
            }
        }

        fun apply(available: List<String>): Pair<TagFilter, Boolean> {
            val tags = available.map { it.uppercase(Locale.ROOT) }
            return TagFilter(
                included = tags.filter { it in included }.toSet(),
                combiner = combiner,
                excluded = tags.filter { it in excluded }.toSet(),
            ) to group
        }
    }

    @Test
    fun twoHundredRandomSequencesGiveTheSameFilterAndGroupModeAsTheSheet() {
        val random = Random(0x5EED)
        val pool = available + "VIEJO"
        repeat(200) { sequence ->
            val start = TagFilter(
                included = pool.filter { random.nextInt(4) == 0 }.toSet(),
                combiner = if (random.nextBoolean()) Combiner.AND else Combiner.OR,
                excluded = pool.filter { random.nextInt(4) == 0 }.toSet(),
            )
            val startGrouped = random.nextBoolean()
            val reference = SheetReference(start, startGrouped)
            var selection = FilterSelection.from(start, startGrouped)
            repeat(1 + random.nextInt(30)) {
                // The sheet offers only the tags of the file, already uppercased, as chips.
                val tag = available[random.nextInt(available.size)]
                when (random.nextInt(4)) {
                    0 -> {
                        reference.toggleInclude(tag)
                        selection = selection.toggleInclude(tag)
                    }
                    1 -> {
                        reference.toggleExclude(tag)
                        selection = selection.toggleExclude(tag)
                    }
                    2 -> {
                        val combiner = if (random.nextBoolean()) Combiner.AND else Combiner.OR
                        reference.combiner = combiner
                        selection = selection.withCombiner(combiner)
                    }
                    else -> {
                        val group = random.nextBoolean()
                        reference.group = group
                        selection = selection.withGrouped(group)
                    }
                }
            }
            assertEquals("sequence $sequence", reference.apply(available), selection.toFilter(available) to selection.grouped)
        }
    }
}
