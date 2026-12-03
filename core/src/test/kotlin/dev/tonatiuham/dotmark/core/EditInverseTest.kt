package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditError
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.Fuzz
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.random.Random

class EditInverseTest {
    @Test
    fun specExampleToggleTask1() {
        val before = fixtureDoc("spec-example.md")
        val line5 = before.lines[5]
        assertEquals("- [ ] \$PSICO: Tarea 1 de psico", line5.text)
        val edit = Edit(listOf(LineOp.ReplaceStateChar(5, line5, offset = 3, from = " ", to = "x")))

        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        val expected = LineDiff.expect(before).replace(5, "- [x] \$PSICO: Tarea 1 de psico").lines()
        LineDiff.assertLines(expected, applied.document, redact = false)
        assertEquals(RawLine("- [x] \$PSICO: Tarea 1 de psico", "\n"), applied.document.lines[5])

        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun realFixtureFirstPendingTaskToggle() {
        val bytes = Fixtures.private("bullet-journal.md")
        assumeTrue("real fixture absent", bytes != null)
        val parsed = LosslessCodec.read(bytes!!)
        assumeTrue("real fixture not valid UTF-8", parsed is ParseResult.Ok)
        val before = (parsed as ParseResult.Ok).document
        val index = before.lines.indexOfFirst { it.text.startsWith("- [ ] ") }
        assumeTrue("no pending task in the real fixture", index >= 0)

        val edit = Edit(listOf(LineOp.ReplaceStateChar(index, before.lines[index], offset = 3, from = " ", to = "x")))
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        val oldLine = before.lines[index]
        val newText = oldLine.text.substring(0, 3) + "x" + oldLine.text.substring(4)
        val expected = LineDiff.expect(before).replace(index, newText).lines()
        LineDiff.assertLines(expected, applied.document, redact = true)

        LineDiff.assertInverseRestores(before, edit)
        assertEquals(before.lines.size, applied.document.lines.size)
        // Only the length-preserving state char differs.
        assertEquals(before.bytes().size, applied.document.bytes().size)
    }

    private fun applied(document: Document, edit: Edit): ApplyResult.Applied {
        val r = EditApplier.apply(document, edit)
        assertTrue("edit rejected: $r", r is ApplyResult.Applied)
        return r as ApplyResult.Applied
    }

    private fun rejected(document: Document, edit: Edit): EditError {
        val before = document.bytes()
        val r = EditApplier.apply(document, edit)
        assertTrue("edit applied but should be rejected", r is ApplyResult.Rejected)
        assertArrayEquals("input changed by a rejected edit", before, document.bytes())
        return (r as ApplyResult.Rejected).error
    }

    private fun text(document: Document): String = String(document.bytes(), Charsets.UTF_8)

    @Test
    fun replaceLineInsertAndDeleteInvertByteExact() {
        val before = doc("one\r\ntwo\nthree\nfour")
        LineDiff.assertInverseRestores(
            before,
            Edit(listOf(LineOp.ReplaceLine(1, before.lines[1], RawLine("TWO!", "\r\n")))),
        )
        LineDiff.assertInverseRestores(
            before,
            Edit(listOf(LineOp.InsertLines(2, listOf(RawLine("a", "\n"), RawLine("b", "\r\n"))))),
        )
        LineDiff.assertInverseRestores(before, Edit(listOf(LineOp.DeleteLines(1, before.lines.subList(1, 3)))))
        val ins = applied(before, Edit(listOf(LineOp.InsertLines(0, listOf(RawLine("z", "\n"))))))
        assertEquals(RawLine("z", "\n"), ins.document.lines[0])
        assertEquals(before.lines.size + 1, ins.document.lines.size)
    }

    @Test
    fun stateCharWithTwoUnitCodePointInvertsExactly() {
        val before = doc("- [🎉] fiesta\n")
        val edit = Edit(listOf(LineOp.ReplaceStateChar(0, before.lines[0], 3, "🎉", "x")))
        val result = applied(before, edit)
        assertEquals(RawLine("- [x] fiesta", "\n"), result.document.lines[0])
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun descendingAdjacentDeletesInvertAndOnlyDeletedBytesDisappear() {
        val before = doc("l0\nl1\nl2\nl3\nl4\nl5\nl6\n")
        val edit = Edit(
            listOf(
                LineOp.DeleteLines(5, listOf(before.lines[5])),
                LineOp.DeleteLines(2, listOf(before.lines[2])),
            ),
        )
        assertEquals("l0\nl1\nl3\nl4\nl6\n", text(applied(before, edit).document))
        LineDiff.assertInverseRestores(before, edit)

        val adjacent = Edit(
            listOf(
                LineOp.DeleteLines(3, listOf(before.lines[3])),
                LineOp.DeleteLines(2, listOf(before.lines[2])),
            ),
        )
        assertEquals("l0\nl1\nl4\nl5\nl6\n", text(applied(before, adjacent).document))
        LineDiff.assertInverseRestores(before, adjacent)
    }

    @Test
    fun deleteLastLineOfFileWithoutFinalNewline() {
        val before = doc("a\nb")
        val edit = Edit(listOf(LineOp.DeleteLines(1, listOf(RawLine("b", "")))))
        val result = applied(before, edit)
        assertEquals("a\n", text(result.document))
        assertEquals("a\nb", text(applied(result.document, result.inverse).document))
    }

    @Test
    fun deletingEveryLineAndInsertingIntoZeroLineDocument() {
        val before = doc("a\nb\n")
        val all = Edit(listOf(LineOp.DeleteLines(0, before.lines)))
        val empty = applied(before, all)
        assertEquals(0, empty.document.lines.size)
        assertEquals(0, empty.document.bytes().size)
        LineDiff.assertInverseRestores(before, all)

        val zero = doc("")
        LineDiff.assertInverseRestores(zero, Edit(listOf(LineOp.InsertLines(0, listOf(RawLine("x", "\n"))))))
        assertEquals(
            EditError.OutOfRange(0, 1),
            rejected(zero, Edit(listOf(LineOp.InsertLines(1, listOf(RawLine("x", "\n")))))),
        )
        assertEquals(
            EditError.OutOfRange(0, 0),
            rejected(zero, Edit(listOf(LineOp.ReplaceLine(0, RawLine("x", "\n"), RawLine("y", "\n"))))),
        )
    }

    @Test
    fun staleContentOutOfRangeAndInvalidResultAreRejectedUntouched() {
        val before = doc("a\r\nb\nc\n")
        // text differs
        assertEquals(
            EditError.Mismatch(0, 1),
            rejected(before, Edit(listOf(LineOp.ReplaceLine(1, RawLine("B", "\n"), RawLine("x", "\n"))))),
        )
        // eol only differs
        assertEquals(
            EditError.Mismatch(0, 0),
            rejected(before, Edit(listOf(LineOp.ReplaceLine(0, RawLine("a", "\n"), RawLine("x", "\n"))))),
        )
        assertEquals(
            EditError.Mismatch(0, 2),
            rejected(before, Edit(listOf(LineOp.DeleteLines(1, listOf(before.lines[1], RawLine("c", "\r\n")))))),
        )
        assertEquals(
            EditError.OutOfRange(0, 4),
            rejected(before, Edit(listOf(LineOp.InsertLines(4, listOf(RawLine("x", "\n")))))),
        )
        assertEquals(
            EditError.OutOfRange(0, 2),
            rejected(before, Edit(listOf(LineOp.DeleteLines(2, before.lines.subList(1, 3))))),
        )
        assertEquals(
            EditError.OutOfRange(0, -1),
            rejected(before, Edit(listOf(LineOp.InsertLines(-1, listOf(RawLine("x", "\n")))))),
        )
        // a line without separator before another line
        assertEquals(
            EditError.InvalidResult,
            rejected(before, Edit(listOf(LineOp.InsertLines(0, listOf(RawLine("x", "")))))),
        )
        // unpaired surrogate
        assertEquals(
            EditError.InvalidResult,
            rejected(before, Edit(listOf(LineOp.ReplaceLine(1, before.lines[1], RawLine("\uD83C", "\n"))))),
        )
        // CR-ending text before an LF separator
        val blank = doc(" \n")
        assertEquals(
            EditError.InvalidResult,
            rejected(blank, Edit(listOf(LineOp.ReplaceStateChar(0, blank.lines[0], 0, " ", "\r")))),
        )
    }

    @Test
    fun laterOpFailureLeavesNoPartialChange() {
        val before = doc("a\nb\nc\n")
        val edit = Edit(
            listOf(
                LineOp.ReplaceLine(0, before.lines[0], RawLine("A", "\n")),
                LineOp.ReplaceLine(2, RawLine("zzz", "\n"), RawLine("C", "\n")),
            ),
        )
        assertEquals(EditError.Mismatch(1, 2), rejected(before, edit))
    }

    @Test
    fun applyingTheSameEditTwiceIsRejectedAsMismatch() {
        val before = doc("- [ ] tarea\n")
        val edit = Edit(listOf(LineOp.ReplaceStateChar(0, before.lines[0], 3, " ", "x")))
        val once = applied(before, edit)
        assertEquals(EditError.Mismatch(0, 0), rejected(once.document, edit))
    }

    @Test
    fun emptyEditIsIdentityWithEmptyInverse() {
        val before = doc("a\nb")
        val result = applied(before, Edit.NONE)
        assertTrue(result.inverse.isEmpty)
        assertArrayEquals(before.bytes(), result.document.bytes())
        assertEquals(before, result.document)
    }

    @Test
    fun editInverseIsReversedListOfOpInversesAndMultiOpRestores() {
        val before = doc("a\nb\nc\n")
        val ops = listOf(
            LineOp.ReplaceLine(0, before.lines[0], RawLine("A", "\n")),
            LineOp.InsertLines(1, listOf(RawLine("n", "\n"))),
            LineOp.DeleteLines(3, listOf(before.lines[2])),
        )
        val edit = Edit(ops)
        assertEquals(ops.asReversed().map { it.inverse() }, edit.inverse().ops)
        assertEquals(edit, edit.inverse().inverse())
        assertEquals("A\nn\nb\n", text(applied(before, edit).document))
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun bomIsPreservedThroughEditAndInverse() {
        val before = doc("- [ ] a\nb\n", bom = true)
        val edit = Edit(listOf(LineOp.ReplaceStateChar(0, before.lines[0], 3, " ", "x")))
        assertTrue(applied(before, edit).document.bom)
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun randomEditsRoundTripThroughInverse() {
        for (seed in 0 until 500) {
            val before = doc(Fuzz.text(seed, 40))
            val edit = randomEdit(before, Random(seed))
            val first = EditApplier.apply(before, edit)
            assertTrue("seed $seed: edit rejected ${(first as? ApplyResult.Rejected)?.error}", first is ApplyResult.Applied)
            first as ApplyResult.Applied
            val second = EditApplier.apply(first.document, first.inverse)
            assertTrue("seed $seed: inverse rejected ${(second as? ApplyResult.Rejected)?.error}", second is ApplyResult.Applied)
            second as ApplyResult.Applied
            assertArrayEquals("seed $seed: bytes differ after inverse", before.bytes(), second.document.bytes())
        }
    }

    /** 1 to 4 ops built against the evolving document, tracked independently of EditApplier. */
    private fun randomEdit(before: Document, random: Random): Edit {
        val working = before.lines.toMutableList()
        val ops = ArrayList<LineOp>()
        repeat(1 + random.nextInt(4)) {
            val kinds = if (working.isEmpty()) listOf(2) else listOf(0, 1, 2, 3)
            when (kinds[random.nextInt(kinds.size)]) {
                0 -> {
                    val i = random.nextInt(working.size)
                    val line = working[i]
                    if (line.text.isEmpty()) return@repeat
                    val from = String(Character.toChars(line.text.codePointAt(0)))
                    val op = LineOp.ReplaceStateChar(i, line, 0, from, "x")
                    working[i] = op.written()
                    ops += op
                }
                1 -> {
                    val i = random.nextInt(working.size)
                    val line = working[i]
                    val replacement = RawLine("r${random.nextInt(1000)} é🎉", line.eol)
                    ops += LineOp.ReplaceLine(i, line, replacement)
                    working[i] = replacement
                }
                2 -> {
                    // Never after a last line without separator.
                    val maxIndex = if (working.isNotEmpty() && working.last().eol.isEmpty()) working.size - 1 else working.size
                    val i = random.nextInt(maxIndex + 1)
                    val lines = List(1 + random.nextInt(3)) { RawLine("n${random.nextInt(1000)}", "\n") }
                    ops += LineOp.InsertLines(i, lines)
                    working.addAll(i, lines)
                }
                else -> {
                    val i = random.nextInt(working.size)
                    val n = 1 + random.nextInt(minOf(3, working.size - i))
                    ops += LineOp.DeleteLines(i, working.subList(i, i + n).toList())
                    repeat(n) { working.removeAt(i) }
                }
            }
        }
        return Edit(ops)
    }
}
