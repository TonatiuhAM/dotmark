package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.assertInsertion
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Insertion under an existing or missing day (spec 03 section 3.8, INS-01, INS-02, D-10, OQ2, OQ3). */
class InsertionTest {
    private val dec1 = LocalDate.of(2026, 12, 1)
    private val entry = "- [ ] Pagar luz"

    private fun create(m: JournalModel, date: LocalDate = dec1): EditOutcome =
        Insertions.createEntry(m, date, NewEntryKind.TASK, "Pagar luz", emptyList())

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

    // ---- Task 2: existing day, section end and blank rules ----------------------------------------------------

    @Test
    fun blankLinesInsideSectionDoNotEndIt() {
        val m = modelOf(
            lf("# 2026", "", heading(2026, 12, 1), "- [ ] a", "", "- [ ] b", "", heading(2026, 11, 30), "- [ ] x"),
        )
        assertInsertion(m.document, create(m), at = 6, inserted = listOf(entry))
    }

    @Test
    fun firstOfDuplicateHeadings() {
        val m = modelOf(
            lf("# 2026", "", heading(2026, 12, 1), "- [ ] a", "", heading(2026, 12, 1), "- [ ] b"),
        )
        assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry))
    }

    @Test
    fun sectionEndsAtMalformedHeading() {
        val m = modelOf(lf("# 2026", "", heading(2026, 12, 1), "- [ ] a", "## 1.Dic.Mar", "- [ ] b"))
        assertTrue(m.kindAt(4) is LineKind.MalformedDayHeading)
        assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry))
    }

    @Test
    fun sectionEndsAtOpaqueHeading() {
        val m = modelOf(lf("# 2026", "", heading(2026, 12, 1), "- [ ] a", "## Notas", "- [ ] b"))
        assertEquals(LineKind.OpaqueLine, m.kindAt(4))
        assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry))
    }

    @Test
    fun whitespaceOnlyLineIsBlank() {
        val m = modelOf(lf("# 2026", "", heading(2026, 12, 1), "- [ ] a", " \t ", heading(2026, 11, 30), "- [ ] x"))
        assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry))
    }

    @Test
    fun sectionAtEndOfFileWithTrailingBlanks() {
        val m = modelOf(lf("# 2026", "", heading(2026, 12, 1), "- [ ] a", "", ""))
        assertInsertion(m.document, create(m), at = 4, inserted = listOf(entry))
    }

    // ---- Task 2: missing day (INS-02, D-10, OQ3) --------------------------------------------------------------

    @Test
    fun newDaySpecExample() {
        val m = modelOf(lf("TAGS: #bujo", "", "# 2026", "", heading(2026, 11, 30), "- [ ] x"))
        val after = assertInsertion(
            m.document, create(m), at = 4, inserted = listOf(heading(2026, 12, 1), entry, ""),
        )
        val expectedText = lf("TAGS: #bujo", "", "# 2026", "", "## 01.Dic.Mar", "- [ ] Pagar luz", "", "## 30.Nov.Lun", "- [ ] x")
        assertEquals(expectedText, String(LosslessCodec.write(after), Charsets.UTF_8))
    }

    @Test
    fun newDayNoBlankAboveAddsLeadBlank() {
        val m = modelOf(lf("# 2026", heading(2026, 11, 30), "- [ ] x"))
        assertInsertion(m.document, create(m), at = 1, inserted = listOf("", heading(2026, 12, 1), entry, ""))
    }

    @Test
    fun newDayTwoBlanksAbove() {
        val m = modelOf(lf("# 2026", "", "", heading(2026, 11, 30), "- [ ] x"))
        assertInsertion(m.document, create(m), at = 3, inserted = listOf(heading(2026, 12, 1), entry, ""))
    }

    @Test
    fun newDayOlderThanAllDaysOfItsYear() {
        val m = modelOf(lf("# 2026", "", heading(2026, 11, 30), "- [ ] x", "", "# 2025", "", heading(2025, 12, 31), "- [ ] y"))
        val d = LocalDate.of(2026, 11, 20)
        assertInsertion(m.document, create(m, d), at = 5, inserted = listOf(heading(2026, 11, 20), entry, ""))
    }

    @Test
    fun newDaySkipsMalformedForOrdering() {
        val m = modelOf(
            lf(
                "# 2026", "", heading(2026, 12, 2), "- [ ] a", "", "## 1.Dic.Mar", "- [ ] m", "",
                heading(2026, 11, 30), "- [ ] b",
            ),
        )
        assertInsertion(m.document, create(m), at = 8, inserted = listOf(heading(2026, 12, 1), entry, ""))
    }

    @Test
    fun newDayYearWithoutDays() {
        val m = modelOf(lf("# 2026"))
        assertInsertion(m.document, create(m), at = 1, inserted = listOf("", heading(2026, 12, 1), entry))
    }

    @Test
    fun newDayAtEndOfFileReusesTrailingBlank() {
        val m = modelOf(lf("# 2026", "", heading(2026, 12, 2), "- [ ] a", ""))
        assertInsertion(m.document, create(m), at = 5, inserted = listOf(heading(2026, 12, 1), entry))
    }

    @Test
    fun malformedHeadingWithDsDateIsNeitherSectionNorAnchor() {
        // FLAGGED ASSUMPTION (03-10 review): a MalformedDayHeading carrying D's readable date is not D's section
        // and not an ordering anchor; the correct heading goes by D-10 and the malformed one stays untouched.
        val m = modelOf(lf("# 2026", "", "## 1.Dic.Mar", "- [ ] m", "", heading(2026, 11, 30), "- [ ] x"))
        assertTrue(m.kindAt(2) is LineKind.MalformedDayHeading)
        assertInsertion(m.document, create(m), at = 5, inserted = listOf(heading(2026, 12, 1), entry, ""))
    }

    @Test
    fun repeatedCallsOnTheSameModelReturnEqualEdits() {
        val m = modelOf(lf("# 2026", "", heading(2026, 11, 30), "- [ ] x"))
        assertEquals(create(m), create(m))
    }
}
