package dev.tonatiuham.dotmark.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentsTest {
    @Test
    fun useOnEmptyListGivesOnlyThatPath() {
        assertEquals(listOf("a"), recentsAfterUse(emptyList(), "a"))
    }

    @Test
    fun usingTheTopPathAgainLeavesTheListUnchanged() {
        assertEquals(listOf("a"), recentsAfterUse(listOf("a"), "a"))
    }

    @Test
    fun usingAMiddlePathMovesItToTheTopWithoutDuplicating() {
        assertEquals(listOf("b", "a", "c"), recentsAfterUse(listOf("a", "b", "c"), "b"))
    }

    @Test
    fun aSixthPathDropsTheOldest() {
        assertEquals(
            listOf("f", "a", "b", "c", "d"),
            recentsAfterUse(listOf("a", "b", "c", "d", "e"), "f"),
        )
    }

    @Test
    fun usingTheOldestOfFiveMovesItToTheTopAndKeepsFive() {
        assertEquals(
            listOf("e", "a", "b", "c", "d"),
            recentsAfterUse(listOf("a", "b", "c", "d", "e"), "e"),
        )
    }

    @Test
    fun removeTakesOutOnlyThatPath() {
        assertEquals(listOf("a", "c"), recentsAfterRemove(listOf("a", "b", "c"), "b"))
    }

    @Test
    fun removingAnAbsentPathChangesNothing() {
        assertEquals(listOf("a", "b", "c"), recentsAfterRemove(listOf("a", "b", "c"), "z"))
    }

    @Test
    fun removeFromEmptyListGivesEmptyList() {
        assertEquals(emptyList<String>(), recentsAfterRemove(emptyList(), "a"))
    }

    @Test
    fun differentSpellingsOfThePathAreTwoEntries() {
        assertEquals(
            listOf("/x/./a.md", "/x/a.md"),
            recentsAfterUse(listOf("/x/a.md"), "/x/./a.md"),
        )
    }

    @Test
    fun maxRecentsIsFive() {
        assertEquals(5, MAX_RECENTS)
    }
}
