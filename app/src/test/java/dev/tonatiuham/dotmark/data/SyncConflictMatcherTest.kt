package dev.tonatiuham.dotmark.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncConflictMatcherTest {

    private val active = "bujo.md"

    private fun matches(candidate: String, activeName: String = active) =
        SyncConflictMatcher.matches(activeName, candidate)

    @Test
    fun acceptsSyncthingConflictNameWithDeviceId() {
        assertTrue(matches("bujo.sync-conflict-20261204-101530-ABCDEFG.md"))
    }

    @Test
    fun acceptsOlderConflictNameWithoutDeviceId() {
        assertTrue(matches("bujo.sync-conflict-20261204-101530.md"))
    }

    @Test
    fun rejectsSiblingWithCommonPrefix() {
        assertFalse(matches("bujo2.sync-conflict-20261204-101530-ABCDEFG.md"))
    }

    @Test
    fun rejectsOtherExtension() {
        assertFalse(matches("bujo.sync-conflict-20261204-101530-ABCDEFG.txt"))
    }

    @Test
    fun isCaseSensitive() {
        assertFalse(matches("BUJO.sync-conflict-20261204-101530-ABCDEFG.md"))
    }

    @Test
    fun rejectsMalformedDate() {
        assertFalse(matches("bujo.sync-conflict-2026124-101530-ABCDEFG.md"))
    }

    @Test
    fun rejectsConflictOfConflict() {
        assertFalse(
            matches("bujo.sync-conflict-20261204-101530-A.sync-conflict-20261205-101530-B.md"),
        )
    }

    @Test
    fun rejectsTheActiveFileAndTemporaries() {
        assertFalse(matches("bujo.md"))
        assertFalse(matches(".bujo.md.dotmark-tmp"))
        assertFalse(matches(".syncthing.bujo.md.tmp"))
    }

    @Test
    fun matchesActiveNameLiterallyWithSpecialCharacters() {
        val name = "mi diario (2026) [x] $.md"
        assertTrue(
            SyncConflictMatcher.matches(
                name,
                "mi diario (2026) [x] $.sync-conflict-20261204-101530-ABCDEFG.md",
            ),
        )
        assertFalse(
            SyncConflictMatcher.matches(
                name,
                "mi diario (2026) [y] $.sync-conflict-20261204-101530-ABCDEFG.md",
            ),
        )
    }

    @Test
    fun matchesNonAsciiActiveName() {
        assertTrue(
            SyncConflictMatcher.matches(
                "diário.md",
                "diário.sync-conflict-20261204-101530-ABCDEFG.md",
            ),
        )
    }

    @Test
    fun extensionlessActiveFileMatchesWithoutSuffix() {
        assertTrue(
            SyncConflictMatcher.matches(
                "journal",
                "journal.sync-conflict-20261204-101530-ABCDEFG",
            ),
        )
        assertFalse(
            SyncConflictMatcher.matches(
                "journal",
                "journal.sync-conflict-20261204-101530-ABCDEFG.md",
            ),
        )
    }

    @Test
    fun conflictsInReturnsMatchesSortedAscending() {
        val a = "bujo.sync-conflict-20261201-101530-AAAAAAA.md"
        val b = "bujo.sync-conflict-20261202-101530-BBBBBBB.md"
        val z = "bujo.sync-conflict-20261209-101530-ZZZZZZZ.md"
        assertEquals(
            listOf(a, b, z),
            SyncConflictMatcher.conflictsIn(active, listOf(z, "bujo.md", b, a)),
        )
    }

    @Test
    fun conflictsInEmptyListIsEmpty() {
        assertEquals(emptyList<String>(), SyncConflictMatcher.conflictsIn(active, emptyList()))
    }
}
