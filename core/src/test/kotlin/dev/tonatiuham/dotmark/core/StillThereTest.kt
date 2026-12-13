package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.action.Anchors
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Where the entry of a panel whose write was discarded is in the file now (ADR-257 (c), spec 04 section 3.5): only when
 * nothing else of its day changed, so a panel never goes over another line.
 */
class StillThereTest {
    private val day = heading(2026, 3, 10)
    private val otherDay = heading(2026, 3, 9)

    private val planned = modelOf(lf("# 2026", "", day, "- [ ] antes", "- [ ] idea", "- [ ] despues", "", otherDay, "- [ ] ayer"))

    private fun stillThere(vararg fresh: String): Int? = Anchors.stillThere(planned, 4, modelOf(lf(*fresh)))

    @Test
    fun itsLineChangedInPlaceAndNothingElseOfItsDayIsTheSameEntry() {
        assertEquals(4, stillThere("# 2026", "", day, "- [ ] antes", "- [ ] idea editada", "- [ ] despues", "", otherDay, "- [ ] ayer"))
    }

    @Test
    fun aLineUnchangedIsTheSameEntryToo() {
        assertEquals(4, stillThere("# 2026", "", day, "- [ ] antes", "- [ ] idea", "- [ ] despues", "", otherDay, "- [ ] ayer"))
    }

    @Test
    fun itsStateOrItsKindMayChangeAsLongAsItIsStillATaskOrANote() {
        assertEquals(4, stillThere("# 2026", "", day, "- [ ] antes", "- [x] idea", "- [ ] despues", "", otherDay, "- [ ] ayer"))
        assertEquals(4, stillThere("# 2026", "", day, "- [ ] antes", "- idea", "- [ ] despues", "", otherDay, "- [ ] ayer"))
    }

    @Test
    fun anotherDayThatChangedDoesNotMatterAndTheEntryIsFoundWhereItIsNow() {
        val newDay = heading(2026, 3, 11)
        assertEquals(
            7,
            stillThere("# 2026", "", newDay, "- [ ] hoy", "", day, "- [ ] antes", "- [ ] idea editada", "- [ ] despues", "", otherDay),
        )
    }

    @Test
    fun anyOtherLineOfItsDayThatChangedLeavesNoTellingWhichLineItIs() {
        assertNull("another line changed", stillThere("# 2026", "", day, "- [x] antes", "- [ ] idea editada", "- [ ] despues", "", otherDay, "- [ ] ayer"))
        assertNull("a line was added", stillThere("# 2026", "", day, "- [ ] antes", "- [ ] nueva", "- [ ] idea", "- [ ] despues", "", otherDay, "- [ ] ayer"))
    }

    @Test
    fun aLineTakenOutOfItsDayNeverMakesTheNextOneItsEntry() {
        // "idea" was taken out and "despues" moved up to its place: the day has one line less.
        assertNull(stillThere("# 2026", "", day, "- [ ] antes", "- [ ] despues", "", otherDay, "- [ ] ayer"))
    }

    @Test
    fun aLineThatIsNoLongerATaskOrANoteIsNotItsEntry() {
        assertNull("malformed", stillThere("# 2026", "", day, "- [ ] antes", " - [ ] idea", "- [ ] despues", "", otherDay, "- [ ] ayer"))
        assertNull("prose", stillThere("# 2026", "", day, "- [ ] antes", "idea", "- [ ] despues", "", otherDay, "- [ ] ayer"))
    }

    @Test
    fun aDayThatIsGoneHasNoEntry() {
        assertNull(stillThere("# 2026", "", otherDay, "- [ ] ayer"))
    }

    @Test
    fun anIndexOutsideThePlannedModelHasNoEntry() {
        assertNull(Anchors.stillThere(planned, 99, planned))
    }
}
