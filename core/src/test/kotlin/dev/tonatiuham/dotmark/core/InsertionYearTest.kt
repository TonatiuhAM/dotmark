package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.assertInsertion
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import java.time.LocalDate
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** Insertion when the year, or the whole file, is missing (spec 03 section 3.8 step 4, INS-03, OQ3, OQ5). */
class InsertionYearTest {
    private val dec1 = LocalDate.of(2026, 12, 1)

    private fun create(m: JournalModel, date: LocalDate, text: String = "Pagar luz"): EditOutcome =
        Insertions.createEntry(m, date, NewEntryKind.TASK, text, emptyList())

    private val entry = "- [ ] Pagar luz"

    @Test
    fun newYearSpecExample() {
        val m = modelOf(lf("TAGS: #bujo", "", "# 2026", "", heading(2026, 11, 30), "- [ ] x"))
        val outcome = create(m, LocalDate.of(2027, 1, 1), "Primera tarea")
        val after = assertInsertion(
            m.document,
            outcome,
            at = 2,
            inserted = listOf("# 2027", "", heading(2027, 1, 1), "- [ ] Primera tarea", ""),
        )
        val expectedText = lf(
            "TAGS: #bujo", "", "# 2027", "", "## 01.Ene.Vie", "- [ ] Primera tarea", "", "# 2026", "",
            "## 30.Nov.Lun", "- [ ] x",
        )
        assertEquals(expectedText, String(LosslessCodec.write(after), Charsets.UTF_8))
    }

    @Test
    fun dec31ToJan1() {
        val m = modelOf(lf("# 2026", "", heading(2026, 12, 31), "- [ ] x"))
        assertInsertion(
            m.document,
            create(m, LocalDate.of(2027, 1, 1)),
            at = 0,
            inserted = listOf("# 2027", "", heading(2027, 1, 1), entry, ""),
        )
    }

    @Test
    fun yearBetweenTwoYears() {
        val m = modelOf(
            lf("# 2028", "", heading(2028, 1, 5), "- [ ] a", "", "# 2026", "", heading(2026, 3, 1), "- [ ] b"),
        )
        assertInsertion(
            m.document,
            create(m, LocalDate.of(2027, 3, 10)),
            at = 5,
            inserted = listOf("# 2027", "", heading(2027, 3, 10), entry, ""),
        )
    }

    @Test
    fun noYearHeadingGoesAtEnd() {
        val m = modelOf(lf("TAGS: #bujo"))
        val after = assertInsertion(
            m.document, create(m, dec1), at = 1, inserted = listOf("", "# 2026", "", heading(2026, 12, 1), entry),
        )
        val expectedText = lf("TAGS: #bujo", "", "# 2026", "", "## 01.Dic.Mar", "- [ ] Pagar luz")
        assertEquals(expectedText, String(LosslessCodec.write(after), Charsets.UTF_8))
    }

    @Test
    fun noOlderYearGoesAtEnd() {
        val m = modelOf(lf("# 2027", "", heading(2027, 1, 1), "- [ ] a"))
        assertInsertion(
            m.document, create(m, dec1), at = 4, inserted = listOf("", "# 2026", "", heading(2026, 12, 1), entry),
        )
    }

    @Test
    fun noOlderYearAtEndReusesTrailingBlanks() {
        val m = modelOf(lf("# 2027", "", heading(2027, 1, 1), "- [ ] a", "", ""))
        assertInsertion(
            m.document, create(m, dec1), at = 6, inserted = listOf("# 2026", "", heading(2026, 12, 1), entry),
        )
    }

    @Test
    fun duplicateYearHeadings() {
        val m = modelOf(
            lf(
                "# 2026", "", heading(2026, 11, 30), "- [ ] a", "", "# 2026", "", heading(2026, 11, 20), "- [ ] b",
            ),
        )
        assertInsertion(m.document, create(m, dec1), at = 2, inserted = listOf(heading(2026, 12, 1), entry, ""))
    }

    @Test
    fun emptyFile() {
        val m = modelOf("")
        val after = assertInsertion(
            m.document, create(m, dec1), at = 0, inserted = listOf("# 2026", "", heading(2026, 12, 1), entry),
        )
        assertArrayEquals(
            "# 2026\n\n## 01.Dic.Mar\n- [ ] Pagar luz\n".toByteArray(Charsets.UTF_8),
            LosslessCodec.write(after),
        )
    }

    @Test
    fun bomOnlyFile() {
        val m = modelOf("", bom = true)
        assertEquals(doc("", bom = true), m.document)
        val after = assertInsertion(
            m.document, create(m, dec1), at = 0, inserted = listOf("# 2026", "", heading(2026, 12, 1), entry),
        )
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        assertArrayEquals(
            bom + "# 2026\n\n## 01.Dic.Mar\n- [ ] Pagar luz\n".toByteArray(Charsets.UTF_8),
            LosslessCodec.write(after),
        )
    }
}
