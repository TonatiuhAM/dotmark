package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.migrate.MigrationEdits
import dev.tonatiuham.dotmark.core.migrate.MigrationOutcome
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Migrate as one compound edit (spec 03 section 3.8.1 and 3.12.5, INS-05, D-01, D-02, D-04, SC-02). */
class MigrateTest {
    private val tomorrow = LocalDate.of(2026, 12, 2)

    private fun migrate(m: JournalModel, index: Int, date: LocalDate = tomorrow): MigrationOutcome =
        MigrationEdits.migrate(m, index, date)

    /**
     * Requires [outcome] to be Ready and its edit, applied to [before], to equal [before] with the lines of
     * [replaced] (index of `before` -> new text, eol kept) changed and [inserted] inserted at [at] (an index of
     * `before`, replacements do not shift indices). With [fixPreviousLastEol] the old last line also gets [eol]
     * (spec 03 section 3.10). The inverse must restore the original bytes (SC-02). Returns the document after.
     */
    private fun assertMigrated(
        before: Document,
        outcome: MigrationOutcome,
        replaced: Map<Int, String>,
        at: Int,
        inserted: List<String>,
        eol: String = "\n",
        lastEol: String? = null,
        fixPreviousLastEol: Boolean = false,
    ): Document {
        assertTrue("expected Ready but was $outcome", outcome is MigrationOutcome.Ready)
        val ready = outcome as MigrationOutcome.Ready
        assertEquals(false, ready.copyKept)
        val after = LineDiff.assertInverseRestores(before, ready.edit)
        val expectation = LineDiff.expect(before)
        for ((i, text) in replaced) expectation.replace(i, text)
        val expected = expectation.lines().toMutableList()
        if (fixPreviousLastEol) {
            val last = expected.last()
            expected[expected.size - 1] = RawLine(last.text, eol)
        }
        expected.addAll(
            at,
            inserted.mapIndexed { i, text -> RawLine(text, if (i == inserted.size - 1 && lastEol != null) lastEol else eol) },
        )
        LineDiff.assertLines(expected, after, redact = false)
        return after
    }

    // ---- Task 1 (tracer): 03 section 3.12.5 -------------------------------------------------------------------

    @Test
    fun specExample3125() {
        val text = lf(
            "TAGS: #bujo",
            "",
            "# 2026",
            "",
            heading(2026, 12, 1),
            "- [ ] Pagar luz",
            "",
            heading(2026, 11, 30),
            "- [ ] \$PSICO: Tarea 1 de psico",
            "\t- [ ] Subtarea de psico",
            "\t- [x] Subtarea hecha",
            "- [x] Comprar pan",
        )
        val m = modelOf(text)
        assertEquals("- [ ] \$PSICO: Tarea 1 de psico", m.document.lines[8].text)

        val after = assertMigrated(
            m.document,
            migrate(m, 8),
            replaced = mapOf(
                8 to "- [>] \$PSICO: Tarea 1 de psico",
                9 to "\t- [>] Subtarea de psico",
            ),
            at = 4,
            inserted = listOf(
                "## 02.Dic.Mie",
                "- [ ] \$PSICO: Tarea 1 de psico",
                "\t- [ ] Subtarea de psico",
                "",
            ),
        )
        val expectedText = lf(
            "TAGS: #bujo",
            "",
            "# 2026",
            "",
            "## 02.Dic.Mie",
            "- [ ] \$PSICO: Tarea 1 de psico",
            "\t- [ ] Subtarea de psico",
            "",
            "## 01.Dic.Mar",
            "- [ ] Pagar luz",
            "",
            "## 30.Nov.Lun",
            "- [>] \$PSICO: Tarea 1 de psico",
            "\t- [>] Subtarea de psico",
            "\t- [x] Subtarea hecha",
            "- [x] Comprar pan",
        )
        assertEquals(expectedText, String(LosslessCodec.write(after), Charsets.UTF_8))
    }
}
