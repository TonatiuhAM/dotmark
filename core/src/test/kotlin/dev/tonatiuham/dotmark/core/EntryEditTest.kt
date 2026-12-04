package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.EntryEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Edit, convert note to task and delete with descendants (spec 03 section 3.11, EDIT-03, D-12 to D-16). */
class EntryEditTest {

    private fun model(name: String): JournalModel = JournalParser.parse(fixtureDoc(name))

    private fun ready(outcome: EditOutcome): Edit {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        return (outcome as EditOutcome.Ready).edit
    }

    private fun assertRejected(reason: RejectReason, outcome: EditOutcome) {
        assertEquals(EditOutcome.Rejected(reason), outcome)
    }

    /** Applies a Ready edit from [outcome] and checks only line [index] changed to [text] and the inverse restores. */
    private fun assertOnlyLineBecomes(m: JournalModel, index: Int, text: String, outcome: EditOutcome) {
        val edit = ready(outcome)
        assertEquals(1, edit.ops.size)
        val after = LineDiff.assertInverseRestores(m.document, edit)
        val expected = LineDiff.expect(m.document).replace(index, text).lines()
        LineDiff.assertLines(expected, after, redact = false)
    }

    // ---- Task 1 (tracer) ------------------------------------------------------------------------------------

    @Test
    fun editTaskKeepsStateAndSeparator() {
        val m = model("spec-example.md")
        val outcome = EntryEdits.editEntry(m, 8, "Comprar pan integral", emptyList())
        assertOnlyLineBecomes(m, 8, "- [x] Comprar pan integral", outcome)
        // LF separator kept.
        val after = LineDiff.assertInverseRestores(m.document, ready(outcome))
        assertEquals("\n", after.lines[8].eol)
    }

    @Test
    fun crlfEolKept() {
        val m = model("crlf.md")
        val outcome = EntryEdits.editEntry(m, 3, "uno editado", emptyList())
        val after = LineDiff.assertInverseRestores(m.document, ready(outcome))
        assertEquals(RawLine("- [ ] uno editado", "\r\n"), after.lines[3])
        val expected = LineDiff.expect(m.document).replace(3, "- [ ] uno editado").lines()
        LineDiff.assertLines(expected, after, redact = false)
    }

    // ---- Task 2: normalization, no-op, re-parse and other rejections ----------------------------------------

    private fun replacementText(outcome: EditOutcome): String =
        (ready(outcome).ops.single() as LineOp.ReplaceLine).replacement.text

    @Test
    fun tagsFromTheFieldAreWrittenUppercaseInOrder() {
        val m = model("spec-example.md")
        assertOnlyLineBecomes(
            m, 5, "- [ ] \$PSICO: \$URGENTE: Tarea 1",
            EntryEdits.editEntry(m, 5, "Tarea 1", listOf("psico", "urgente")),
        )
        assertOnlyLineBecomes(
            m, 12, "- \$NAVIDAD: Regalos",
            EntryEdits.editEntry(m, 12, "Regalos", listOf("NAVIDAD")),
        )
    }

    @Test
    fun indentationStringIsKeptVerbatim() {
        val m = model("spec-example.md")
        assertOnlyLineBecomes(m, 6, "\t- [ ] nuevo", EntryEdits.editEntry(m, 6, "nuevo", emptyList()))
        val tabs = model("tags.md")
        assertOnlyLineBecomes(
            tabs, 11, "\t\t- [ ] \$NIETA: otro",
            EntryEdits.editEntry(tabs, 11, "otro", listOf("NIETA")),
        )
        val spaces = model("indent-valid.md")
        assertOnlyLineBecomes(spaces, 7, "    - [ ] cambiada", EntryEdits.editEntry(spaces, 7, "cambiada", emptyList()))
        assertOnlyLineBecomes(spaces, 8, "        - cambiada", EntryEdits.editEntry(spaces, 8, "cambiada", emptyList()))
    }

    @Test
    fun unchangedTextAndTagsWriteNothing() {
        // Lowercase tag on file, same tag in the field or typed in the text: nothing to write (D-13).
        val tags = model("tags.md")
        assertEquals(EditOutcome.NoChange, EntryEdits.editEntry(tags, 5, "nota con tag en minusculas", listOf("NAVIDAD")))
        assertEquals(EditOutcome.NoChange, EntryEdits.editEntry(tags, 5, "nota con tag en minusculas", listOf("navidad")))
        assertEquals(EditOutcome.NoChange, EntryEdits.editEntry(tags, 5, "\$NAVIDAD: nota con tag en minusculas", emptyList()))
        // Two own tags in a different order are a real change.
        assertEquals(
            "- [ ] \$URGENTE: \$CASA: Pagar luz",
            replacementText(EntryEdits.editEntry(tags, 4, "Pagar luz", listOf("URGENTE", "CASA"))),
        )

        val spaces = model("trailing-spaces.md")
        assertEquals(EditOutcome.NoChange, EntryEdits.editEntry(spaces, 3, "con espacios finales", emptyList()))
        assertEquals(EditOutcome.NoChange, EntryEdits.editEntry(spaces, 4, "nota con espacio final", emptyList()))

        val empty = model("empty-task.md")
        assertEquals(EditOutcome.NoChange, EntryEdits.editEntry(empty, 4, "texto", emptyList()))
    }

    @Test
    fun realChangeNormalizesTheWholeLine() {
        val empty = model("empty-task.md")
        assertOnlyLineBecomes(empty, 4, "- [ ] otro", EntryEdits.editEntry(empty, 4, "otro", emptyList()))
        assertOnlyLineBecomes(empty, 3, "- [ ] algo", EntryEdits.editEntry(empty, 3, "algo", emptyList()))
        val tags = model("tags.md")
        assertOnlyLineBecomes(
            tags, 5, "- \$NAVIDAD: nuevo",
            EntryEdits.editEntry(tags, 5, "nuevo", listOf("navidad")),
        )
        val spaces = model("trailing-spaces.md")
        assertOnlyLineBecomes(spaces, 3, "- [ ] distinto", EntryEdits.editEntry(spaces, 3, "  distinto  ", emptyList()))
    }

    @Test
    fun stateCharIsKeptIncludingUnknownAndEmoji() {
        val m = model("states.md")
        assertOnlyLineBecomes(m, 9, "- [?] nuevo", EntryEdits.editEntry(m, 9, "nuevo", emptyList()))
        assertOnlyLineBecomes(m, 10, "- [🎉] nuevo", EntryEdits.editEntry(m, 10, "nuevo", emptyList()))
        assertOnlyLineBecomes(m, 6, "- [-] nuevo", EntryEdits.editEntry(m, 6, "nuevo", emptyList()))
        assertOnlyLineBecomes(m, 7, "- [/] nuevo", EntryEdits.editEntry(m, 7, "nuevo", emptyList()))
        assertOnlyLineBecomes(m, 8, "- [X] nuevo", EntryEdits.editEntry(m, 8, "nuevo", emptyList()))
    }

    @Test
    fun lineBreaksInTheNewTextNeverReachTheFile() {
        val m = model("spec-example.md")
        val edit = ready(EntryEdits.editEntry(m, 8, "uno\ndos\r\ntres", emptyList()))
        val after = LineDiff.assertInverseRestores(m.document, edit)
        assertEquals(m.document.lines.size, after.lines.size)
        assertEquals(RawLine("- [x] uno dos tres", "\n"), after.lines[8])
    }

    @Test
    fun noteWhoseNewTextWouldBecomeATaskIsRejectedButATaskKeepsIt() {
        val m = model("spec-example.md")
        assertRejected(RejectReason.REPARSE_MISMATCH, EntryEdits.editEntry(m, 10, "[x] algo", emptyList()))
        assertRejected(RejectReason.REPARSE_MISMATCH, EntryEdits.editEntry(m, 10, "[ ]", emptyList()))
        assertOnlyLineBecomes(m, 8, "- [x] [x] algo", EntryEdits.editEntry(m, 8, "[x] algo", emptyList()))
        // A rejection leaves the model's document as it was.
        assertEquals(fixtureDoc("spec-example.md"), m.document)
    }

    @Test
    fun emptyTextAndInvalidTagsAreRejected() {
        val m = model("spec-example.md")
        assertRejected(RejectReason.EMPTY_TEXT, EntryEdits.editEntry(m, 8, "", emptyList()))
        assertRejected(RejectReason.EMPTY_TEXT, EntryEdits.editEntry(m, 8, "  \n ", emptyList()))
        assertRejected(RejectReason.EMPTY_TEXT, EntryEdits.editEntry(m, 8, "\$A: \$B: ", emptyList()))
        assertRejected(RejectReason.INVALID_TAG, EntryEdits.editEntry(m, 8, "x", listOf("CAFÉ")))
        assertRejected(RejectReason.INVALID_TAG, EntryEdits.editEntry(m, 8, "x", listOf("A B")))
    }

    @Test
    fun onlyTasksAndNotesCanBeEdited() {
        val m = model("spec-example.md")
        assertRejected(RejectReason.NOT_AN_ENTRY, EntryEdits.editEntry(m, 13, "x", emptyList())) // MalformedEntry
        assertRejected(RejectReason.NOT_AN_ENTRY, EntryEdits.editEntry(m, 4, "x", emptyList())) // heading
        assertRejected(RejectReason.NOT_AN_ENTRY, EntryEdits.editEntry(m, 9, "x", emptyList())) // opaque
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, EntryEdits.editEntry(m, -1, "x", emptyList()))
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, EntryEdits.editEntry(m, m.size, "x", emptyList()))
    }
}
