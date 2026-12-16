package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.domain.tags.applyFilter
import dev.tonatiuham.dotmark.domain.tags.availableTags
import dev.tonatiuham.dotmark.domain.tags.groupByTag
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TagFilterTest {
    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    /** A journal under `# 2026` made of [lines]. */
    private fun journal(vararg lines: String): JournalModel =
        modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    /** Today is the day of the fixtures, which have no migrated original and no loose note of another day. */
    private fun pend(model: JournalModel): ProjectedList =
        Projections.pendientes(model, ListOptions(today = LocalDate.of(2026, 12, 1)))

    private fun texts(list: ProjectedList) = list.rows.map { it.text }

    /** Rows tagged {PSICO}, {CASA, URGENTE}, {CASA} and {}, in that file order. */
    private fun flat(): ProjectedList = pend(
        journal(d(1), "- [ ] \$PSICO: uno", "- [ ] \$CASA: \$URGENTE: dos", "- [ ] \$CASA: tres", "- [ ] cuatro"),
    )

    // ---- TAG-02: the boolean condition -------------------------------------------------------------------

    @Test
    fun includedTagsCombineWithAndOrAndExcludedTagsRemoveRows() {
        val list = flat()

        assertEquals(listOf("dos", "tres"), texts(applyFilter(list, TagFilter(included = setOf("CASA")))))
        assertEquals(listOf("dos"), texts(applyFilter(list, TagFilter(included = setOf("CASA", "URGENTE")))))
        assertEquals(
            listOf("uno", "dos", "tres"),
            texts(applyFilter(list, TagFilter(setOf("CASA", "PSICO"), Combiner.OR))),
        )
        assertEquals(
            listOf("uno", "tres", "cuatro"),
            texts(applyFilter(list, TagFilter(excluded = setOf("URGENTE")))),
        )
    }

    @Test
    fun includedAndExcludedTagsApplyTogether() {
        val list = flat()

        val kept = applyFilter(list, TagFilter(included = setOf("CASA"), excluded = setOf("URGENTE")))

        assertEquals(listOf("tres"), texts(kept))
    }

    @Test
    fun filterTagsMatchTheUppercaseNamesCoreStoresWhateverTheirCase() {
        val list = flat()

        assertEquals(listOf("dos", "tres"), texts(applyFilter(list, TagFilter(included = setOf("casa")))))
        assertEquals(listOf("uno", "tres", "cuatro"), texts(applyFilter(list, TagFilter(excluded = setOf("urgente")))))
    }

    @Test
    fun aFilterWithNothingIncludedOrExcludedIsInactiveAndKeepsEveryRow() {
        val list = flat()
        val none = TagFilter()

        assertFalse(none.isActive)
        assertSame(list, applyFilter(list, none))
        assertTrue(TagFilter(excluded = setOf("X")).isActive)
        assertTrue(TagFilter(included = setOf("X")).isActive)
    }

    @Test
    fun aFilterWithOnlyExcludedTagsKeepsEveryRowWithoutThem() {
        val kept = applyFilter(flat(), TagFilter(excluded = setOf("CASA")))

        assertEquals(listOf("uno", "cuatro"), texts(kept))
    }

    @Test
    fun filteringKeepsTheProjectionOrderOfTheRowsItKeeps() {
        val model = journal(d(1), "- [ ] \$CASA: a1", "- [ ] z", "- [ ] \$CASA: a2", d(3), "- [ ] \$CASA: b", d(5), "- [ ] \$CASA: c")
        val list = pend(model)

        val kept = applyFilter(list, TagFilter(included = setOf("CASA")))

        assertEquals(listOf("c", "b", "a1", "a2"), texts(kept))
        assertEquals(list.rows.filter { it.text != "z" }, kept.rows)
    }

    @Test
    fun dollarPsicoAndUppercaseDollarPsicoAreOneTagAndOneColor() {
        val model = journal(d(1), "- [ ] \$psico: minuscula", "- [ ] \$PSICO: mayuscula")

        assertEquals(listOf("PSICO"), availableTags(model))
        assertEquals(listOf("minuscula", "mayuscula"), texts(applyFilter(pend(model), TagFilter(included = setOf("PSICO")))))
    }

    // ---- ADR-146: effective tags and context rows --------------------------------------------------------

    @Test
    fun aChildWithoutOwnTagsMatchesThroughItsParentTags() {
        val model = journal(d(1), "- [ ] \$CASA: padre", "\t- [ ] hijo", "- [ ] otro")

        val kept = applyFilter(pend(model), TagFilter(included = setOf("CASA")))

        assertEquals(listOf("padre", "hijo"), texts(kept))
        assertTrue(kept.rows.none { it.isContext })
        assertEquals(listOf("CASA"), kept.rows[1].tags)
    }

    @Test
    fun aChildWhoseOwnTagIsExcludedIsHiddenWhileItsMatchingParentStays() {
        val model = journal(d(1), "- [ ] \$CASA: padre", "\t- [ ] \$X: hijo", "\t- [ ] hermano")

        val kept = applyFilter(pend(model), TagFilter(included = setOf("CASA"), excluded = setOf("X")))

        assertEquals(listOf("padre", "hermano"), texts(kept))
    }

    @Test
    fun aMatchingChildUnderANonMatchingParentBringsTheParentAsAContextRow() {
        val model = journal(d(1), "- [ ] padre", "\t- [ ] \$CASA: hijo", "\t- [ ] hermano", "- [ ] \$CASA: suelta")

        val kept = applyFilter(pend(model), TagFilter(included = setOf("CASA")))

        assertEquals(listOf("padre", "hijo", "suelta"), texts(kept))
        assertEquals(listOf(true, false, false), kept.rows.map { it.isContext })
        assertEquals(listOf(0, 1, 0), kept.rows.map { it.depth })
    }

    @Test
    fun aContextRowOfTheProjectionWithNoMatchingDescendantIsDropped() {
        // The done parent is only a context row of Pendientes; the filter keeps it solely for a matching child.
        val model = journal(d(1), "- [x] hecho", "\t- [ ] \$CASA: con tag", "- [x] otro hecho", "\t- [ ] sin tag")

        val kept = applyFilter(pend(model), TagFilter(included = setOf("CASA")))

        assertEquals(listOf("hecho", "con tag"), texts(kept))
        assertEquals(listOf(true, false), kept.rows.map { it.isContext })
    }

    @Test
    fun filteringNotasBringsAMatchingChildNoteItsParentNoteAsContext() {
        val model = journal(d(1), "- nota madre", "\t- \$CASA: nota hija", "- \$CASA: otra")

        val kept = applyFilter(Projections.notas(model), TagFilter(included = setOf("CASA")))

        assertEquals(listOf("nota madre", "nota hija", "otra"), texts(kept))
        assertTrue(kept.rows.first { it.text == "nota madre" }.isContext)
        assertFalse(kept.rows.first { it.text == "nota hija" }.isContext)
    }

    // ---- TAG-01: the tags of the file --------------------------------------------------------------------

    @Test
    fun availableTagsAreAlphabeticalDistinctAndStableAcrossProjections() {
        val model = journal(d(1), "- [ ] \$PSICO: a", "- [ ] \$CASA: \$URGENTE: b", "- \$PSICO: nota", "\t- [ ] \$CASA: hija")

        assertEquals(listOf("CASA", "PSICO", "URGENTE"), availableTags(model))
        assertEquals(availableTags(model), availableTags(model))
    }

    @Test
    fun aTagOnlyOnUndatedEntriesIsNotListedButOneAlsoOnADatedEntryIs() {
        // ADR-158 (a), spec 09 section 3.2: entries before the first day heading have no date and are never shown, so
        // a tag carried only by them is not an available tag. A tag shared with a dated entry stays listed.
        val model = modelOf(
            listOf(
                "# 2026",
                "",
                "- [ ] \$SINFECHA: tarea suelta",
                "- \$SOLONOTA: nota suelta",
                "- [ ] \$COMPARTIDO: tarea suelta con tag compartido",
                "",
                d(1),
                "- [ ] \$COMPARTIDO: tarea con fecha",
                "- [ ] \$CASA: otra con fecha",
            ).joinToString("\n") + "\n",
        )

        assertEquals(listOf("CASA", "COMPARTIDO"), availableTags(model))
    }

    @Test
    fun aTagOnlyOnAMalformedEntryIsNotListed() {
        // ADR-158 (a): an entry with a format problem is not a Task or Note, so its tags do not count.
        val model = journal(d(1), "- [ ] \$CASA: buena", "  - [ ] \$MALA: mal sangrada")

        assertEquals(listOf("CASA"), availableTags(model))
    }

    @Test
    fun aFileWithNoTagsHasAnEmptyTagListAndEntriesWithoutTagsHaveNoTags() {
        val model = journal(d(1), "- [ ] sin nada", "- nota")

        assertEquals(emptyList<String>(), availableTags(model))
        assertTrue(pend(model).rows.all { it.tags.isEmpty() })
        assertEquals(emptyList<String>(), availableTags(modelOf("")))
    }

    @Test
    fun aTagLeavesTheListAndTheFilterWhenTheLastEntryCarryingItDisappears() {
        val before = journal(d(1), "- [ ] \$PSICO: a", "- [ ] \$CASA: b")
        val after = journal(d(1), "- [ ] \$CASA: b")
        val filter = TagFilter(included = setOf("CASA", "PSICO"), excluded = setOf("URGENTE"))

        assertEquals(listOf("CASA", "PSICO"), availableTags(before))
        assertEquals(listOf("CASA"), availableTags(after))
        val pruned = filter.prunedTo(availableTags(after).toSet())
        assertEquals(setOf("CASA"), pruned.included)
        assertEquals(emptySet<String>(), pruned.excluded)
        assertEquals(Combiner.AND, pruned.combiner)
    }

    @Test
    fun pruningEveryIncludedAndExcludedTagMakesTheFilterInactive() {
        val filter = TagFilter(included = setOf("PSICO"), excluded = setOf("URGENTE"))

        val pruned = filter.prunedTo(setOf("CASA"))

        assertFalse(pruned.isActive)
        assertEquals(TagFilter(), pruned)
    }

    @Test
    fun pruningComparesUppercaseNames() {
        val pruned = TagFilter(included = setOf("casa", "psico")).prunedTo(setOf("CASA"))

        assertEquals(setOf("casa"), pruned.included)
    }

    // ---- TAG-03: group by tag ----------------------------------------------------------------------------

    @Test
    fun groupByTagGivesOneSectionPerTagThenSinTagWithMultiTagRowsInEach() {
        val model = journal(d(1), "- [ ] \$PSICO: uno", "- [ ] \$CASA: \$URGENTE: dos", "- [ ] \$CASA: tres", "- [ ] cuatro")
        val list = pend(model)

        val sections = groupByTag(list, availableTags(model))

        assertEquals(listOf("CASA", "PSICO", "URGENTE", null), sections.map { it.tag })
        assertEquals(listOf("dos", "tres"), sections[0].rows.map { it.text })
        assertEquals(listOf("uno"), sections[1].rows.map { it.text })
        assertEquals(listOf("dos"), sections[2].rows.map { it.text })
        assertEquals(listOf("cuatro"), sections[3].rows.map { it.text })
        assertTrue(sections[0].rows.all { it.key.startsWith("CASA/") })
        assertTrue(sections[2].rows.all { it.key.startsWith("URGENTE/") })
        assertTrue(sections[3].rows.all { it.key.startsWith("sin tag/") })
        val keys = sections.flatMap { s -> s.rows.map { it.key } }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun groupingAListWithoutTaggedEntriesGivesOnlySinTagAndAnEmptyListGivesNoSection() {
        val model = journal(d(1), "- [ ] uno", "- [ ] dos")

        val sections = groupByTag(pend(model), availableTags(model))

        assertEquals(listOf<String?>(null), sections.map { it.tag })
        assertEquals(listOf("uno", "dos"), sections[0].rows.map { it.text })
        assertEquals(emptyList<Any>(), groupByTag(ProjectedList(model, emptyList()), emptyList()))
    }

    @Test
    fun insideASectionRowsKeepTheProjectionOrderAndTheSectionOrderIsTheGivenOrder() {
        val model = journal(d(1), "- [ ] \$CASA: a1", "- [ ] \$PSICO: p", "- [ ] \$CASA: a2", d(3), "- [ ] \$CASA: b")

        val sections = groupByTag(pend(model), listOf("PSICO", "CASA"))

        assertEquals(listOf("PSICO", "CASA"), sections.map { it.tag })
        assertEquals(listOf("b", "a1", "a2"), sections[1].rows.map { it.text })
    }

    @Test
    fun aTagMissingFromTheGivenOrderIsStillGroupedAfterTheOrderedOnes() {
        val model = journal(d(1), "- [ ] \$ZETA: z", "- [ ] \$CASA: c", "- [ ] \$BETA: b")

        val sections = groupByTag(pend(model), listOf("CASA"))

        assertEquals(listOf("CASA", "BETA", "ZETA"), sections.map { it.tag })
    }

    @Test
    fun aChildOfAParentOutsideTheSectionBringsItsParentAsContext() {
        val model = journal(d(1), "- [ ] padre", "\t- [ ] \$CASA: hijo", "- [ ] \$CASA: suelta", "- [ ] ajena")

        val sections = groupByTag(pend(model), availableTags(model))

        assertEquals(listOf("CASA", null), sections.map { it.tag })
        assertEquals(listOf("padre", "hijo", "suelta"), sections[0].rows.map { it.text })
        assertEquals(listOf(true, false, false), sections[0].rows.map { it.isContext })
        assertEquals(listOf("padre", "ajena"), sections[1].rows.map { it.text })
        assertEquals(listOf(false, false), sections[1].rows.map { it.isContext })
    }

    @Test
    fun groupingNotasKeepsTheNewestFirstOrderInsideEachSection() {
        val model = journal(d(1), "- \$CASA: vieja", d(4), "- \$CASA: nueva", "- sin tag")

        val sections = groupByTag(Projections.notas(model), availableTags(model))

        assertEquals(listOf("CASA", null), sections.map { it.tag })
        assertEquals(listOf("nueva", "vieja"), sections[0].rows.map { it.text })
        assertEquals(listOf("sin tag"), sections[1].rows.map { it.text })
    }

    // ---- TAG-03: colors ----------------------------------------------------------------------------------

    @Test
    fun aTagColorIsDerivedFromTheUppercaseNameSoCaseVariantsShareIt() {
        assertEquals(tagAccent("PSICO"), tagAccent("psico"))
        assertEquals(tagAccent("PSICO"), tagAccent("Psico"))
        assertEquals(Accent.entries[Math.floorMod("PSICO".hashCode(), 14)], tagAccent("psico"))
        assertEquals(14, Accent.entries.size)
    }

    @Test
    fun everyTagGetsSomeAccentEvenWhenItsHashIsNegative() {
        val names = listOf("A", "CASA", "URGENTE", "NAVIDAD", "ZZZZZZZZZZZZZZZZZZZZ", "ÑANDÚ")

        assertTrue(names.any { it.hashCode() < 0 })
        names.forEach { assertEquals(Accent.entries[Math.floorMod(it.hashCode(), 14)], tagAccent(it)) }
    }

    // ---- sanity: rows are untouched copies ---------------------------------------------------------------

    @Test
    fun keptRowsAreEqualToTheirProjectionRowsExceptForTheContextFlag() {
        val model = journal(d(1), "- [ ] padre", "\t- [ ] \$CASA: hijo")
        val list = pend(model)

        val kept = applyFilter(list, TagFilter(included = setOf("CASA")))

        val padre: EntryRow = kept.rows[0]
        assertEquals(list.rows[0].copy(isContext = true), padre)
        assertEquals(list.rows[1], kept.rows[1])
        assertNull(kept.rows.firstOrNull { it.text == "otro" })
    }
}
