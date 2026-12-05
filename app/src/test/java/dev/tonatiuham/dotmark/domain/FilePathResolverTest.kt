package dev.tonatiuham.dotmark.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilePathResolverTest {
    private val external = "com.android.externalstorage.documents"
    private val downloads = "com.android.providers.downloads.documents"

    // --- resolve ---

    @Test
    fun primaryMapsToInternalStorage() {
        assertEquals("/storage/emulated/0/Sync/notas/bujo.md", FilePathResolver.resolve(external, "primary:Sync/notas/bujo.md"))
    }

    @Test
    fun volumeMapsToItsStorageRoot() {
        assertEquals("/storage/1A2B-3C4D/notas/bujo.md", FilePathResolver.resolve(external, "1A2B-3C4D:notas/bujo.md"))
    }

    @Test
    fun rawPassesThroughForExternalStorageAndDownloads() {
        assertEquals("/storage/emulated/0/x.md", FilePathResolver.resolve(external, "raw:/storage/emulated/0/x.md"))
        assertEquals("/storage/emulated/0/Download/x.md", FilePathResolver.resolve(downloads, "raw:/storage/emulated/0/Download/x.md"))
    }

    @Test
    fun anyOtherAuthorityIsNotLocal() {
        assertNull(FilePathResolver.resolve("com.android.providers.media.documents", "document:12"))
        assertNull(FilePathResolver.resolve("com.google.android.apps.docs.storage", "raw:/storage/emulated/0/x.md"))
        assertNull(FilePathResolver.resolve("", "primary:x.md"))
    }

    @Test
    fun downloadsWithoutRawIsNotLocal() {
        assertNull(FilePathResolver.resolve(downloads, "msf:12"))
        assertNull(FilePathResolver.resolve(downloads, "primary:x.md"))
    }

    @Test
    fun parentSegmentIsRejectedEverywhere() {
        assertNull(FilePathResolver.resolve(external, "primary:../x.md"))
        assertNull(FilePathResolver.resolve(external, "primary:notas/../../x.md"))
        assertNull(FilePathResolver.resolve(external, "1A2B-3C4D:.."))
        assertNull(FilePathResolver.resolve(external, "raw:/storage/emulated/0/../x.md"))
        assertNull(FilePathResolver.resolve(downloads, "raw:/storage/emulated/0/Download/../x.md"))
    }

    @Test
    fun dotsInsideANameAreNotTraversal() {
        assertEquals("/storage/emulated/0/a..b/x..md", FilePathResolver.resolve(external, "primary:a..b/x..md"))
    }

    @Test
    fun idWithoutColonIsNotLocal() {
        assertNull(FilePathResolver.resolve(external, "primary"))
        assertNull(FilePathResolver.resolve(external, ""))
        assertNull(FilePathResolver.resolve(downloads, "12"))
    }

    @Test
    fun malformedVolumeOrRelativeRawIsNotLocal() {
        assertNull(FilePathResolver.resolve(external, ":x.md"))
        assertNull(FilePathResolver.resolve(external, "a/b:x.md"))
        assertNull(FilePathResolver.resolve(external, "raw:relative/x.md"))
    }

    // --- .md gate ---

    @Test
    fun markdownNameIsCaseInsensitive() {
        assertTrue(FilePathResolver.isMarkdownName("a.md"))
        assertTrue(FilePathResolver.isMarkdownName("a.MD"))
        assertTrue(FilePathResolver.isMarkdownName("a.Md"))
        assertTrue(FilePathResolver.isMarkdownName("/storage/emulated/0/Sync/bujo.mD"))
    }

    @Test
    fun otherNamesAreNotMarkdown() {
        assertFalse(FilePathResolver.isMarkdownName("a.md.txt"))
        assertFalse(FilePathResolver.isMarkdownName("a.markdown"))
        assertFalse(FilePathResolver.isMarkdownName("amd"))
        assertFalse(FilePathResolver.isMarkdownName("/notas.md/bujo"))
        assertFalse(FilePathResolver.isMarkdownName(""))
    }

    // --- check ---

    @Test
    fun checkAcceptsMarkdownWithItsResolvedPath() {
        assertEquals(PickResult.Accepted("/storage/emulated/0/a.md"), FilePathResolver.check(external, "primary:a.md"))
        assertEquals(PickResult.Accepted("/storage/emulated/0/a.MD"), FilePathResolver.check(external, "primary:a.MD"))
        assertEquals(PickResult.Accepted("/storage/emulated/0/a.Md"), FilePathResolver.check(external, "primary:a.Md"))
    }

    @Test
    fun checkRejectsNonMarkdownNames() {
        assertEquals(PickResult.NotMarkdown, FilePathResolver.check(external, "primary:a.md.txt"))
        assertEquals(PickResult.NotMarkdown, FilePathResolver.check(external, "primary:a.markdown"))
        assertEquals(PickResult.NotMarkdown, FilePathResolver.check(external, "primary:amd"))
    }

    @Test
    fun checkReportsNotLocalBeforeLookingAtTheName() {
        assertEquals(PickResult.NotLocal, FilePathResolver.check(downloads, "msf:12"))
        assertEquals(PickResult.NotLocal, FilePathResolver.check(external, "primary:../a.md"))
        assertEquals(PickResult.NotLocal, FilePathResolver.check("com.android.providers.media.documents", "document:a.txt"))
    }
}
