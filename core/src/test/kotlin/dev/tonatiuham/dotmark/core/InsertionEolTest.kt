package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.assertInsertion
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import dev.tonatiuham.dotmark.core.testsupport.readyEdit
import java.time.LocalDate
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Separators, final newline, BOM, text normalization and rejections of creation (03 section 3.10, OQ4, D-14). */
class InsertionEolTest {
    private val dec1 = LocalDate.of(2026, 12, 1)
    private val h = heading(2026, 12, 1)
    private val entry = "- [ ] Pagar luz"

    private fun create(m: JournalModel, text: String = "Pagar luz", kind: NewEntryKind = NewEntryKind.TASK, tags: List<String> = emptyList()): EditOutcome =
        Insertions.createEntry(m, dec1, kind, text, tags)

    private fun bytesOf(after: dev.tonatiuham.dotmark.core.model.Document): String =
        String(LosslessCodec.write(after), Charsets.UTF_8)

    // ---- Dominant separator (OQ4) -----------------------------------------------------------------------------

    @Test
    fun crlfFileUsesCrlf() {
        val m = modelOf("# 2026\r\n\r\n$h\r\n- [ ] a\r\n")
        assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry), eol = "\r\n")
    }

    @Test
    fun mixedTieUsesLf() {
        val m = modelOf("# 2026\r\n\r\n$h\n- [ ] a\n")
        assertEquals("\r\n", m.document.lines[0].eol)
        assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry), eol = "\n")
    }

    @Test
    fun mixedDominantCrlf() {
        val m = modelOf("# 2026\r\n\r\n$h\r\n- [ ] a\n")
        assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry), eol = "\r\n")
    }

    // ---- Missing final newline (03 section 3.10) --------------------------------------------------------------

    @Test
    fun noFinalNewlineAppendAtEnd() {
        val m = modelOf("# 2026\n\n$h\n- [ ] a")
        val outcome = create(m)
        val ops = readyEdit(outcome).ops
        assertEquals(
            listOf(
                LineOp.ReplaceLine(3, RawLine("- [ ] a", ""), RawLine("- [ ] a", "\n")),
                LineOp.InsertLines(4, listOf(RawLine(entry, ""))),
            ),
            ops,
        )
        val after = assertInsertion(
            m.document, outcome, at = 4, inserted = listOf(entry), lastEol = "", fixPreviousLastEol = true,
        )
        assertEquals("# 2026\n\n$h\n- [ ] a\n$entry", bytesOf(after))
    }

    @Test
    fun noFinalNewlineNewYearAtEnd() {
        val m = modelOf("TAGS: #bujo")
        val after = assertInsertion(
            m.document, create(m), at = 1, inserted = listOf("", "# 2026", "", h, entry),
            lastEol = "", fixPreviousLastEol = true,
        )
        assertEquals("TAGS: #bujo\n\n# 2026\n\n$h\n$entry", bytesOf(after))
    }

    @Test
    fun noFinalNewlineCrlfFileAddsCrlf() {
        val m = modelOf("# 2026\r\n\r\n$h\r\n- [ ] a")
        assertInsertion(
            m.document, create(m), at = 4, inserted = listOf(entry), eol = "\r\n", lastEol = "",
            fixPreviousLastEol = true,
        )
    }

    @Test
    fun lastLineEndingInLoneCrWithoutNewlineIsRejectedInLfFile() {
        // Adding LF after "a\r" would turn the CR into a CRLF and alter that line, so nothing is written.
        val m = modelOf("# 2026\n\n$h\n- [ ] a\r")
        assertEquals("- [ ] a\r", m.document.lines[3].text)
        assertEquals(EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH), create(m))
    }

    @Test
    fun bomPreserved() {
        val m = modelOf("# 2026\n\n$h\n- [ ] a\n", bom = true)
        val after = assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry))
        assertTrue(after.bom)
        val bytes = LosslessCodec.write(after)
        assertArrayEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()), bytes.copyOfRange(0, 3))
    }

    // ---- Text normalization, notes and D-14 rejections --------------------------------------------------------

    @Test
    fun textWithLineBreaksBecomesOneLine() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] a"))
        assertInsertion(m.document, create(m, "uno\ndos\r\ntres"), at = 4, inserted = listOf("- [ ] uno dos tres"))
    }

    @Test
    fun noteWithTag() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] a"))
        val outcome = create(m, "Comprar regalos", NewEntryKind.NOTE, listOf("navidad"))
        assertInsertion(m.document, outcome, at = 4, inserted = listOf("- \$NAVIDAD: Comprar regalos"))
    }

    @Test
    fun noteThatWouldParseAsTaskRejected() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] a"))
        assertEquals(
            EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH),
            create(m, "[x] algo", NewEntryKind.NOTE),
        )
        assertInsertion(m.document, create(m, "[x] algo"), at = 4, inserted = listOf("- [ ] [x] algo"))
    }

    @Test
    fun rejections() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] a"))
        assertEquals(EditOutcome.Rejected(RejectReason.EMPTY_TEXT), create(m, "  "))
        assertEquals(EditOutcome.Rejected(RejectReason.INVALID_TAG), create(m, "texto", tags = listOf("CAFÉ")))
    }

    @Test
    fun nonAsciiKept() {
        val m = modelOf(lf("# 2026", "", h, "- [ ] a"))
        val text = "Café ☕ ==resaltado==🎉"
        val after = assertInsertion(m.document, create(m, text), at = 4, inserted = listOf("- [ ] $text"))
        assertTrue(bytesOf(after).contains("- [ ] $text\n"))
    }
}
