package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.migrate.MigrationEdits
import dev.tonatiuham.dotmark.core.migrate.MigrationOutcome
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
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

    // ---- Task 2: hierarchy, indentation, targets, separators, rejections --------------------------------------

    /** `# 2026`, blank, today's heading and [body]: the original block starts at index 3. */
    private fun today(vararg body: String): String =
        lf("# 2026", "", heading(2026, 12, 1), *body)

    /** The block a missing 02.Dic heading adds above `## 01.Dic.Mar` (index 2), with the trailing blank. */
    private fun newDayBlock(vararg entries: String): List<String> =
        listOf(heading(2026, 12, 2)) + entries + listOf("")

    @Test
    fun pendingGrandchildUnderDoneIsMigratedAndRehung() {
        val m = modelOf(today("- [ ] padre", "\t- [x] hecha", "\t\t- [ ] nieta"))
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] padre", 5 to "\t\t- [>] nieta"),
            at = 2,
            inserted = newDayBlock("- [ ] padre", "\t- [ ] nieta"),
        )
    }

    @Test
    fun grandchildUnderDashCancelledIsMigratedAndRehung() {
        val m = modelOf(today("- [ ] padre", "\t- [-] cancelada", "\t\t- [ ] nieta"))
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] padre", 5 to "\t\t- [>] nieta"),
            at = 2,
            inserted = newDayBlock("- [ ] padre", "\t- [ ] nieta"),
        )
    }

    @Test
    fun grandchildUnderSlashCancelledIsMigratedAndRehung() {
        val m = modelOf(today("- [ ] padre", "\t- [/] cancelada", "\t\t- [ ] nieta"))
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] padre", 5 to "\t\t- [>] nieta"),
            at = 2,
            inserted = newDayBlock("- [ ] padre", "\t- [ ] nieta"),
        )
    }

    @Test
    fun unknownSubtaskMigrated() {
        val m = modelOf(today("- [ ] padre", "\t- [?] rara"))
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] padre", 4 to "\t- [>] rara"),
            at = 2,
            inserted = newDayBlock("- [ ] padre", "\t- [ ] rara"),
        )
    }

    @Test
    fun unknownStateWithSupplementaryCodePointMigrated() {
        val m = modelOf(today("- [😀] rara"))
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] rara"),
            at = 2,
            inserted = newDayBlock("- [ ] rara"),
        )
    }

    @Test
    fun notesOfCopiedBranchesAreCopiedAndOriginalNotesUntouched() {
        val m = modelOf(
            today(
                "- [ ] padre",
                "\t- nota",
                "\t\t- subnota",
                "\t- [ ] sub",
                "\t\t- nota de sub",
                "\t- [x] hecha",
                "\t\t- nota de hecha",
            ),
        )
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] padre", 6 to "\t- [>] sub"),
            at = 2,
            inserted = newDayBlock("- [ ] padre", "\t- nota", "\t\t- subnota", "\t- [ ] sub", "\t\t- nota de sub"),
        )
    }

    @Test
    fun subtaskAloneBecomesFirstLevelCopy() {
        val m = modelOf(today("- [ ] padre", "\t- [ ] sub", "\t\t- [ ] subsub"))
        assertMigrated(
            m.document,
            migrate(m, 4),
            replaced = mapOf(4 to "\t- [>] sub", 5 to "\t\t- [>] subsub"),
            at = 2,
            inserted = newDayBlock("- [ ] sub", "\t- [ ] subsub"),
        )
    }

    @Test
    fun fourSpaceBlockKeepsFourSpaces() {
        val m = modelOf(today("- [ ] otro", "\t- [ ] a", "\t- [ ] b", "", "- [ ] padre", "    - [ ] hijo"))
        assertMigrated(
            m.document,
            migrate(m, 7),
            replaced = mapOf(7 to "- [>] padre", 8 to "    - [>] hijo"),
            at = 2,
            inserted = newDayBlock("- [ ] padre", "    - [ ] hijo"),
        )
    }

    @Test
    fun opaqueAndMalformedInsideBlockNotCopied() {
        val m = modelOf(today("- [ ] padre", "==SECCION==", "\t- [ ] sub", " - [ ] mal"))
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] padre", 5 to "\t- [>] sub"),
            at = 2,
            inserted = newDayBlock("- [ ] padre", "\t- [ ] sub"),
        )
    }

    @Test
    fun lowercaseTagAccentsEmojiAndHighlightKept() {
        val raw = "\$psico: café ☕ ==resaltado==  "
        val m = modelOf(today("- [ ] $raw"))
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] $raw"),
            at = 2,
            inserted = newDayBlock("- [ ] $raw"),
        )
    }

    @Test
    fun noDescendantsIsOneStateChangeAndOneCopyLine() {
        val m = modelOf(
            lf("# 2026", "", heading(2026, 12, 2), "- [ ] mañana", "", heading(2026, 12, 1), "- [ ] tarea"),
        )
        val outcome = migrate(m, 6)
        assertEquals(2, (outcome as MigrationOutcome.Ready).edit.ops.size)
        assertMigrated(m.document, outcome, replaced = mapOf(6 to "- [>] tarea"), at = 4, inserted = listOf("- [ ] tarea"))
    }

    @Test
    fun newYearTargetCreatesYearBlockAboveTheOlderYear() {
        val m = modelOf(lf("TAGS: #bujo", "", "# 2026", "", heading(2026, 12, 31), "- [ ] a"))
        assertMigrated(
            m.document,
            migrate(m, 5, LocalDate.of(2027, 1, 1)),
            replaced = mapOf(5 to "- [>] a"),
            at = 2,
            inserted = listOf("# 2027", "", heading(2027, 1, 1), "- [ ] a", ""),
        )
    }

    @Test
    fun sameDayCopyGoesAfterTheLastNonBlankLineOfTheSection() {
        val m = modelOf(
            lf(
                "# 2026", "", heading(2026, 12, 2), "- [ ] a", "\t- [ ] b", "- [ ] otra", "",
                heading(2026, 12, 1), "- [ ] z",
            ),
        )
        assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] a", 4 to "\t- [>] b"),
            at = 6,
            inserted = listOf("- [ ] a", "\t- [ ] b"),
        )
    }

    @Test
    fun sameDayAtEndWithoutFinalNewlineKeepsItMissing() {
        val text = "# 2026\n\n" + heading(2026, 12, 2) + "\n- [ ] a"
        val m = modelOf(text)
        val after = assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] a"),
            at = 4,
            inserted = listOf("- [ ] a"),
            lastEol = "",
            fixPreviousLastEol = true,
        )
        assertEquals(
            "# 2026\n\n" + heading(2026, 12, 2) + "\n- [>] a\n- [ ] a",
            String(LosslessCodec.write(after), Charsets.UTF_8),
        )
    }

    @Test
    fun crlfFileGetsCrlfOnCopyLines() {
        val text = listOf("# 2026", "", heading(2026, 12, 1), "- [ ] a", "\t- [ ] b").joinToString("") { it + "\r\n" }
        val m = modelOf(text)
        val after = assertMigrated(
            m.document,
            migrate(m, 3),
            replaced = mapOf(3 to "- [>] a", 4 to "\t- [>] b"),
            at = 2,
            inserted = newDayBlock("- [ ] a", "\t- [ ] b"),
            eol = "\r\n",
        )
        assertTrue(after.lines.all { it.eol == "\r\n" })
    }

    @Test
    fun equalInputsGiveEqualEdits() {
        val m = modelOf(today("- [ ] padre", "\t- [ ] sub", "\t- nota"))
        assertEquals(migrate(m, 3), migrate(m, 3))
        assertEquals(migrate(m, 3), migrate(modelOf(today("- [ ] padre", "\t- [ ] sub", "\t- nota")), 3))
    }

    @Test
    fun lastLineEndingInLoneCrIsRejectedInLfFileAndNothingIsProduced() {
        val m = modelOf("# 2026\n\n" + heading(2026, 12, 2) + "\n- [ ] a\r")
        assertEquals(MigrationOutcome.Rejected(RejectReason.REPARSE_MISMATCH), migrate(m, 3))
    }

    @Test
    fun doneCancelledAndMigratedAreNotSupported() {
        val m = modelOf(today("- [x] hecha", "- [-] guion", "- [/] slash", "- [>] migrada"))
        for (i in 3..6) {
            assertEquals("line $i", MigrationOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED), migrate(m, i))
        }
    }

    @Test
    fun nonTasksAreNotATask() {
        val m = modelOf(today("- nota", " - [ ] mal", "==SECCION==", "texto libre"))
        assertTrue(m.kindAt(4) is LineKind.MalformedEntry)
        for (i in 0..6) {
            assertEquals("line $i", MigrationOutcome.Rejected(RejectReason.NOT_A_TASK), migrate(m, i))
        }
    }

    @Test
    fun badIndexIsOutOfRange() {
        val m = modelOf(today("- [ ] a"))
        assertEquals(MigrationOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE), migrate(m, -1))
        assertEquals(MigrationOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE), migrate(m, m.size))
    }
}
