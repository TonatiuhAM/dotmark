package dev.tonatiuham.dotmark.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** recentLabels: the display label of each listed recent (C-02, ADR-209, ADR-212 reading c and R6). */
class RecentNamesTest {
    @Test
    fun uniqueNamesShowOnlyTheNameWithItsExtension() {
        assertEquals(listOf("x.md", "y.md"), recentLabels(listOf("/a/x.md", "/b/y.md")))
    }

    @Test
    fun onlyTheRepeatedNamesShowTheirParentFolder() {
        assertEquals(
            listOf("notas/j.md", "trabajo/j.md", "k.md"),
            recentLabels(listOf("/s/notas/j.md", "/s/trabajo/j.md", "/s/k.md")),
        )
    }

    @Test
    fun sameParentNameAddsMoreFoldersUntilTheyDiffer() {
        assertEquals(
            listOf("x/notas/j.md", "y/notas/j.md"),
            recentLabels(listOf("/x/notas/j.md", "/y/notas/j.md")),
        )
    }

    @Test
    fun aGroupOfThreeSharesOneDepthTheSmallestAtWhichAllLabelsDiffer() {
        assertEquals(
            listOf("s/notas/j.md", "t/notas/j.md", "s/k/j.md"),
            recentLabels(listOf("/s/notas/j.md", "/t/notas/j.md", "/s/k/j.md")),
        )
    }

    @Test
    fun aPathWithNoFolderLeftShowsTheFullPathAsStored() {
        assertEquals(listOf("/j.md", "a/j.md"), recentLabels(listOf("/j.md", "/a/j.md")))
    }

    @Test
    fun labelsThatNeverDifferByFoldersShowTheFullPathsAsStored() {
        assertEquals(listOf("/a/j.md", "/a//j.md"), recentLabels(listOf("/a/j.md", "/a//j.md")))
    }

    @Test
    fun aFileNamedJustTheExtensionShowsIt() {
        assertEquals(listOf(".md"), recentLabels(listOf("/a/.md")))
    }

    @Test
    fun namesWithSpacesAndAccentsAreKeptByteForByte() {
        assertEquals(
            listOf("Diario de año.md", "bullet journal.md"),
            recentLabels(listOf("/s/Diario de año.md", "/s/bullet journal.md")),
        )
    }

    @Test
    fun aNameWithNoSlashIsTheWholePath() {
        assertEquals(listOf("j.md"), recentLabels(listOf("j.md")))
    }

    @Test
    fun theOutputKeepsTheInputOrderAndSize() {
        val paths = listOf("/z/c.md", "/y/a.md", "/x/b.md", "/w/a.md", "/v/d.md")
        val labels = recentLabels(paths)
        assertEquals(paths.size, labels.size)
        assertEquals(listOf("c.md", "y/a.md", "b.md", "w/a.md", "d.md"), labels)
    }

    @Test
    fun anEmptyListGivesAnEmptyList() {
        assertTrue(recentLabels(emptyList()).isEmpty())
    }

    @Test
    fun listedRecentsNeverShareALabel() {
        val paths = listOf("/a/j.md", "/b/j.md", "/a/b/j.md", "/j.md", "/c/k.md")
        val labels = recentLabels(paths)
        assertEquals(labels.size, labels.toSet().size)
    }
}
