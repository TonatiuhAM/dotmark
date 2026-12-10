package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.EntryEdits
import org.junit.Assert.assertArrayEquals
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

    // ---- Task 3: convert note to task and delete with descendants -------------------------------------------

    @Test
    fun convertNoteInsertsOnlyTheCheckbox() {
        val spec = model("spec-example.md")
        assertOnlyLineBecomes(
            spec, 12, "- [ ] \$NAVIDAD: Posibles regalos son...",
            EntryEdits.convertNoteToTask(spec, 12),
        )
        val children = model("children.md")
        assertOnlyLineBecomes(children, 7, "\t- [ ] nota hija", EntryEdits.convertNoteToTask(children, 7))
        // The converted note's own child line stays untouched.
        assertOnlyLineBecomes(children, 12, "- [ ] nota padre", EntryEdits.convertNoteToTask(children, 12))
    }

    @Test
    fun convertNoteKeepsEolAndEmptyText() {
        val empty = model("empty-task.md")
        assertOnlyLineBecomes(empty, 6, "- [ ] ", EntryEdits.convertNoteToTask(empty, 6))
        val crlf = fixtureDoc("crlf.md")
        val withNote = Document(
            crlf.bom,
            crlf.lines + RawLine("- una nota", "\r\n"),
        )
        val m = JournalParser.parse(withNote)
        val after = LineDiff.assertInverseRestores(m.document, ready(EntryEdits.convertNoteToTask(m, withNote.lines.size - 1)))
        assertEquals(RawLine("- [ ] una nota", "\r\n"), after.lines.last())
    }

    @Test
    fun convertRejectsEverythingButANote() {
        val spec = model("spec-example.md")
        assertRejected(RejectReason.NOT_A_NOTE, EntryEdits.convertNoteToTask(spec, 5)) // task
        assertRejected(RejectReason.NOT_A_NOTE, EntryEdits.convertNoteToTask(spec, 13)) // MalformedEntry
        assertRejected(RejectReason.NOT_A_NOTE, EntryEdits.convertNoteToTask(spec, 4)) // heading
        assertRejected(RejectReason.NOT_A_NOTE, EntryEdits.convertNoteToTask(spec, 9)) // opaque
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, EntryEdits.convertNoteToTask(spec, -1))
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, EntryEdits.convertNoteToTask(spec, spec.size))
        val invalid = model("indent-invalid.md")
        assertRejected(RejectReason.NOT_A_NOTE, EntryEdits.convertNoteToTask(invalid, 5))
    }

    // ---- Convert a pending task to a note (ADR-240) ----------------------------------------------------------

    private fun parsed(bytes: ByteArray): JournalModel =
        JournalParser.parse((LosslessCodec.read(bytes) as ParseResult.Ok).document)

    private fun journal(vararg entries: String): JournalModel =
        parsed((listOf("# 2026", "", "## 30.Nov.Lun") + entries).joinToString("\n", postfix = "\n").toByteArray())

    /**
     * [old] becomes [new] with [convert], byte for byte, wherever it is: among other lines (LF, CRLF and with a BOM) and as
     * the last line with no final newline. The inverse restores every byte.
     */
    private fun assertConverts(old: String, new: String, convert: (JournalModel, Int) -> EditOutcome) {
        for (eol in listOf("\n", "\r\n")) for (bom in listOf("", "\uFEFF")) for (tail in listOf("${eol}suelta$eol- [ ] despues$eol", "")) {
            fun file(line: String) = (bom + listOf("# 2026", "", "## 30.Nov.Lun", "- [x] antes", line).joinToString(eol) + tail).toByteArray()
            val m = parsed(file(old))
            val after = LineDiff.assertInverseRestores(m.document, ready(convert(m, 4)))
            assertArrayEquals("[$old] with eol ${eol.length}, bom ${bom.length}, tail ${tail.length}", file(new), LosslessCodec.write(after))
        }
    }

    @Test
    fun aPendingTaskBecomesANoteAndOnlyItsCheckboxGoes() {
        val cases = mapOf(
            "- [ ] idea" to "- idea",
            "\t- [ ] hija" to "\t- hija",
            "\t\t- [ ] nieta" to "\t\t- nieta",
            "    - [ ] cuatro espacios" to "    - cuatro espacios",
            "- [ ] \$CASA: \$OTRA: idea" to "- \$CASA: \$OTRA: idea",
            "- [ ] \$casa:  idea" to "- \$casa:  idea",
            "- [ ] con espacios  \t" to "- con espacios  \t",
            "- [ ] ñandú ==x== 😀" to "- ñandú ==x== 😀",
            // The space after the checkbox is optional, and only one goes.
            "- [ ]pegada" to "- pegada",
            "- [ ]  dos" to "-  dos",
            // With no text it is an empty note, as the scanner reads it.
            "- [ ] " to "- ",
            "- [ ]" to "- ",
        )
        for ((task, note) in cases) assertConverts(task, note, EntryEdits::convertTaskToNote)
    }

    @Test
    fun convertTaskLeavesItsChildrenAndTheLinesAmongThem() {
        val m = journal("- [ ] \$CASA: padre", "\t- [ ] hija", "suelta", " - [ ] mal", "\t- nota", "\t\t- [x] nieta", "- [ ] otra")
        assertOnlyLineBecomes(m, 3, "- \$CASA: padre", EntryEdits.convertTaskToNote(m, 3))
        assertOnlyLineBecomes(m, 4, "\t- hija", EntryEdits.convertTaskToNote(m, 4))
    }

    @Test
    fun onlyAPendingTaskConvertsToANote() {
        val m = journal("- [x] a", "- [X] a", "- [>] a", "- [-] a", "- [/] a", "- [?] a", "- [🎉] a", "- nota", " - [ ] mal", "suelta")
        for (i in 3..9) assertRejected(RejectReason.TRANSITION_NOT_SUPPORTED, EntryEdits.convertTaskToNote(m, i))
        for (i in listOf(10, 11, 12, 2, 1)) assertRejected(RejectReason.NOT_A_TASK, EntryEdits.convertTaskToNote(m, i))
        for (i in listOf(-1, m.size)) assertRejected(RejectReason.INDEX_OUT_OF_RANGE, EntryEdits.convertTaskToNote(m, i))
    }

    @Test
    fun aTaskThatWouldReadAsAnotherTaskIsNotConverted() {
        val m = journal("- [ ] [x] algo", "- [ ] [ ] algo", "- [ ][>]algo", "\t- [ ] [?] algo", "- [ ] [ ]")
        for (i in 3..7) assertRejected(RejectReason.REPARSE_MISMATCH, EntryEdits.convertTaskToNote(m, i))
    }

    // ---- Both conversions with the text and tags of the panel (ADR-240) --------------------------------------

    private fun toNote(text: String, vararg tags: String): (JournalModel, Int) -> EditOutcome =
        { m, i -> EntryEdits.convertTaskToNote(m, i, text, tags.toList()) }

    private fun toTask(text: String, vararg tags: String): (JournalModel, Int) -> EditOutcome =
        { m, i -> EntryEdits.convertNoteToTask(m, i, text, tags.toList()) }

    @Test
    fun convertingWithTheTextAndTagsTheEntryHasMovesOnlyTheCheckbox() {
        // Not in normalized form: a lower-case tag, a space too many and others at the end.
        for (text in listOf(" idea  ", "idea", "\t idea ")) {
            assertConverts("- [ ] \$casa:  idea  ", "- \$casa:  idea  ", toNote(text, "CASA"))
            assertConverts("- \$casa:  idea  ", "- [ ] \$casa:  idea  ", toTask(text, "CASA"))
        }
        assertConverts("\t- [ ]\$casa: idea", "\t- \$casa: idea", toNote("idea", "casa"))
        assertConverts("\t- \$casa: idea", "\t- [ ] \$casa: idea", toTask("\$Casa: idea"))
        assertConverts("- [ ] \$A: \$A: idea", "- \$A: \$A: idea", toNote("idea", "A"))
        assertConverts("- \$A: \$A: idea", "- [ ] \$A: \$A: idea", toTask("idea", "A"))
        // Its own text, which an edit would read as one more tag.
        assertConverts("- [ ] \$A:  \$B: idea", "- \$A:  \$B: idea", toNote(" \$B: idea", "A"))
        assertConverts("- \$A:  \$B: idea", "- [ ] \$A:  \$B: idea", toTask(" \$B: idea", "A"))
    }

    @Test
    fun convertingWithOtherTextOrTagsWritesTheNormalizedLineOfTheOtherKind() {
        assertConverts("\t- [ ]\$casa:  vieja ", "\t- \$CASA: nueva", toNote(" nueva ", "casa"))
        assertConverts("\t- \$casa:  vieja ", "\t- [ ] \$CASA: nueva", toTask(" nueva ", "casa"))
        assertConverts("- [ ] \$casa:  idea", "- \$CASA: \$OTRA: idea", toNote("idea", "casa", "otra"))
        assertConverts("- \$casa:  idea", "- [ ] idea", toTask("idea"))
        assertConverts("    - [ ] idea", "    - \$A: \$B: otra", toNote("\$b: otra", "a"))
        assertConverts("    - idea", "    - [ ] \$A: \$B: otra", toTask("\$b: otra", "a"))
        // The order of the tags is a change, as in an edit.
        assertConverts("- [ ] \$A: \$B: idea", "- \$B: \$A: idea", toNote("idea", "B", "A"))
        // Line breaks never reach the file.
        assertConverts("- [ ] idea", "- uno dos tres", toNote("uno\ndos\r\ntres"))
        assertConverts("- idea", "- [ ] uno dos tres", toTask("uno\ndos\rtres"))
        // What would read as a task as a note is just text in a task.
        assertConverts("- idea", "- [ ] [x] algo", toTask("[x] algo"))
    }

    @Test
    fun aConversionThatWouldReadAsSomethingElseIsRefused() {
        val m = journal("- [ ] idea", "\t- [ ] hija")
        for (i in 3..4) for (text in listOf("[x] algo", "[ ] algo", "[>]algo", "[ ]", "[🎉] algo")) {
            assertRejected(RejectReason.REPARSE_MISMATCH, EntryEdits.convertTaskToNote(m, i, text, emptyList()))
        }
    }

    @Test
    fun aConversionWithBlankTextOrAnInvalidTagIsRefused() {
        val m = journal("- [ ] idea", "- idea", "- [ ] ", "- ")
        fun check(i: Int, convert: (Int, String, List<String>) -> EditOutcome) {
            for (text in listOf("", " \n ", "\$A: \$B: ")) assertRejected(RejectReason.EMPTY_TEXT, convert(i, text, emptyList()))
            for (tag in listOf("CAFÉ", "A B", "")) assertRejected(RejectReason.INVALID_TAG, convert(i, "idea", listOf(tag)))
            // An entry with no text of its own is no exception.
            assertRejected(RejectReason.EMPTY_TEXT, convert(i + 2, "", emptyList()))
        }
        check(3) { i, text, tags -> EntryEdits.convertTaskToNote(m, i, text, tags) }
        check(4) { i, text, tags -> EntryEdits.convertNoteToTask(m, i, text, tags) }
    }

    @Test
    fun aConversionWithTextIsRefusedForTheSameEntriesAsWithout() {
        val m = journal("- [x] a", "- [?] a", "- nota", " - [ ] mal", "suelta", "- [ ] a")
        val tags = listOf("A")
        for (i in 3..4) assertRejected(RejectReason.TRANSITION_NOT_SUPPORTED, EntryEdits.convertTaskToNote(m, i, "otra", tags))
        for (i in 5..7) assertRejected(RejectReason.NOT_A_TASK, EntryEdits.convertTaskToNote(m, i, "otra", tags))
        for (i in listOf(3, 4, 6, 7, 8)) assertRejected(RejectReason.NOT_A_NOTE, EntryEdits.convertNoteToTask(m, i, "otra", tags))
    }

    @Test
    fun deleteRemovesDescendantsAcrossOpaqueAndMalformedLines() {
        val m = model("children.md")
        val edit = ready(EntryEdits.deleteEntry(m, 3))
        // One DeleteLines per run, descending: 11, then 9, then 3..7.
        assertEquals(listOf(11, 9, 3), edit.ops.map { it.index })
        assertEquals(listOf(1, 1, 5), edit.ops.map { (it as LineOp.DeleteLines).expected.size })

        val after = LineDiff.assertInverseRestores(m.document, edit)
        val expected = LineDiff.expect(m.document).delete(3..7).delete(9..9).delete(11..11).lines()
        LineDiff.assertLines(expected, after, redact = false)
        // The remaining lines are the originals 0, 1, 2, 8, 10, 12, 13, 14, 15, 16.
        assertEquals(
            listOf(0, 1, 2, 8, 10, 12, 13, 14, 15, 16).map { m.document.lines[it] },
            after.lines,
        )
        // Section marker and malformed line stay.
        assertEquals("==SECCION==", after.lines[3].text)
        assertEquals(" - [ ] mal indentada", after.lines[4].text)
    }

    @Test
    fun deleteNeverTouchesSiblingsOrLowerLevelEntries() {
        val m = model("children.md")
        // A child with no children: only its own line; the next sibling (5) stays.
        val child = LineDiff.assertInverseRestores(m.document, ready(EntryEdits.deleteEntry(m, 4)))
        LineDiff.assertLines(LineDiff.expect(m.document).delete(4..4).lines(), child, redact = false)
        assertEquals(m.document.lines[5], child.lines[4])

        // A grandchild: only itself.
        val grand = LineDiff.assertInverseRestores(m.document, ready(EntryEdits.deleteEntry(m, 6)))
        LineDiff.assertLines(LineDiff.expect(m.document).delete(6..6).lines(), grand, redact = false)

        // The second parent takes its subnote with it and nothing after.
        val parent2 = ready(EntryEdits.deleteEntry(m, 12))
        assertEquals(1, parent2.ops.size)
        val after = LineDiff.assertInverseRestores(m.document, parent2)
        LineDiff.assertLines(LineDiff.expect(m.document).delete(12..13).lines(), after, redact = false)
        // The heading that follows and its entry stay.
        assertEquals("## 30.Nov.Lun", after.lines[13].text)

        // Entry under the last heading, last line of the file without descendants.
        val last = LineDiff.assertInverseRestores(m.document, ready(EntryEdits.deleteEntry(m, 16)))
        LineDiff.assertLines(LineDiff.expect(m.document).delete(16..16).lines(), last, redact = false)
    }

    @Test
    fun deleteLastLineWithoutFinalNewlineRemovesOnlyItsBytes() {
        val m = model("no-final-newline.md")
        val edit = ready(EntryEdits.deleteEntry(m, 3))
        val after = LineDiff.assertInverseRestores(m.document, edit)
        assertEquals("# 2026\n\n## 30.Nov.Lun\n", String(LosslessCodec.write(after), Charsets.UTF_8))
        assertEquals(RawLine("- [ ] sin salto final", ""), (edit.ops.single() as LineOp.DeleteLines).expected.single())
        // The inverse gives back the unterminated file byte for byte.
        val restored = EditApplier.apply(after, edit.inverse()) as ApplyResult.Applied
        assertArrayEquals(LosslessCodec.write(m.document), LosslessCodec.write(restored.document))
    }

    @Test
    fun deleteRejectsNonEntriesAndBadIndices() {
        val children = model("children.md")
        assertRejected(RejectReason.NOT_AN_ENTRY, EntryEdits.deleteEntry(children, 10)) // MalformedEntry
        assertRejected(RejectReason.NOT_AN_ENTRY, EntryEdits.deleteEntry(children, 2)) // heading
        assertRejected(RejectReason.NOT_AN_ENTRY, EntryEdits.deleteEntry(children, 8)) // opaque
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, EntryEdits.deleteEntry(children, -1))
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, EntryEdits.deleteEntry(children, children.size))
    }

    @Test
    fun staleDeleteIsRejectedByTheApplierAndLeavesTheDocument() {
        val m = model("children.md")
        val edit = ready(EntryEdits.deleteEntry(m, 3))
        val first = EditApplier.apply(m.document, edit) as ApplyResult.Applied
        // Applying the same edit to the already edited document no longer matches.
        val again = EditApplier.apply(first.document, edit)
        assertTrue(again is ApplyResult.Rejected)
    }
}
