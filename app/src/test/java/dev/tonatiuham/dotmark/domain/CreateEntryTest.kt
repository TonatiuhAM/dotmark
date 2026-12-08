package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.RepositoryState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

/** Spec 07 section 3: the line written by createEntry and createChild, byte for byte, through core. */
class CreateEntryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dec4 = LocalDate.of(2026, 12, 4)
    private val dec5 = LocalDate.of(2026, 12, 5)

    private class Harness(val fixture: UseCaseFixture, val clock: MutableClock) {
        val entries = EntryUseCases(fixture.repository, fixture.undo, clock)
    }

    private class MutableClock(var date: LocalDate) : Clock {
        override fun today(): LocalDate = date
    }

    private fun harness(lines: List<String>, today: LocalDate = dec4): Harness {
        val clock = MutableClock(today)
        return Harness(UseCaseFixture(folder, lines, today), clock)
    }

    private fun changedLines(before: ByteArray, after: ByteArray): Int {
        val diff = ByteDiff.diff(before, after)
        return maxOf(diff.removed.size, diff.added.size)
    }

    private fun fingerprint(h: Harness): String = (h.fixture.repository.state.value as RepositoryState.Loaded).fingerprint

    // ---- createEntry (CRE-01, CRE-03) -----------------------------------------------------------------------

    @Test
    fun aTaskWithATagIsAppendedUnderTodaysHeading() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] previa", "", "## 03.Dic.Jue", "- [ ] vieja"))
        val before = h.fixture.bytes()

        val result = h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, "llamar", listOf("psico"))

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(
            listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] previa", "- [ ] \$PSICO: llamar", "", "## 03.Dic.Jue", "- [ ] vieja"),
            h.fixture.textLines(),
        )
        assertEquals(1, changedLines(before, h.fixture.bytes()))
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun aNoteIsWrittenWithoutACheckbox() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] previa"))

        h.entries.createEntry(h.fixture.path, NewEntryKind.NOTE, "llamar", listOf("psico"))

        assertEquals(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] previa", "- \$PSICO: llamar"), h.fixture.textLines())
    }

    @Test
    fun aMissingDayHeadingIsCreatedInOrderUnderTheExistingYear() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 03.Dic.Jue", "- [ ] vieja"))
        val before = h.fixture.bytes()

        val result = h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, "nueva", emptyList())

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(
            listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] nueva", "", "## 03.Dic.Jue", "- [ ] vieja"),
            h.fixture.textLines(),
        )
        assertTrue(ByteDiff.diff(before, h.fixture.bytes()).removed.isEmpty())
    }

    @Test
    fun aMissingYearIsCreatedAboveTheOlderOne() = runBlocking {
        val h = harness(listOf("# 2025", "", "## 31.Dic.Mie", "- [ ] vieja"))
        val before = h.fixture.bytes()

        h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, "nueva", emptyList())

        assertEquals(
            listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] nueva", "", "# 2025", "", "## 31.Dic.Mie", "- [ ] vieja"),
            h.fixture.textLines(),
        )
        assertTrue(ByteDiff.diff(before, h.fixture.bytes()).removed.isEmpty())
    }

    @Test
    fun pastedLineBreaksBecomeSpacesAndASingleLine() = runBlocking {
        for (pasted in listOf("a\r\nb\nc", "a\rb\rc", "a\nb\nc", "a\r\nb\r\nc")) {
            val h = harness(listOf("# 2026", "", "## 04.Dic.Vie"))

            h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, pasted, emptyList())

            assertEquals(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] a b c"), h.fixture.textLines())
        }
    }

    @Test
    fun aLeadingNamePrefixBecomesAnUppercaseTag() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie"))

        h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, "\$casa: pagar", emptyList())

        assertEquals(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] \$CASA: pagar"), h.fixture.textLines())
    }

    @Test
    fun textThatLooksLikeStateSyntaxStaysAsText() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie"))

        h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, "[x] algo", emptyList())

        assertEquals(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] [x] algo"), h.fixture.textLines())
    }

    @Test
    fun accentsEnyeAndEmojiRoundTripInUtf8() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie"))

        h.entries.createEntry(h.fixture.path, NewEntryKind.NOTE, "ñandú café 😀", listOf("año"))

        // "año" is not a valid tag name (core accepts [A-Za-z0-9_] only): nothing is written.
        assertEquals(listOf("# 2026", "", "## 04.Dic.Vie"), h.fixture.textLines())

        h.entries.createEntry(h.fixture.path, NewEntryKind.NOTE, "ñandú café 😀", listOf("ANIO"))

        assertEquals(listOf("# 2026", "", "## 04.Dic.Vie", "- \$ANIO: ñandú café 😀"), h.fixture.textLines())
    }

    @Test
    fun blankTextIsRolledBackBeforeTheRepositoryIsTouched() = runBlocking {
        for (blank in listOf("", "   ", "\t \n \r\n")) {
            val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] previa"))
            val before = h.fixture.bytes()
            val printBefore = fingerprint(h)

            val result = h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, blank, listOf("psico"))

            assertEquals(UseCaseResult.RolledBack("EMPTY_TEXT"), result)
            assertArrayEquals(before, h.fixture.bytes())
            assertEquals(printBefore, fingerprint(h))
        }
    }

    @Test
    fun textThatIsOnlyATagPrefixIsRejectedByCoreAndWritesNothing() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie"))
        val before = h.fixture.bytes()

        val result = h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, "\$A: ", emptyList())

        assertEquals(UseCaseResult.RolledBack("Rejected"), result)
        assertArrayEquals(before, h.fixture.bytes())
    }

    @Test
    fun theDateIsReadWhenTheCallIsMadeNotWhenTheComposerOpened() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] previa"), today = dec4)
        // The composer was opened on Dec 4; the user confirms after midnight.
        h.clock.date = dec5

        h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, "tarde", emptyList())

        assertEquals(
            listOf("# 2026", "", "## 05.Dic.Sab", "- [ ] tarde", "", "## 04.Dic.Vie", "- [ ] previa"),
            h.fixture.textLines(),
        )
    }

    @Test
    fun createdEntriesDoNotPushUndo() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie"))

        h.entries.createEntry(h.fixture.path, NewEntryKind.TASK, "a", emptyList())
        h.entries.createEntry(h.fixture.path, NewEntryKind.NOTE, "b", emptyList())

        assertEquals(0, h.fixture.undo.size)
    }

    // ---- createChild (CRE-02) -------------------------------------------------------------------------------

    @Test
    fun aChildGoesAfterTheLastExistingChildOneUnitDeeper() = runBlocking {
        val h = harness(
            listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] padre", "\t- [ ] hija 1", "\t- [x] hija 2", "- [ ] otra"),
        )
        val before = h.fixture.bytes()
        val parent = h.fixture.index("- [ ] padre")

        val result = h.entries.createChild(h.fixture.model, parent, NewEntryKind.TASK, "hija 3", listOf("casa"))

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(
            listOf(
                "# 2026", "", "## 04.Dic.Vie", "- [ ] padre", "\t- [ ] hija 1", "\t- [x] hija 2",
                "\t- [ ] \$CASA: hija 3", "- [ ] otra",
            ),
            h.fixture.textLines(),
        )
        assertEquals(1, changedLines(before, h.fixture.bytes()))
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun aChildOfAParentWithoutChildrenGoesRightBelowIt() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] padre", "- [ ] otra"))

        h.entries.createChild(h.fixture.model, h.fixture.index("- [ ] padre"), NewEntryKind.NOTE, "nota", emptyList())

        assertEquals(
            listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] padre", "\t- nota", "- [ ] otra"),
            h.fixture.textLines(),
        )
    }

    @Test
    fun theChildIndentUsesTheFilesDominantUnitNotAHardCodedWidth() = runBlocking {
        val h = harness(
            listOf(
                "# 2026", "", "## 04.Dic.Vie", "- [ ] uno", "    - [ ] hija", "- [ ] dos", "    - [ ] hija 2",
                "- [ ] padre",
            ),
        )

        h.entries.createChild(h.fixture.model, h.fixture.index("- [ ] padre"), NewEntryKind.TASK, "nueva", emptyList())

        assertEquals("    - [ ] nueva", h.fixture.textLines().last())
    }

    @Test
    fun aParentThatIsNotFirstLevelIsRefusedBeforeAnyWrite() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] padre", "\t- [ ] hija"))
        val before = h.fixture.bytes()
        val printBefore = fingerprint(h)

        val result = h.entries.createChild(h.fixture.model, h.fixture.index("\t- [ ] hija"), NewEntryKind.TASK, "nieta", emptyList())

        assertEquals(UseCaseResult.RolledBack("NOT_FIRST_LEVEL"), result)
        assertArrayEquals(before, h.fixture.bytes())
        assertEquals(printBefore, fingerprint(h))
    }

    @Test
    fun aChildWithBlankTextIsRolledBackAsEmptyText() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] padre"))
        val before = h.fixture.bytes()

        val result = h.entries.createChild(h.fixture.model, h.fixture.index("- [ ] padre"), NewEntryKind.TASK, "  ", emptyList())

        assertEquals(UseCaseResult.RolledBack("EMPTY_TEXT"), result)
        assertArrayEquals(before, h.fixture.bytes())
    }

    @Test
    fun aChildTextIsNormalizedByCoreToo() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] padre"))

        h.entries.createChild(h.fixture.model, h.fixture.index("- [ ] padre"), NewEntryKind.TASK, "\$casa: a\r\nb", emptyList())

        assertEquals("\t- [ ] \$CASA: a b", h.fixture.textLines().last())
    }

    @Test
    fun aParentChangedOutsideTheAppDiscardsTheChildAndWritesNothing() = runBlocking {
        val h = harness(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] padre", "- [ ] otra"))
        val rendered = h.fixture.model
        val parent = h.fixture.index("- [ ] padre")
        h.fixture.externalRewrite(listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] padre cambiado", "- [ ] otra"))
        val before = h.fixture.bytes()

        val result = h.entries.createChild(rendered, parent, NewEntryKind.TASK, "hija", emptyList())

        assertTrue("was $result", result is UseCaseResult.Warn)
        assertArrayEquals(before, h.fixture.bytes())
    }
}
