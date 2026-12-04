package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.assertInsertion
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** Insertion under an existing or missing day (spec 03 section 3.8, INS-01, INS-02, D-10, OQ2, OQ3). */
class InsertionTest {
    private val dec1 = LocalDate.of(2026, 12, 1)

    // ---- Task 1 (tracer): 03 section 3.12.4 -------------------------------------------------------------------

    @Test
    fun existingDaySpecExample() {
        val text = lf(
            "# 2026",
            "",
            heading(2026, 12, 1),
            "- [ ] Pagar luz",
            "",
            heading(2026, 11, 30),
            "- [ ] \$PSICO: Tarea 1 de psico",
        )
        val m = modelOf(text)
        assertEquals("## 01.Dic.Mar", m.document.lines[2].text)

        val outcome = Insertions.createEntry(m, dec1, NewEntryKind.TASK, "Llamar al dentista", listOf("salud", "urgente"))

        val after = assertInsertion(m.document, outcome, at = 4, inserted = listOf("- [ ] \$SALUD: \$URGENTE: Llamar al dentista"))
        val expectedText = lf(
            "# 2026",
            "",
            "## 01.Dic.Mar",
            "- [ ] Pagar luz",
            "- [ ] \$SALUD: \$URGENTE: Llamar al dentista",
            "",
            "## 30.Nov.Lun",
            "- [ ] \$PSICO: Tarea 1 de psico",
        )
        assertEquals(expectedText, String(LosslessCodec.write(after), Charsets.UTF_8))
    }
}
