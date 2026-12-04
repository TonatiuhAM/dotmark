package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditError
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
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
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import kotlin.random.Random

class EditInverseTest {
    // ---- tracer ----

    @Test
    fun specExampleToggleTask1() {
        val before = fixtureDoc("spec-example.md")
        val line5 = before.lines[5]
        val edit = Edit(listOf(LineOp.ReplaceStateChar(5, line5, offset = 3, from = " ", to = "x")))

        val after = LineDiff.assertInverseRestores(before, edit)

        // 03 section 3.12.2: only line 5 changes, and it keeps its LF.
        val expected = LineDiff.expect(before).replace(5, "- [x] \$PSICO: Tarea 1 de psico").lines()
        LineDiff.assertLines(expected, after, redact = false)
        assertEquals(RawLine("- [x] \$PSICO: Tarea 1 de psico", "\n"), after.lines[5])
    }

    @Test
    fun realFixtureFirstPendingTaskToggle() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("real fixture absent", bytes != null)
        val before = (LosslessCodec.read(bytes!!) as ParseResult.Ok).document
        val index = before.lines.indexOfFirst { it.text.startsWith("- [ ] ") }
        Assume.assumeTrue("real fixture has no pending task", index >= 0)
        val line = before.lines[index]

        val edit = Edit(listOf(LineOp.ReplaceStateChar(index, line, offset = 3, from = " ", to = "x")))
        val after = LineDiff.assertInverseRestores(before, edit)

        val expected = LineDiff.expect(before).replace(index, "- [x] " + line.text.substring(6)).lines()
        LineDiff.assertLines(expected, after, redact = true)
    }

    // ---- each op kind ----

    @Test
    fun replaceLineChangesEolAndInverts() {
        val before = doc("a\nb\r\nc")
        val edit = Edit(listOf(LineOp.ReplaceLine(1, RawLine("b", "\r\n"), RawLine("B2", "\n"))))
        val after = LineDiff.assertInverseRestores(before, edit)
        assertArrayEquals("a\nB2\nc".toByteArray(), after.bytes())
    }

    @Test
    fun insertLinesInverts() {
        val before = doc("a\nb\n")
        val edit = Edit(listOf(LineOp.InsertLines(1, listOf(RawLine("x", "\n"), RawLine("y", "\r\n")))))
        val after = LineDiff.assertInverseRestores(before, edit)
        assertArrayEquals("a\nx\ny\r\nb\n".toByteArray(), after.bytes())
    }

    @Test
    fun deleteLinesInverts() {
        val before = doc("a\nb\nc\nd\n")
        val edit = Edit(listOf(LineOp.DeleteLines(1, before.lines.subList(1, 3))))
        val after = LineDiff.assertInverseRestores(before, edit)
        assertArrayEquals("a\nd\n".toByteArray(), after.bytes())
    }

    @Test
    fun emojiStateCharRoundTrip() {
        val before = doc("- [🎉] tarea\n")
        val line = before.lines[0]
        val edit = Edit(listOf(LineOp.ReplaceStateChar(0, line, offset = 3, from = "🎉", to = "x")))
        val after = LineDiff.assertInverseRestores(before, edit)
        assertEquals(RawLine("- [x] tarea", "\n"), after.lines[0])
    }

    @Test
    fun stateCharKeepsBomAndEol() {
        val before = doc("- [ ] a\r\n- [ ] b\r\n", bom = true)
        val edit = Edit(listOf(LineOp.ReplaceStateChar(1, before.lines[1], 3, " ", ">")))
        val after = LineDiff.assertInverseRestores(before, edit)
        assertTrue(after.bom)
        assertArrayEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "- [ ] a\r\n- [>] b\r\n".toByteArray(), after.bytes())
    }

    // ---- adjacency, ordering, empty ----

    @Test
    fun descendingAndAdjacentDeletesInvert() {
        val before = doc((0..7).joinToString("") { "l$it\n" })
        val lines = before.lines

        val adjacent = Edit(listOf(LineOp.DeleteLines(5, listOf(lines[5])), LineOp.DeleteLines(4, listOf(lines[4]))))
        val afterAdjacent = LineDiff.assertInverseRestores(before, adjacent)
        LineDiff.assertLines(LineDiff.expect(before).delete(4..5).lines(), afterAdjacent, redact = false)

        val gap = Edit(listOf(LineOp.DeleteLines(5, listOf(lines[5])), LineOp.DeleteLines(2, listOf(lines[2]))))
        val afterGap = LineDiff.assertInverseRestores(before, gap)
        LineDiff.assertLines(LineDiff.expect(before).delete(5..5).delete(2..2).lines(), afterGap, redact = false)
    }

    @Test
    fun deleteLastLineWithoutFinalNewline() {
        val before = doc("a\nb")
        val edit = Edit(listOf(LineOp.DeleteLines(1, listOf(RawLine("b", "")))))
        val after = LineDiff.assertInverseRestores(before, edit)
        assertArrayEquals("a\n".toByteArray(), after.bytes())
    }

    @Test
    fun deleteEveryLineThenInsertIntoZeroLines() {
        val before = doc("a\nb\n")
        val deleteAll = Edit(listOf(LineOp.DeleteLines(0, before.lines)))
        val empty = LineDiff.assertInverseRestores(before, deleteAll)
        assertEquals(0, empty.lines.size)

        val zero = doc("")
        val insert = Edit(listOf(LineOp.InsertLines(0, listOf(RawLine("x", "\n")))))
        val after = LineDiff.assertInverseRestores(zero, insert)
        assertArrayEquals("x\n".toByteArray(), after.bytes())
    }

    @Test
    fun zeroLineDocumentOnlyAcceptsInsertAtZero() {
        val zero = doc("")
        val line = RawLine("a", "\n")
        assertRejected(zero, Edit(listOf(LineOp.ReplaceLine(0, line, line))), EditError.OutOfRange(0, 0))
        assertRejected(zero, Edit(listOf(LineOp.DeleteLines(0, listOf(line)))), EditError.OutOfRange(0, 0))
        assertRejected(zero, Edit(listOf(LineOp.ReplaceStateChar(0, line, 0, "a", "b"))), EditError.OutOfRange(0, 0))
        assertRejected(zero, Edit(listOf(LineOp.InsertLines(1, listOf(line)))), EditError.OutOfRange(0, 1))
        assertTrue(EditApplier.apply(zero, Edit(listOf(LineOp.InsertLines(0, listOf(line))))) is ApplyResult.Applied)
    }

    @Test
    fun editNoneIsIdentity() {
        val before = fixtureDoc("states.md")
        val result = EditApplier.apply(before, Edit.NONE) as ApplyResult.Applied
        assertEquals(before, result.document)
        assertTrue(result.inverse.isEmpty)
        assertTrue(Edit.NONE.isEmpty)
        assertTrue(Edit(emptyList()).inverse().isEmpty)
    }

    @Test
    fun inverseIsReversedListOfInverses() {
        val a = LineOp.ReplaceLine(0, RawLine("a", "\n"), RawLine("A", "\n"))
        val b = LineOp.InsertLines(1, listOf(RawLine("x", "\n")))
        val c = LineOp.DeleteLines(2, listOf(RawLine("c", "\n")))
        assertEquals(listOf(c.inverse(), b.inverse(), a.inverse()), Edit(listOf(a, b, c)).inverse().ops)

        val s = LineOp.ReplaceStateChar(0, RawLine("- [ ] t", "\n"), 3, " ", "x")
        assertEquals(s, s.inverse().inverse())
        assertEquals(RawLine("- [x] t", "\n"), s.written())
    }

    @Test
    fun multiOpEditAppliesInOrderAndInverts() {
        val before = doc("a\nb\nc\nd\n")
        val lines = before.lines
        val edit = Edit(
            listOf(
                LineOp.ReplaceLine(0, lines[0], RawLine("A", "\n")),
                LineOp.InsertLines(1, listOf(RawLine("new", "\n"))),
                // index 3 refers to the document after the insert: that is the original line c.
                LineOp.DeleteLines(3, listOf(lines[2])),
            ),
        )
        val after = LineDiff.assertInverseRestores(before, edit)
        assertArrayEquals("A\nnew\nb\nd\n".toByteArray(), after.bytes())
    }

    // ---- rejection: nothing partial, input untouched ----

    @Test
    fun mismatchOnTextOrOnEolOnly() {
        val before = doc("a\nb\n")
        val replacement = RawLine("z", "\n")
        assertRejected(before, Edit(listOf(LineOp.ReplaceLine(0, RawLine("zzz", "\n"), replacement))), EditError.Mismatch(0, 0))
        assertRejected(before, Edit(listOf(LineOp.ReplaceLine(0, RawLine("a", "\r\n"), replacement))), EditError.Mismatch(0, 0))
        assertRejected(before, Edit(listOf(LineOp.DeleteLines(0, listOf(RawLine("a", "\n"), RawLine("b", "\r\n"))))), EditError.Mismatch(0, 1))
        assertRejected(before, Edit(listOf(LineOp.ReplaceStateChar(0, RawLine("a", "\n"), 0, "x", "y"))), EditError.Mismatch(0, 0))
    }

    @Test
    fun stateCharMismatchOnFromAndInvalidCodePoints() {
        val before = doc("- [ ] t\n")
        val line = before.lines[0]
        assertRejected(before, Edit(listOf(LineOp.ReplaceStateChar(0, line, 3, "x", ">"))), EditError.Mismatch(0, 0))
        assertRejected(before, Edit(listOf(LineOp.ReplaceStateChar(0, line, 40, " ", ">"))), EditError.Mismatch(0, 0))
        assertThrows(IllegalArgumentException::class.java) { LineOp.ReplaceStateChar(0, line, 3, "ab", ">") }
        assertThrows(IllegalArgumentException::class.java) { LineOp.ReplaceStateChar(0, line, 3, " ", "") }
        assertThrows(IllegalArgumentException::class.java) { LineOp.InsertLines(0, emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { LineOp.DeleteLines(0, emptyList()) }
    }

    @Test
    fun outOfRangeRejected() {
        val before = doc("a\nb\n")
        val line = RawLine("a", "\n")
        assertRejected(before, Edit(listOf(LineOp.ReplaceLine(5, line, line))), EditError.OutOfRange(0, 5))
        assertRejected(before, Edit(listOf(LineOp.ReplaceLine(-1, line, line))), EditError.OutOfRange(0, -1))
        assertRejected(before, Edit(listOf(LineOp.InsertLines(3, listOf(line)))), EditError.OutOfRange(0, 3))
        assertRejected(before, Edit(listOf(LineOp.InsertLines(-1, listOf(line)))), EditError.OutOfRange(0, -1))
        assertRejected(before, Edit(listOf(LineOp.DeleteLines(1, before.lines))), EditError.OutOfRange(0, 1))
    }

    @Test
    fun invalidResultRejected() {
        val before = doc("a\nb\n")
        // A line without separator before another line would merge with it on write.
        assertRejected(before, Edit(listOf(LineOp.InsertLines(0, listOf(RawLine("x", ""))))), EditError.InvalidResult)
        // Inserting after a last line that has no separator would merge into it.
        val noFinal = doc("a")
        assertRejected(noFinal, Edit(listOf(LineOp.InsertLines(1, listOf(RawLine("x", "\n"))))), EditError.InvalidResult)
        // Unpaired surrogate cannot be written as UTF-8.
        val lone = RawLine("\uD83D", "\n")
        assertRejected(before, Edit(listOf(LineOp.ReplaceLine(0, before.lines[0], lone))), EditError.InvalidResult)
        assertRejected(before, Edit(listOf(LineOp.InsertLines(0, listOf(lone)))), EditError.InvalidResult)
        // A state char that makes the text end in CR before an LF eol would re-read as CRLF.
        val ab = doc("ab\n")
        assertRejected(ab, Edit(listOf(LineOp.ReplaceStateChar(0, ab.lines[0], 1, "b", "\r"))), EditError.InvalidResult)
        // A state char that is LF would split the line.
        assertRejected(ab, Edit(listOf(LineOp.ReplaceStateChar(0, ab.lines[0], 1, "b", "\n"))), EditError.InvalidResult)
    }

    @Test
    fun rejectionIsAllOrNothing() {
        val before = doc("a\nb\nc\n")
        val lines = before.lines
        val edit = Edit(
            listOf(
                LineOp.ReplaceLine(0, lines[0], RawLine("A", "\n")),
                LineOp.ReplaceLine(1, RawLine("not b", "\n"), RawLine("B", "\n")),
            ),
        )
        assertRejected(before, edit, EditError.Mismatch(1, 1))
    }

    @Test
    fun applyingTheSameEditTwiceIsMismatch() {
        val before = doc("a\nb\n")
        val edit = Edit(listOf(LineOp.ReplaceLine(0, before.lines[0], RawLine("A", "\n"))))
        val first = EditApplier.apply(before, edit) as ApplyResult.Applied
        val second = EditApplier.apply(first.document, edit)
        assertEquals(ApplyResult.Rejected(EditError.Mismatch(0, 0)), second)
    }

    // ---- shared writer outcome contract ----

    @Test
    fun outcomeContractExists() {
        assertEquals(11, RejectReason.values().size)
        val outcomes: List<EditOutcome> =
            listOf(EditOutcome.Ready(Edit.NONE), EditOutcome.NoChange, EditOutcome.Rejected(RejectReason.EMPTY_TEXT))
        val labels = outcomes.map {
            when (it) {
                is EditOutcome.Ready -> "ready"
                EditOutcome.NoChange -> "nochange"
                is EditOutcome.Rejected -> it.reason.name
            }
        }
        assertEquals(listOf("ready", "nochange", "EMPTY_TEXT"), labels)
    }

    // ---- randomized round trips ----

    @Test
    fun fiveHundredSeededRandomEditsRoundTrip() {
        for (seed in 0 until 500) {
            val text = Fuzz.text(seed, 40)
            val original = (LosslessCodec.read(text.toByteArray(Charsets.UTF_8)) as ParseResult.Ok).document
            val random = Random(seed.toLong() * 7919 + 1)

            var current = original
            val ops = ArrayList<LineOp>()
            repeat(random.nextInt(1, 5)) {
                val op = randomOp(random, current) ?: return@repeat
                val step = EditApplier.apply(current, Edit(listOf(op)))
                assertTrue("seed $seed: op ${ops.size} was not applied", step is ApplyResult.Applied)
                current = (step as ApplyResult.Applied).document
                ops += op
            }

            val edit = Edit(ops)
            val forward = LineDiff.assertInverseRestores(original, edit)
            assertEquals("seed $seed: whole edit differs from step-by-step result", current, forward)
        }
    }

    private fun randomOp(random: Random, current: Document): LineOp? {
        val lines = current.lines
        return when (random.nextInt(4)) {
            0 -> {
                if (lines.isEmpty()) return null
                val i = random.nextInt(lines.size)
                LineOp.ReplaceLine(i, lines[i], RawLine(randomText(random), lines[i].eol))
            }
            1 -> {
                val withText = lines.indices.filter { lines[it].text.isNotEmpty() }
                if (withText.isEmpty()) return null
                val i = withText[random.nextInt(withText.size)]
                val text = lines[i].text
                val offset = text.offsetByCodePoints(0, random.nextInt(text.codePointCount(0, text.length)))
                val from = String(Character.toChars(text.codePointAt(offset)))
                LineOp.ReplaceStateChar(i, lines[i], offset, from, STATE_CHARS[random.nextInt(STATE_CHARS.size)])
            }
            2 -> {
                val maxIndex = if (lines.isNotEmpty() && lines.last().eol.isEmpty()) lines.size - 1 else lines.size
                val i = random.nextInt(maxIndex + 1)
                val count = random.nextInt(1, 3)
                LineOp.InsertLines(i, List(count) { RawLine(randomText(random), "\n") })
            }
            else -> {
                if (lines.isEmpty()) return null
                val start = random.nextInt(lines.size)
                val length = random.nextInt(1, minOf(3, lines.size - start) + 1)
                LineOp.DeleteLines(start, lines.subList(start, start + length).toList())
            }
        }
    }

    private fun randomText(random: Random): String =
        buildString { repeat(random.nextInt(0, 5)) { append(TEXT_PIECES[random.nextInt(TEXT_PIECES.size)]) } }

    private fun assertRejected(before: Document, edit: Edit, error: EditError) {
        val snapshotBytes = before.bytes()
        val snapshotLines = before.lines.toList()
        assertEquals(ApplyResult.Rejected(error), EditApplier.apply(before, edit))
        assertArrayEquals("input bytes changed by a rejected edit", snapshotBytes, before.bytes())
        assertEquals("input lines changed by a rejected edit", snapshotLines, before.lines)
    }

    private companion object {
        val TEXT_PIECES = listOf("a", "b", "é", "🎉", "\t", " ", "- [ ] ", "x", "==", "\$T: ", "﻿")
        val STATE_CHARS = listOf("x", ">", "-", " ", "🎉", "é")
    }
}
