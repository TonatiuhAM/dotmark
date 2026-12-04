package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.assertInsertion
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Child entries under a first-level parent (INS-04, D-09, Phase 2 D-18 and D-20, ADR-037, ADR-082). */
class ChildInsertionTest {
    private val h = heading(2026, 12, 1)

    private fun child(m: JournalModel, parent: Int, text: String = "nueva", kind: NewEntryKind = NewEntryKind.TASK, tags: List<String> = emptyList()): EditOutcome =
        Insertions.createChild(m, parent, kind, text, tags)

    private fun assertParent(after: Document, index: Int, parent: Int) {
        assertEquals(parent, JournalParser.parse(after).parentOf(index))
    }

    @Test
    fun childAfterLastDescendant() {
        val m = modelOf(
            lf("# 2026", "", h, "- [ ] padre", "\t- [ ] hija", "\t\t- nieta", "==SECCION==", "- [ ] otra"),
        )
        val after = assertInsertion(m.document, child(m, 3), at = 6, inserted = listOf("\t- [ ] nueva"))
        assertParent(after, 6, 3)
    }

    @Test
    fun childWithoutDescendants() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] padre", "- [ ] otra"))
        val after = assertInsertion(m.document, child(m, 3), at = 4, inserted = listOf("\t- [ ] nueva"))
        assertParent(after, 4, 3)
    }

    @Test
    fun childUsesFourSpacesWhenDominant() {
        val m = modelOf(
            lf("# 2026", "", h, "- [ ] p1", "    - [ ] h1", "- [ ] p2", "    - [ ] h2", "- [ ] p3", "\t- [ ] h3"),
        )
        assertTrue(m.kindAt(4) is LineKind.Task)
        val after = assertInsertion(m.document, child(m, 7), at = 9, inserted = listOf("    - [ ] nueva"))
        assertParent(after, 9, 7)
    }

    @Test
    fun childUsesTabWithoutIndentation() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] padre"))
        assertInsertion(m.document, child(m, 3), at = 4, inserted = listOf("\t- [ ] nueva"))
    }

    @Test
    fun childNoteUnderNote() {
        val m = modelOf(lf("# 2026", "", h, "- nota"))
        val outcome = child(m, 3, "hija de nota", NewEntryKind.NOTE, listOf("navidad"))
        val after = assertInsertion(m.document, outcome, at = 4, inserted = listOf("\t- \$NAVIDAD: hija de nota"))
        assertParent(after, 4, 3)
    }

    @Test
    fun childAtEndWithoutFinalNewline() {
        val m = modelOf("# 2026\n\n$h\n- [ ] padre")
        assertInsertion(
            m.document, child(m, 3), at = 4, inserted = listOf("\t- [ ] nueva"), lastEol = "",
            fixPreviousLastEol = true,
        )
    }

    @Test
    fun childOfSubtaskRejected() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] padre", "\t- [ ] hija"))
        assertEquals(EditOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED), child(m, 4))
    }

    @Test
    fun notEntryParentRejected() {
        val m = modelOf(lf("# 2026", "", h, "==SECCION==", " - [ ] mal indentada", "- [ ] padre"))
        assertTrue(m.kindAt(4) is LineKind.MalformedEntry)
        assertEquals(EditOutcome.Rejected(RejectReason.NOT_AN_ENTRY), child(m, 0))
        assertEquals(EditOutcome.Rejected(RejectReason.NOT_AN_ENTRY), child(m, 2))
        assertEquals(EditOutcome.Rejected(RejectReason.NOT_AN_ENTRY), child(m, 3))
        assertEquals(EditOutcome.Rejected(RejectReason.NOT_AN_ENTRY), child(m, 4))
    }

    @Test
    fun indexOutOfRangeRejected() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] padre"))
        assertEquals(EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE), child(m, -1))
        assertEquals(EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE), child(m, m.size))
    }

    @Test
    fun childTextRulesAreTheSameAsCreate() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] padre"))
        assertEquals(EditOutcome.Rejected(RejectReason.EMPTY_TEXT), child(m, 3, "  "))
        assertEquals(EditOutcome.Rejected(RejectReason.INVALID_TAG), child(m, 3, "x", tags = listOf("a-b")))
        assertEquals(EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH), child(m, 3, "[x] algo", NewEntryKind.NOTE))
        assertInsertion(m.document, child(m, 3, "uno\ndos"), at = 4, inserted = listOf("\t- [ ] uno dos"))
    }
}
