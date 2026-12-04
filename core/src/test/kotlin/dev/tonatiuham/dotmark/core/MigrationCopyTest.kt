package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.findMigrationCopy
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MigrationCopyTest {

    private fun parse(text: String): JournalModel = JournalParser.parse(doc(text))

    @Test
    fun chainFixture() {
        val m = JournalParser.parse(fixtureDoc("migration-chain.md"))
        // 18 -> 13 (earliest later date), not 4 (first in file order)
        assertEquals(13, m.findMigrationCopy(18))
        assertEquals(10, m.findMigrationCopy(13))
        assertEquals(4, m.findMigrationCopy(10)) // tie with 5 broken by file order
        assertNull(m.findMigrationCopy(14)) // no copy
        assertNull(m.findMigrationCopy(15)) // `$a:` differs from `$A:` in rawText
        assertNull(m.findMigrationCopy(1)) // undated
        assertNull(m.findMigrationCopy(4)) // not migrated
    }

    @Test
    fun indentedLineIsNotFirstLevel() {
        val m = JournalParser.parse(fixtureDoc("migration-chain.md"))
        // line 9 is an indented copy dated 02.Dic and would be the copy of 13 if it counted
        assertEquals(10, m.findMigrationCopy(13))
    }

    @Test
    fun copyMayHaveAnyState() {
        val m = parse("# 2026\n## 02.Dic.Mie\n- [>] \$A: cadena\n## 03.Dic.Jue\n- [x] \$A: cadena\n")
        assertEquals(4, m.findMigrationCopy(2))
    }

    @Test
    fun trailingSpaceAndCaseBreakEquality() {
        val m = parse("# 2026\n## 02.Dic.Mie\n- [>] cadena\n## 03.Dic.Jue\n- [ ] cadena \n- [ ] Cadena\n")
        assertNull(m.findMigrationCopy(2))
        val spaced = parse("# 2026\n## 02.Dic.Mie\n- [>] cadena\n## 03.Dic.Jue\n- [ ]  cadena\n")
        assertNull(spaced.findMigrationCopy(2)) // the space after `]` counts
    }

    @Test
    fun sameDateOrEarlierIsNotACopy() {
        val m = parse("# 2026\n## 02.Dic.Mie\n- [>] x\n- [ ] x\n## 01.Dic.Mar\n- [ ] x\n")
        assertNull(m.findMigrationCopy(2))
    }

    @Test
    fun noteIsNotACopy() {
        val m = parse("# 2026\n## 02.Dic.Mie\n- [>] x\n## 03.Dic.Jue\n- x\n")
        assertNull(m.findMigrationCopy(2))
    }

    @Test
    fun malformedHeadingKeepsTheLastValidDate() {
        val m = parse("# 2026\n## 02.Dic.Mie\n- [>] x\n## 03.Dic.Jue\n- [ ] y\n## 99.Zzz.Foo\n- [ ] x\n")
        // the candidate at line 6 takes the date of 03.Dic.Jue, which is after 02.Dic
        assertEquals(6, m.findMigrationCopy(2))
        val same = parse("# 2026\n## 02.Dic.Mie\n- [>] x\n## 99.Zzz.Foo\n- [ ] x\n")
        assertNull(same.findMigrationCopy(2)) // same date as the original (02.Dic)
    }

    @Test
    fun emptyAndUndatedHaveNoCopy() {
        assertEquals(0, parse("").size)
        val m = parse("# 2026\n- [>] x\n## 03.Dic.Jue\n- [ ] x\n")
        assertNull(m.findMigrationCopy(1))
        val noLater = parse("# 2026\n## 03.Dic.Jue\n- [>] x\n")
        assertNull(noLater.findMigrationCopy(2))
    }

    @Test
    fun recomputedOnEveryCallFromTheCurrentModelAndNeverWritten() {
        val d = doc("# 2026\n## 02.Dic.Mie\n- [>] x\n## 03.Dic.Jue\n- [ ] x\n")
        val before = d.bytes()
        val m = JournalParser.parse(d)
        assertEquals(4, m.findMigrationCopy(2))
        assertEquals(4, m.findMigrationCopy(2))
        val edited = parse("# 2026\n## 02.Dic.Mie\n- [>] x\n## 03.Dic.Jue\n- [ ] y\n")
        assertNull(edited.findMigrationCopy(2))
        assertArrayEquals(before, d.bytes())
    }
}
