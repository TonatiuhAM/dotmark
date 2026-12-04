package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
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

    private fun edited(name: String, index: Int, text: String, tags: List<String> = emptyList()): EditOutcome =
        EntryEdits.editEntry(JournalParser.parse(fixtureDoc(name)), index, text, tags)

    @Test
    fun tagsGoBeforeTheTextInUppercase() {
        assertOnlyLineBecomes("spec-example.md", 5, "- [ ] \$PSICO: \$URGENTE: Tarea 1", edit(5, "Tarea 1", listOf("psico", "urgente")))
    }

    @Test
    fun indentationIsKept() {
        assertOnlyLineBecomes("spec-example.md", 6, "\t- [ ] nuevo", edit(6, "nuevo"))
        assertOnlyLineBecomes("spec-example.md", 11, "\t- Comentario nuevo", edit(11, "Comentario nuevo"))
    }

    @Test
    fun noteKeepsItsShapeAndGetsFieldTag() {
        assertOnlyLineBecomes("spec-example.md", 12, "- \$NAVIDAD: Regalos", edit(12, "Regalos", listOf("NAVIDAD")))
    }

    @Test
    fun lineBreaksInNewTextNeverReachTheFile() {
        assertOnlyLineBecomes("spec-example.md", 8, "- [x] uno dos tres", edit(8, "uno\ndos\r\ntres"))
    }

    @Test
    fun lowercaseTagAndSameTextIsNoChange() {
        assertEquals(EditOutcome.NoChange, edited("tags.md", 5, "nota con tag en minusculas", listOf("NAVIDAD")))
    }

    @Test
    fun lowercaseTagIsNormalizedOnARealChange() {
        assertOnlyLineBecomes("tags.md", 5, "- \$NAVIDAD: nuevo", edit(5, "nuevo", listOf("navidad")))
    }

    @Test
    fun trailingSpacesAreNoChange() {
        assertEquals(EditOutcome.NoChange, edited("trailing-spaces.md", 3, "con espacios finales"))
        assertEquals(EditOutcome.NoChange, edited("trailing-spaces.md", 4, "nota con espacio final"))
    }

    @Test
    fun missingSpaceAfterCheckboxIsNormalizedOnlyOnARealChange() {
        assertEquals(EditOutcome.NoChange, edited("empty-task.md", 4, "texto"))
        assertOnlyLineBecomes("empty-task.md", 4, "- [ ] otro", edit(4, "otro"))
    }

    @Test
    fun unknownAndEmojiStatesAreKept() {
        assertOnlyLineBecomes("states.md", 9, "- [?] nuevo", edit(9, "nuevo"))
        assertOnlyLineBecomes("states.md", 10, "- [\uD83C\uDF89] nuevo", edit(10, "nuevo"))
    }

    @Test
    fun noteTextThatLooksLikeACheckboxIsRejected() {
        rejected(edited("spec-example.md", 10, "[x] algo"), RejectReason.REPARSE_MISMATCH)
        rejected(edited("spec-example.md", 10, "[ ] algo"), RejectReason.REPARSE_MISMATCH)
    }

    @Test
    fun taskTextThatLooksLikeACheckboxStaysValid() {
        assertOnlyLineBecomes("spec-example.md", 8, "- [x] [x] algo", edit(8, "[x] algo"))
    }

    @Test
    fun emptyTextIsRejected() {
        rejected(edited("spec-example.md", 8, ""), RejectReason.EMPTY_TEXT)
        rejected(edited("spec-example.md", 8, "  \n "), RejectReason.EMPTY_TEXT)
        rejected(edited("spec-example.md", 8, "\$A: ", listOf("B")), RejectReason.EMPTY_TEXT)
    }

    @Test
    fun invalidFieldTagIsRejected() {
        rejected(edited("spec-example.md", 8, "x", listOf("CAF\u00C9")), RejectReason.INVALID_TAG)
    }

    @Test
    fun onlyTasksAndNotesCanBeEdited() {
        rejected(edited("spec-example.md", 13, "x"), RejectReason.NOT_AN_ENTRY) // MalformedEntry
        rejected(edited("spec-example.md", 4, "x"), RejectReason.NOT_AN_ENTRY) // heading
        rejected(edited("spec-example.md", 9, "x"), RejectReason.NOT_AN_ENTRY) // opaque
        rejected(edited("spec-example.md", -1, "x"), RejectReason.INDEX_OUT_OF_RANGE)
        rejected(edited("spec-example.md", 99, "x"), RejectReason.INDEX_OUT_OF_RANGE)
    }

    private fun converted(name: String, index: Int): EditOutcome =
        EntryEdits.convertNoteToTask(JournalParser.parse(fixtureDoc(name)), index)

    private fun deleted(name: String, index: Int): EditOutcome =
        EntryEdits.deleteEntry(JournalParser.parse(fixtureDoc(name)), index)

    @Test
    fun convertNoteInsertsOnlyTheCheckbox() {
        assertOnlyLineBecomes(
            "spec-example.md", 12, "- [ ] \$NAVIDAD: Posibles regalos son...",
        ) { EntryEdits.convertNoteToTask(JournalParser.parse(it), 12) }
        assertOnlyLineBecomes("children.md", 7, "\t- [ ] nota hija") { EntryEdits.convertNoteToTask(JournalParser.parse(it), 7) }
    }

    @Test
    fun convertNoteKeepsItsChildren() {
        assertOnlyLineBecomes("children.md", 12, "- [ ] nota padre") { EntryEdits.convertNoteToTask(JournalParser.parse(it), 12) }
        val after = EditApplier.apply(
            fixtureDoc("children.md"),
            (converted("children.md", 12) as EditOutcome.Ready).edit,
        ) as ApplyResult.Applied
        assertEquals(fixtureDoc("children.md").lines[13], after.document.lines[13])
    }

    @Test
    fun convertRejectsWhatIsNotANote() {
        rejected(converted("spec-example.md", 5), RejectReason.NOT_A_NOTE) // task
        rejected(converted("indent-invalid.md", 5), RejectReason.NOT_A_NOTE) // MalformedEntry
        rejected(converted("spec-example.md", 9), RejectReason.NOT_A_NOTE) // opaque
        rejected(converted("spec-example.md", 99), RejectReason.INDEX_OUT_OF_RANGE)
    }

    @Test
    fun deleteRemovesDescendantRunsInDescendingOrderAndKeepsOpaqueAndMalformedLines() {
        val before = fixtureDoc("children.md")
        val edit = (deleted("children.md", 3) as EditOutcome.Ready).edit
        assertEquals(listOf(11, 9, 3), edit.ops.map { it.index })
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        val expected = LineDiff.expect(before).delete(3..7).delete(9..9).delete(11..11).lines()
        LineDiff.assertLines(expected, applied.document, redact = false)
        assertEquals(RawLine("==SECCION==", "\n"), applied.document.lines[3])
        assertEquals(RawLine(" - [ ] mal indentada", "\n"), applied.document.lines[4])
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun deleteNeverTouchesTheNextSibling() {
        val before = fixtureDoc("children.md")
        val edit = (deleted("children.md", 4) as EditOutcome.Ready).edit
        assertEquals(1, edit.ops.size)
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        LineDiff.assertLines(LineDiff.expect(before).delete(4..4).lines(), applied.document, redact = false)
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun deleteTakesAContiguousSubtreeAsOneRun() {
        val before = fixtureDoc("children.md")
        val edit = (deleted("children.md", 5) as EditOutcome.Ready).edit
        assertEquals(1, edit.ops.size)
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        LineDiff.assertLines(LineDiff.expect(before).delete(5..6).lines(), applied.document, redact = false)
        val note = (deleted("children.md", 12) as EditOutcome.Ready).edit
        val appliedNote = EditApplier.apply(before, note) as ApplyResult.Applied
        LineDiff.assertLines(LineDiff.expect(before).delete(12..13).lines(), appliedNote.document, redact = false)
        LineDiff.assertInverseRestores(before, note)
    }

    @Test
    fun deleteLastLineWithoutFinalNewline() {
        val before = fixtureDoc("no-final-newline.md")
        val edit = (deleted("no-final-newline.md", 3) as EditOutcome.Ready).edit
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        assertEquals("# 2026\n\n## 30.Nov.Lun\n", String(LosslessCodec.write(applied.document), Charsets.UTF_8))
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun deleteRejectsWhatIsNotAnEntry() {
        rejected(deleted("children.md", 10), RejectReason.NOT_AN_ENTRY) // MalformedEntry
        rejected(deleted("children.md", 2), RejectReason.NOT_AN_ENTRY) // heading
        rejected(deleted("children.md", 8), RejectReason.NOT_AN_ENTRY) // opaque
        rejected(deleted("children.md", -1), RejectReason.INDEX_OUT_OF_RANGE)
    }
}
