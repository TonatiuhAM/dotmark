package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.findMigrationCopy
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The copy of a migrated task is deduced from the file, never stored (spec 03 section 3.9.1, ADR-086, D-17). */
class MigrationCopyTest {

    private val head = "# 2026\n"

    private fun inline(body: String): JournalModel = JournalParser.parse(doc(head + body))

    @Test
    fun migrationChainFixture() {
        val m = JournalParser.parse(fixtureDoc("migration-chain.md"))
        // Earliest later date (D-17): a file-order reading would give 4 for line 18.
        assertEquals(13, m.findMigrationCopy(18))
        assertEquals(10, m.findMigrationCopy(13)) // the indented line 9 is not first-level
        assertEquals(4, m.findMigrationCopy(10)) // tie with 5 resolved by file order
        assertNull(m.findMigrationCopy(14)) // no equal rawText
        assertNull(m.findMigrationCopy(15)) // `$a:` differs in case from every `$A:`
        assertNull(m.findMigrationCopy(1)) // undated original
        assertNull(m.findMigrationCopy(4)) // not migrated
    }

    @Test
    fun nonTaskLinesHaveNoCopy() {
        val m = JournalParser.parse(fixtureDoc("migration-chain.md"))
        for (i in intArrayOf(0, 2, 3, 6, 9, 16)) assertNull("line $i", m.findMigrationCopy(i))
        assertTrue(m.kindAt(9) is LineKind.Task)
    }

    @Test
    fun copyMayHaveAnyState() {
        val m = inline("## 30.Nov.Lun\n- [>] \$A: cadena\n## 01.Dic.Mar\n- [x] \$A: cadena\n")
        assertEquals(4, m.findMigrationCopy(2))
    }

    @Test
    fun copyIsNotOnTheSameOrAnEarlierDate() {
        val same = inline("## 30.Nov.Lun\n- [>] a\n- [ ] a\n")
        // OQ1 (user decision 2026-12-04, amends 03 section 3.9.1 and Phase 2 D-17): an identical first-level task on
        // the SAME day located after the original IS its copy. This assertion was assertNull before that decision.
        assertEquals(3, same.findMigrationCopy(2))
        val earlier = inline("## 29.Nov.Dom\n- [ ] a\n## 30.Nov.Lun\n- [>] a\n")
        assertNull(earlier.findMigrationCopy(4))
    }

    @Test
    fun sameDayAfterOriginalFound() {
        // OQ1: same day, located after the original.
        val m = inline("## 30.Nov.Lun\n- [>] a\n- [ ] otra\n- [ ] a\n")
        assertEquals(4, m.findMigrationCopy(2))
    }

    @Test
    fun sameDayBeforeOriginalNotFound() {
        // OQ1: same day but located BEFORE the original is not a copy of it.
        val m = inline("## 30.Nov.Lun\n- [ ] a\n- [>] a\n")
        assertNull(m.findMigrationCopy(3))
    }

    @Test
    fun sameDayWinsOverLaterDay() {
        // OQ1: candidates are ordered by date, then index, so the same-day one beats a later day.
        val m = inline("## 30.Nov.Lun\n- [>] a\n- [ ] a\n## 01.Dic.Mar\n- [ ] a\n")
        assertEquals(3, m.findMigrationCopy(2))
    }

    @Test
    fun sameDayChain() {
        // OQ1: copy(A) = A', copy(A') = A''; the last one has no copy.
        val m = inline("## 30.Nov.Lun\n- [>] a\n- [>] a\n- [ ] a\n")
        assertEquals(3, m.findMigrationCopy(2))
        assertEquals(4, m.findMigrationCopy(3))
        assertNull(m.findMigrationCopy(4))
    }

    @Test
    fun trailingSpaceCaseAndSpaceAfterBracketMakeItADifferentText() {
        val trailing = inline("## 30.Nov.Lun\n- [>] a\n## 01.Dic.Mar\n- [ ] a \n")
        assertNull(trailing.findMigrationCopy(2))
        val case = inline("## 30.Nov.Lun\n- [>] \$a: x\n## 01.Dic.Mar\n- [ ] \$A: x\n")
        assertNull(case.findMigrationCopy(2))
        // rawText drops the single optional space after `]`, so it is not part of the comparison...
        val optionalSpace = inline("## 30.Nov.Lun\n- [>] a\n## 01.Dic.Mar\n- [ ]a\n")
        assertEquals(4, optionalSpace.findMigrationCopy(2))
        // ...but any further space after it is part of rawText and counts.
        val twoSpaces = inline("## 30.Nov.Lun\n- [>] a\n## 01.Dic.Mar\n- [ ]  a\n")
        assertNull(twoSpaces.findMigrationCopy(2))
        val exact = inline("## 30.Nov.Lun\n- [>] a \n## 01.Dic.Mar\n- [ ] a \n")
        assertEquals(4, exact.findMigrationCopy(2))
    }

    @Test
    fun noteOrIndentedCandidateIsNotACopy() {
        val note = inline("## 30.Nov.Lun\n- [>] a\n## 01.Dic.Mar\n- a\n")
        assertNull(note.findMigrationCopy(2))
        val indented = inline("## 30.Nov.Lun\n- [>] a\n## 01.Dic.Mar\n- [ ] otra\n\t- [ ] a\n")
        assertNull(indented.findMigrationCopy(2))
    }

    @Test
    fun migratedOriginalIndentedStillFindsItsFirstLevelCopy() {
        val m = inline("## 30.Nov.Lun\n- [ ] p\n\t- [>] a\n## 01.Dic.Mar\n- [ ] a\n")
        assertEquals(5, m.findMigrationCopy(3))
    }

    @Test
    fun candidateUnderMalformedDayHeadingUsesTheLastValidDate() {
        val later = inline("## 29.Nov.Dom\n- [>] x\n## 30.Nov.Lun\n- [ ] y\n## 99.Zzz.Lun\n- [ ] x\n")
        assertTrue(later.kindAt(5) is LineKind.MalformedDayHeading)
        assertEquals(6, later.findMigrationCopy(2))
        val sameDay = inline("## 30.Nov.Lun\n- [>] x\n## 99.Zzz.Lun\n- [ ] x\n")
        // OQ1 (user decision 2026-12-04): the candidate under the malformed heading is dated 30.Nov (the last valid
        // date), the same day as the original and after it, so it is the copy. This was assertNull before OQ1.
        assertEquals(4, sameDay.findMigrationCopy(2))
    }

    @Test
    fun undatedCandidateIsIgnored() {
        val m = inline("- [ ] a\n## 30.Nov.Lun\n- [>] a\n")
        assertNull(m.findMigrationCopy(3))
    }

    @Test
    fun emptyAndHeadingOnlyDocumentsHaveNoCopies() {
        for (name in listOf("empty.md", "year-only.md")) {
            val m = JournalParser.parse(fixtureDoc(name))
            for (i in 0 until m.size) assertNull(m.findMigrationCopy(i))
        }
    }

    @Test
    fun relationIsRecomputedFromTheCurrentModelOnEveryCall() {
        val withCopy = inline("## 30.Nov.Lun\n- [>] a\n## 01.Dic.Mar\n- [ ] a\n")
        val withoutCopy = inline("## 30.Nov.Lun\n- [>] a\n## 01.Dic.Mar\n- [ ] b\n")
        assertEquals(4, withCopy.findMigrationCopy(2))
        assertNull(withoutCopy.findMigrationCopy(2))
        assertEquals(4, withCopy.findMigrationCopy(2))
    }

    @Test
    fun queriesDoNotChangeTheDocumentBytes() {
        val d = fixtureDoc("migration-chain.md")
        val before = d.bytes()
        val m = JournalParser.parse(d)
        for (i in 0 until m.size) m.findMigrationCopy(i)
        assertArrayEquals(before, d.bytes())
    }
}
