package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.EntryEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryEditTest {

    private fun ready(outcome: EditOutcome): EditOutcome.Ready {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        return outcome as EditOutcome.Ready
    }

    private fun rejected(outcome: EditOutcome, reason: RejectReason) {
        assertEquals(EditOutcome.Rejected(reason), outcome)
    }

    /** Edits one line of a fixture and asserts only that line changed, to [newText], with the inverse restoring bytes. */
    private fun assertOnlyLineBecomes(name: String, index: Int, newText: String, outcome: (Document) -> EditOutcome) {
        val before = fixtureDoc(name)
        val edit = ready(outcome(before)).edit
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        val expected = LineDiff.expect(before).replace(index, newText).lines()
        LineDiff.assertLines(expected, applied.document, redact = false)
        LineDiff.assertInverseRestores(before, edit)
    }

    private fun edit(index: Int, text: String, tags: List<String> = emptyList()): (Document) -> EditOutcome =
        { EntryEdits.editEntry(JournalParser.parse(it), index, text, tags) }

    @Test
    fun editTaskKeepsStateAndSeparator() {
        assertOnlyLineBecomes("spec-example.md", 8, "- [x] Comprar pan integral", edit(8, "Comprar pan integral"))
    }

    @Test
    fun crlfEolKept() {
        val before = fixtureDoc("crlf.md")
        val edit = ready(EntryEdits.editEntry(JournalParser.parse(before), 3, "uno editado", emptyList())).edit
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        assertEquals(RawLine("- [ ] uno editado", "\r\n"), applied.document.lines[3])
        val expected = LineDiff.expect(before).replaceLine(3, RawLine("- [ ] uno editado", "\r\n")).lines()
        LineDiff.assertLines(expected, applied.document, redact = false)
        LineDiff.assertInverseRestores(before, edit)
    }
}
