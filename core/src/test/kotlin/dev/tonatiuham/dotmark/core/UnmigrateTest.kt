package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.migrate.MigrationEdits
import dev.tonatiuham.dotmark.core.migrate.MigrationOutcome
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Un-migrate as one compound edit (spec 06 section 3.2, spec 03 section 3.9.1, INS-05, D-03, ADR-087, SC-02). */
class UnmigrateTest {
    private val tomorrow = LocalDate.of(2026, 12, 2)

    private fun text(document: dev.tonatiuham.dotmark.core.model.Document): String =
        String(LosslessCodec.write(document), Charsets.UTF_8)

    // ---- Task 1 (tracer): 03 section 3.12.5 reversed ----------------------------------------------------------

    @Test
    fun specExampleReversed() {
        val before = lf(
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
        val original = modelOf(before)
        val migrated = MigrationEdits.migrate(original, 8, tomorrow)
        assertTrue("expected Ready but was $migrated", migrated is MigrationOutcome.Ready)
        val afterMigrate = LineDiff.assertInverseRestores(original.document, (migrated as MigrationOutcome.Ready).edit)
        val m = modelOf(text(afterMigrate))
        // The original now sits below the created heading, copy and blank (4 lines inserted at index 4).
        assertEquals("- [>] \$PSICO: Tarea 1 de psico", m.document.lines[12].text)

        val outcome = MigrationEdits.unmigrate(m, 12)
        assertTrue("expected Ready but was $outcome", outcome is MigrationOutcome.Ready)
        outcome as MigrationOutcome.Ready
        assertEquals(false, outcome.copyKept)
        val after = LineDiff.assertInverseRestores(m.document, outcome.edit)

        // Only the copy lines are deleted: the heading migrate created and its trailing blank stay (03 section 3.1).
        val expected = lf(
            "TAGS: #bujo",
            "",
            "# 2026",
            "",
            heading(2026, 12, 2),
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
        assertEquals(expected, text(after))
    }
}
