package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.AnchorMatch
import dev.tonatiuham.dotmark.core.action.Anchors
import dev.tonatiuham.dotmark.core.action.Region
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.projection.WidgetTaskRef
import dev.tonatiuham.dotmark.domain.projection.WidgetTasks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import kotlin.random.Random

/**
 * The reference a widget row carries to a tap (research Pattern 1, Pattern 2 step 5, Pitfall 2): taken when the widget was
 * drawn, it travels as one string, comes back as untrusted text (T-06-20), and re-finds its line on the file as it is now
 * only while that line, its identical lines and its subtasks are as drawn (spec 04 section 3.5, ADR-124..126; T-06-05).
 * Synthetic journals only, in a temp folder.
 */
class WidgetTaskRefTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val day1 = dayHeading(LocalDate.of(2026, 12, 1))
    private val day2 = dayHeading(LocalDate.of(2026, 12, 2))
    private val day3 = dayHeading(LocalDate.of(2026, 12, 3))

    private fun journal(vararg lines: String): List<String> = listOf("# 2026", "") + lines.toList()

    private fun fixture(vararg lines: String) = UseCaseFixture(folder, journal(*lines))

    /** The reference of the [nth] widget row with [text], drawn from the repository's model as the widget draws it. */
    private fun drawn(f: UseCaseFixture, text: String, nth: Int = 0): WidgetTaskRef {
        val content = WidgetTasks.contentOf(f.repository.state.value, showNotes = true, today = LocalDate.of(2026, 12, 2))
        assertTrue("expected the task rows, got $content", content is WidgetSnapshot.Tasks)
        return (content as WidgetSnapshot.Tasks).rows.filter { it.text == text }[nth].ref
    }

    /** The reference matched against the model the repository holds now (the file as it is at tap time). */
    private fun match(f: UseCaseFixture, ref: WidgetTaskRef): AnchorMatch = Anchors.find(f.model, ref.toLineAnchor())

    private fun assertFound(f: UseCaseFixture, ref: WidgetTaskRef, line: String, nth: Int = 0) {
        val index = f.model.document.lines.withIndex().filter { it.value.text == line }[nth].index
        assertEquals(AnchorMatch.Found(index), match(f, ref))
    }

    private fun assertMissing(f: UseCaseFixture, ref: WidgetTaskRef) {
        val m = match(f, ref)
        assertTrue("expected Missing, got $m", m is AnchorMatch.Missing)
    }

    // ---- the codec ----

    private val day = LocalDate.of(2026, 12, 2).toEpochDay()

    private val hostile = listOf(
        WidgetTaskRef("20424|0|café 🙂|0", day, null, 7, 0, 1, listOf("- [ ] café 🙂  ")),
        WidgetTaskRef("k|a:b|1", day, null, 12, 1, 3, listOf("- [ ] a | b : c\td  ", "\t- [ ] sub\r", "\t- [x] ")),
        WidgetTaskRef("20424|0|12345|0", day, null, 3, 0, 1, listOf("12345")),
        WidgetTaskRef("1:1", day, null, 4, 0, 1, listOf("- [ ] padre", "", "\t- [ ] 1:1|2:22")),
        WidgetTaskRef("year only", null, 2026, 1, 0, 2, listOf("- [ ] sin día")),
        WidgetTaskRef("", null, null, 0, 1, 2, listOf("- [ ] antes del año", "\t- hija")),
        WidgetTaskRef("before 1970", LocalDate.of(1969, 12, 31).toEpochDay(), null, 0, 0, 1, listOf("")),
    )

    @Test
    fun everyReferenceGoesThroughItsStringAndBack() {
        for (ref in hostile) {
            assertEquals(ref.key, ref, WidgetTaskRef.decode(ref.encode()))
        }
    }

    @Test
    fun theAnchorHasTheRegionTheDescendantsAndEveryField() {
        val withDate = hostile[1].toLineAnchor()
        assertEquals(Region(LocalDate.of(2026, 12, 2), null), withDate.region)
        assertTrue(withDate.withDescendants)
        assertEquals(12, withDate.index)
        assertEquals(1, withDate.ordinal)
        assertEquals(3, withDate.identicalCount)
        assertEquals(hostile[1].block, withDate.block)

        assertEquals(Region(null, 2026), hostile[4].toLineAnchor().region)
        assertEquals(Region(null, null), hostile[5].toLineAnchor().region)
    }

    @Test
    fun emptyTextAndGarbageDecodeToNothing() {
        for (text in listOf("", "garbage", ":", "1:", "1:1", "x:1", "-1:", "99999999999999999999:x", "1:11:k", "\u0000", "🙂")) {
            assertNull(text, WidgetTaskRef.decode(text))
        }
    }

    @Test
    fun everyTruncationDecodesToNothing() {
        for (ref in hostile) {
            val text = ref.encode()
            for (n in 0 until text.length) assertNull("${ref.key} cut at $n", WidgetTaskRef.decode(text.substring(0, n)))
        }
    }

    @Test
    fun aNegativeIndexAndImpossibleCountsDecodeToNothing() {
        val ref = hostile[1]
        for (bad in listOf(
            ref.copy(index = -1),
            ref.copy(ordinal = -1),
            ref.copy(ordinal = 3),
            ref.copy(identicalCount = 0),
            ref.copy(block = emptyList()),
            ref.copy(epochDay = LocalDate.MAX.toEpochDay() + 1),
        )) {
            assertNull("$bad", WidgetTaskRef.decode(bad.encode()))
        }
    }

    @Test
    fun anotherFormatVersionDecodesToNothing() {
        val text = hostile[0].encode()
        assertNotNull(WidgetTaskRef.decode(text))
        assertTrue(text.startsWith("1:1"))

        assertNull(WidgetTaskRef.decode("1:2" + text.removePrefix("1:1")))
        assertNull(WidgetTaskRef.decode("1:0" + text.removePrefix("1:1")))
        assertNull(WidgetTaskRef.decode("2:11" + text.removePrefix("1:1")))
    }

    @Test
    fun anyTextDecodesToNothingOrToTheReferenceThatEncodesToIt() {
        val random = Random(602)
        val alphabet = "0123456789:-|\t\r 🙂a[]x".let { s -> s.codePoints().toArray().map { String(Character.toChars(it)) } }
        repeat(4000) {
            val base = hostile[random.nextInt(hostile.size)].encode()
            val chars = StringBuilder(base)
            repeat(1 + random.nextInt(3)) {
                val at = random.nextInt(chars.length + 1)
                when (random.nextInt(3)) {
                    0 -> if (at < chars.length) chars.deleteCharAt(at)
                    1 -> chars.insert(at, alphabet[random.nextInt(alphabet.size)])
                    else -> if (at < chars.length) chars.setCharAt(at, alphabet[random.nextInt(alphabet.size)][0])
                }
            }
            val text = chars.toString()
            val decoded = WidgetTaskRef.decode(text)
            if (decoded != null) assertEquals(text, decoded.encode())
        }
        repeat(2000) {
            val text = String(CharArray(random.nextInt(40)) { alphabet[random.nextInt(alphabet.size)][0] })
            val decoded = WidgetTaskRef.decode(text)
            if (decoded != null) assertEquals(text, decoded.encode())
        }
    }

    // ---- matching the drawn reference against the file as it is at tap time ----

    @Test
    fun onAnUnchangedFileTheReferenceFindsItsLine() {
        val f = fixture(day2, "- [ ] a", "- [ ] b", "\t- [ ] sub de b")
        val ref = drawn(f, "b")

        assertFound(f, ref, "- [ ] b")
    }

    @Test
    fun linesAddedAboveDoNotLoseTheLine() {
        val f = fixture(day2, "- [ ] a", "- [ ] b", "\t- [ ] sub de b")
        val ref = drawn(f, "b")

        f.externalRewrite(journal(day3, "- [ ] nuevo día", day2, "- [ ] nueva", "- [ ] a", "- [ ] b", "\t- [ ] sub de b"))

        assertFound(f, ref, "- [ ] b")
        assertTrue(f.index("- [ ] b") > ref.index)
    }

    @Test
    fun throughItsStringTheReferenceStillFindsTheShiftedLine() {
        val f = fixture(day2, "- [ ] a", "- [ ] b")
        val ref = WidgetTaskRef.decode(drawn(f, "b").encode())
        assertNotNull("the tap's reference decodes", ref)

        f.externalRewrite(journal(day2, "- [ ] nueva", "- [ ] a", "- [ ] b"))

        assertFound(f, ref!!, "- [ ] b")
    }

    @Test
    fun anEditedTaskIsNotFound() {
        val f = fixture(day2, "- [ ] a", "- [ ] b")
        val ref = drawn(f, "b")

        f.externalRewrite(journal(day2, "- [ ] a", "- [ ] b editada"))

        assertMissing(f, ref)
    }

    @Test
    fun aDeletedTaskIsNotFound() {
        val f = fixture(day2, "- [ ] a", "- [ ] b")
        val ref = drawn(f, "b")

        f.externalRewrite(journal(day2, "- [ ] a"))

        assertMissing(f, ref)
    }

    @Test
    fun ofTwoIdenticalTasksTheOneDrawnIsFound() {
        val f = fixture(day2, "- [ ] igual", "- [ ] otra", "- [ ] igual")
        val ref = drawn(f, "igual", nth = 1)

        assertFound(f, ref, "- [ ] igual", nth = 1)
    }

    @Test
    fun aThirdIdenticalTaskTheSameDayLosesTheLine() {
        val f = fixture(day2, "- [ ] igual", "- [ ] otra", "- [ ] igual")
        val ref = drawn(f, "igual", nth = 1)

        f.externalRewrite(journal(day2, "- [ ] igual", "- [ ] otra", "- [ ] igual", "- [ ] igual"))

        assertMissing(f, ref)
    }

    @Test
    fun aSubtaskAddedRemovedOrTickedLosesTheParent() {
        val drawnFile = arrayOf(day2, "- [ ] padre", "\t- [ ] hija")
        val changes = listOf(
            journal(day2, "- [ ] padre", "\t- [ ] hija", "\t- [ ] otra hija"),
            journal(day2, "- [ ] padre"),
            journal(day2, "- [ ] padre", "\t- [x] hija"),
        )
        for (change in changes) {
            val f = fixture(*drawnFile)
            val ref = drawn(f, "padre")

            f.externalRewrite(change)

            assertMissing(f, ref)
        }
    }

    @Test
    fun aTaskMovedToAnotherDayIsNotFound() {
        val f = fixture(day2, "- [ ] a", "- [ ] b", day1, "- [ ] c")
        val ref = drawn(f, "b")

        f.externalRewrite(journal(day2, "- [ ] a", day1, "- [ ] b", "- [ ] c"))

        assertMissing(f, ref)
    }
}
