package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.FixBatch
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.FixKind
import dev.tonatiuham.dotmark.core.writer.HeadingFixOutcome
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Corregir todo" (C-03, ADR-210): the batch of every fixable format correction. The proofs are byte integrity
 * (only item lines change, ADR-010, ADR-011, ADR-070) and equivalence with fixing the problems one by one from the
 * top with the existing single fixes (Q1 = B).
 */
class FixAllTest {

    private fun parse(d: Document): JournalModel = JournalParser.parse(d)

    private fun inline(text: String, bom: Boolean = false): JournalModel = parse(doc(text, bom))

    private fun applied(d: Document, edit: Edit): Document {
        val result = EditApplier.apply(d, edit)
        assertTrue("edit was not applied: $result", result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).document
    }

    /** Independent oracle: fixes each problem from the top, re-parsing after every fix, with the single fixes. */
    private fun oneByOne(original: Document): Document {
        var current = original
        for (i in 0 until original.lines.size) {
            val m = parse(current)
            when (m.kindAt(i)) {
                is LineKind.MalformedDayHeading -> {
                    val fix = FixEdits.fixDayHeading(m, i)
                    if (fix is HeadingFixOutcome.Ready) current = applied(current, fix.edit)
                }
                is LineKind.MalformedEntry -> {
                    val child = FixEdits.makeChildOfPrevious(m, i)
                    val outcome = if (child is EditOutcome.Ready) child else FixEdits.hoistMalformedEntry(m, i)
                    check(outcome is EditOutcome.Ready) { "no entry fix at $i" }
                    current = applied(current, outcome.edit)
                }
                else -> Unit
            }
        }
        return current
    }

    /**
     * The whole proof for one document: the batch equals fixing one by one, only item lines changed (text), every
     * eol, the BOM and the final newline kept, the edit is ReplaceLine ops in ascending order, the inverse restores
     * the original bytes and the batch is idempotent.
     */
    private fun assertBatch(original: Document, label: String): FixBatch {
        val m = parse(original)
        val batch = FixEdits.fixAll(m)
        val after = applied(original, batch.edit)

        assertEquals("$label: batch differs from fixing one by one", oneByOne(original), after)

        assertEquals("$label: line count", original.lines.size, after.lines.size)
        assertEquals("$label: bom", original.bom, after.bom)
        val itemIndices = batch.items.map { it.index }
        assertEquals("$label: items ascending and unique", itemIndices.sorted().distinct(), itemIndices)
        for (i in original.lines.indices) {
            assertEquals("$label: eol of line $i", original.lines[i].eol, after.lines[i].eol)
            if (i !in itemIndices) assertEquals("$label: non-item line $i changed", original.lines[i], after.lines[i])
        }
        for (item in batch.items) {
            assertEquals("$label: before of ${item.index}", original.lines[item.index].text, item.before)
            assertEquals("$label: after of ${item.index}", item.after, after.lines[item.index].text)
        }
        assertEquals(
            "$label: ops are one ReplaceLine per item",
            itemIndices,
            batch.edit.ops.map { (it as LineOp.ReplaceLine).index },
        )
        LineDiff.assertLines(
            batch.items.fold(LineDiff.expect(original)) { e, item -> e.replace(item.index, item.after) }.lines(),
            after,
            redact = false,
        )

        val restored = LineDiff.assertInverseRestores(original, batch.edit)
        assertEquals(after, restored)

        val again = FixEdits.fixAll(parse(after))
        assertTrue("$label: not idempotent: ${again.items}", again.items.isEmpty())
        assertEquals("$label: second edit", Edit.NONE, again.edit)
        return batch
    }

    // ---- fixtures -------------------------------------------------------------------------------------------

    @Test
    fun malformedHeadingsFixtureFixesOnlyTheFixableHeadings() {
        val original = fixtureDoc("malformed-headings.md")
        val m = parse(original)
        val batch = assertBatch(original, "malformed-headings.md")

        val fixable = listOf(4, 6, 8, 9, 10, 14, 15)
        assertEquals(fixable, batch.items.map { it.index })
        for (item in batch.items) {
            assertEquals(FixKind.HEADING, item.kind)
            val preview = (FixEdits.fixDayHeading(m, item.index) as HeadingFixOutcome.Ready).preview
            assertEquals(preview, item.after)
        }

        val after = parse(applied(original, batch.edit))
        for (index in listOf(7, 11, 12, 13)) {
            assertTrue("line $index has no item", batch.items.none { it.index == index })
            assertTrue("line $index stays malformed", after.kindAt(index) is LineKind.MalformedDayHeading)
        }
        for (index in fixable) assertTrue("line $index is a heading now", after.kindAt(index) is LineKind.DayHeading)
    }

    @Test
    fun indentInvalidFixtureFixesEveryMalformedEntry() {
        val original = fixtureDoc("indent-invalid.md")
        val m = parse(original)
        val malformed = (0 until m.size).filter { m.kindAt(it) is LineKind.MalformedEntry }
        assertTrue(malformed.isNotEmpty())

        val batch = assertBatch(original, "indent-invalid.md")
        assertEquals(malformed, batch.items.map { it.index })
        assertTrue(batch.items.all { it.kind == FixKind.HOIST || it.kind == FixKind.CHILD })

        val after = parse(applied(original, batch.edit))
        assertTrue((0 until after.size).none { after.kindAt(it) is LineKind.MalformedEntry })
    }

    @Test
    fun everySyntheticFixtureMatchesFixingOneByOne() {
        for (name in Fixtures.SYNTHETIC) {
            if (name == Fixtures.NON_UTF8) continue
            assertBatch(fixtureDoc(name), name)
        }
    }

    // ---- the Q1 = B rule (ADR-210 examples) -----------------------------------------------------------------

    @Test
    fun example1AnEntryThenAMalformedHeadingThenAMalformedEntryHoistsTheLast() {
        val original = doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n## 1.Dic.Mar\n - [ ] mal\n")
        val batch = assertBatch(original, "example 1")
        assertEquals(listOf(FixKind.HEADING, FixKind.HOIST), batch.items.map { it.kind })
        assertEquals("## 01.Dic.Mar", batch.items[0].after)
        assertEquals("- [ ] mal", batch.items[1].after)
    }

    @Test
    fun example2TwoMalformedEntriesUnderAHeadingHoistTheFirstAndNestTheSecond() {
        val original = doc("# 2026\n## 30.Nov.Lun\n - [ ] uno\n  - [ ] dos\n")
        val batch = assertBatch(original, "example 2")
        assertEquals(listOf(FixKind.HOIST, FixKind.CHILD), batch.items.map { it.kind })
        assertEquals("- [ ] uno", batch.items[0].after)
        assertEquals("\t- [ ] dos", batch.items[1].after)
    }

    @Test
    fun anUnfixableHeadingDoesNotEndTheScopeAndAFixableOneDoes() {
        val unfixable = doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n## 31.Feb.Mar\n - [ ] mal\n")
        val a = assertBatch(unfixable, "unfixable heading")
        assertEquals(listOf(FixKind.CHILD), a.items.map { it.kind })

        val fixable = doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n## 1.Dic.Mar\n - [ ] mal\n")
        assertEquals(listOf(FixKind.HEADING, FixKind.HOIST), assertBatch(fixable, "fixable heading").items.map { it.kind })
    }

    @Test
    fun childTextFollowsTheDominantIndentOfTheFile() {
        val original = doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n    - [ ] b\n    - [ ] c\n\t- [ ] d\n - [ ] mal\n")
        val batch = assertBatch(original, "four spaces")
        assertEquals("    - [ ] mal", batch.items.single().after)
        assertEquals(FixKind.CHILD, batch.items.single().kind)
    }

    // ---- bytes: eol, BOM, final newline ---------------------------------------------------------------------

    @Test
    fun crlfMixedBomAndNoFinalNewlineKeepTheirBytes() {
        val texts = listOf(
            "# 2026\r\n## 1.Dic.Mar\r\n- [ ] a\r\n - [ ] mal\r\n",
            "# 2026\n## 1.Dic.Mar\r\n- [ ] a\n - [ ] mal\r\n  - nota\n",
            "# 2026\n## 1.Dic.Mar\n- [ ] a\n - [ ] sin salto final",
            "# 2026\r\n## 30.Nov.Lun\r\n- [ ] a\r\n  - [ ] ultima mal",
        )
        for ((n, text) in texts.withIndex()) {
            for (bom in listOf(false, true)) {
                val original = doc(text, bom)
                val batch = assertBatch(original, "text $n bom=$bom")
                assertTrue("text $n has items", batch.items.isNotEmpty())
                val after = applied(original, batch.edit)
                assertEquals(bom, after.bom)
                assertEquals(original.lines.last().eol, after.lines.last().eol)
                if (n == 2 || n == 3) assertEquals("", after.lines.last().eol)
                assertTrue(after.bytes().isNotEmpty())
            }
        }
    }

    @Test
    fun noProblemsGiveNoItemsAndNoEdit() {
        for (name in listOf("spec-example.md", "indent-valid.md", "children.md", "empty.md", "bom-only.md")) {
            val m = parse(fixtureDoc(name))
            val problems = (0 until m.size).any {
                val k = m.kindAt(it)
                k is LineKind.MalformedEntry || k is LineKind.MalformedDayHeading
            }
            if (problems) continue
            val batch = FixEdits.fixAll(m)
            assertTrue("$name has no items", batch.items.isEmpty())
            assertEquals(Edit.NONE, batch.edit)
        }
        val clean = FixEdits.fixAll(inline("# 2026\n## 30.Nov.Lun\n- [ ] a\n\t- b\n"))
        assertTrue(clean.items.isEmpty())
        assertEquals(Edit.NONE, clean.edit)
    }

    @Test
    fun theInverseOfTheBatchRestoresTheOriginalBytes() {
        val original = fixtureDoc("malformed-headings.md")
        val batch = FixEdits.fixAll(parse(original))
        assertTrue(batch.items.isNotEmpty())
        val forward = applied(original, batch.edit)
        val back = EditApplier.apply(forward, batch.edit.inverse()) as ApplyResult.Applied
        assertArrayEquals(original.bytes(), back.document.bytes())
    }

    @Test
    fun targetsLimitTheBatchToTheGivenIndices() {
        val original = doc("# 2026\n## 30.Nov.Lun\n - [ ] uno\n  - [ ] dos\n## 1.Dic.Mar\n")
        val m = parse(original)
        val all = FixEdits.fixAll(m)
        assertEquals(listOf(2, 3, 4), all.items.map { it.index })

        val only = FixEdits.fixAll(m, targets = setOf(4))
        assertEquals(listOf(4), only.items.map { it.index })
        assertEquals(1, only.edit.ops.size)

        // A non-target problem is left alone and does not change the scope it would have changed.
        val second = FixEdits.fixAll(m, targets = setOf(3))
        assertEquals(listOf(FixKind.HOIST), second.items.map { it.kind })
    }

    // ---- seeded generated documents -------------------------------------------------------------------------

    private val pool = listOf(
        "# 2026", "# 2025", "", "texto suelto", "## 30.Nov.Lun", "## 01.Dic.Mar",
        "## 1.Dic.Mar", "## 30.Nov.Mar", "## 12.10.Lun", "## 3.Dic.Jue", "## 31.Feb.Mar", "## 12.Oc.Lun",
        "## 29.Feb.Dom", "## Notas",
        "- [ ] tarea", "- [x] hecha", "- [-] cancelada", "- nota", "\t- [ ] hija", "    - nota hija", "\t\t- [ ] nieta",
        " - [ ] un espacio", "  - [ ] dos espacios", "   - nota tres", "     - [ ] cinco", "\t - [ ] tab y espacio",
        "    \t- [ ] espacios y tab",
    )

    private fun generated(seed: Int): Document {
        val random = Random(seed)
        val count = 1 + random.nextInt(16)
        val sb = StringBuilder()
        if (random.nextInt(3) != 0) sb.append("# 2026").append(eol(random))
        repeat(count) {
            sb.append(pool[random.nextInt(pool.size)])
            if (it < count - 1 || random.nextInt(4) != 0) sb.append(eol(random))
        }
        return doc(sb.toString(), bom = random.nextInt(6) == 0)
    }

    private fun eol(random: Random): String = if (random.nextInt(4) == 0) "\r\n" else "\n"

    @Test
    fun threeHundredSeededDocumentsMatchFixingOneByOneAndKeepEveryOtherByte() {
        var withItems = 0
        for (seed in 0 until 300) {
            val batch = assertBatch(generated(seed), "seed $seed")
            if (batch.items.isNotEmpty()) withItems++
        }
        assertTrue("the generator must produce fixable documents (got $withItems)", withItems > 100)
    }
}
