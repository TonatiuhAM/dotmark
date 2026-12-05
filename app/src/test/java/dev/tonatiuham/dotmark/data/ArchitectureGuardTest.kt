package dev.tonatiuham.dotmark.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * ARCH-01 source scan (spec 02 section 4): the only file-mutating code of the app is `data/FileOps.kt`, the only
 * Android code in `data/` is its two platform adapters, and `core` is pure Kotlin. Source is read as text with
 * comments stripped; offenders are reported sorted by path with the matched token. The Gradle unit-test working
 * directory is the `app` module directory.
 */
class ArchitectureGuardTest {
    private val appMain = File("src/main/java")
    private val coreMain = File("../core/src/main/kotlin")
    private val dataDir = "dev/tonatiuham/dotmark/data/"
    private val domainDir = "dev/tonatiuham/dotmark/domain/"
    private val uiDir = "dev/tonatiuham/dotmark/ui/"

    private class Source(val relativePath: String, val code: String)

    private fun scan(root: File): List<Source> =
        root.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
            .map { Source(it.relativeTo(root).invariantSeparatorsPath, stripComments(it.readText())) }
            .sortedBy { it.relativePath }
            .toList()

    private fun stripComments(text: String): String =
        text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").replace(Regex("//[^\n]*"), "")

    /** `path: token` for every source in [sources] containing one of [tokens], sorted by path then token. */
    private fun offenders(sources: List<Source>, tokens: List<String>): List<String> =
        sources.flatMap { source ->
            tokens.filter { source.code.contains(it) }.map { "${source.relativePath}: $it" }
        }.sorted()

    private fun assertNone(what: String, found: List<String>) {
        assertTrue("$what:\n${found.joinToString("\n")}", found.isEmpty())
    }

    @Test
    fun onlyFileOpsMutatesFiles() {
        val sources = scan(appMain)
        assertTrue("no source scanned under ${appMain.path}", sources.isNotEmpty())
        assertTrue("${dataDir}FileOps.kt not among the scanned sources", sources.any { it.relativePath.endsWith("${dataDir}FileOps.kt") })
        val tokens = listOf(
            "FileOutputStream", "FileWriter", "RandomAccessFile", "FileChannel",
            "Files.write", "Files.newOutputStream", "Files.newBufferedWriter", "Files.move", "Files.copy",
            "Files.delete", "Files.createFile", "Files.createTempFile",
            ".writeText(", ".writeBytes(", ".appendText(", ".appendBytes(",
            ".renameTo(", ".delete()", ".deleteRecursively(", "openFileOutput(", ".outputStream(",
        )
        val found = offenders(sources.filterNot { it.relativePath.endsWith("${dataDir}FileOps.kt") }, tokens)
        assertNone("file-mutating APIs outside data/FileOps.kt", found)
    }

    @Test
    fun androidImportsOnlyInAdapters() {
        val adapters = setOf("${dataDir}AndroidFileWatcher.kt", "${dataDir}AndroidPermissionChecker.kt")
        val data = scan(appMain).filter { it.relativePath.startsWith(dataDir) }
        assertTrue("no data/ source scanned", data.isNotEmpty())
        val found = offenders(data.filterNot { it.relativePath in adapters }, listOf("import android."))
        assertNone("android imports in data/ outside the platform adapters", found)
    }

    @Test
    fun fileObserverOnlyInAdapter() {
        val sources = scan(appMain)
        assertTrue("no source scanned under ${appMain.path}", sources.isNotEmpty())
        val found = offenders(sources.filterNot { it.relativePath == "${dataDir}AndroidFileWatcher.kt" }, listOf("FileObserver"))
        assertNone("FileObserver outside data/AndroidFileWatcher.kt", found)
    }

    @Test
    fun noGlobalRepositoryInstance() {
        val repository = scan(appMain).singleOrNull { it.relativePath == "${dataDir}FileRepository.kt" }
        assertTrue("${dataDir}FileRepository.kt not found", repository != null)
        assertNone(
            "FileRepository must not declare a global instance (the single instance is wired by AppContainer, ARCH-02)",
            offenders(listOf(repository!!), listOf("companion object")),
        )
    }

    @Test
    fun domainIsPure() {
        val domain = scan(appMain).filter { it.relativePath.startsWith(domainDir) }
        assertTrue("no domain/ source scanned", domain.isNotEmpty())
        assertNone("Android imports in domain/", offenders(domain, listOf("import android.", "import androidx.")))
    }

    @Test
    fun repositoryBuiltOnlyInContainer() {
        val sources = scan(appMain)
        assertTrue("no source scanned under ${appMain.path}", sources.isNotEmpty())
        val allowed = setOf("di/AppContainer.kt", "${dataDir}FileRepository.kt")
        assertTrue("di/AppContainer.kt not among the scanned sources", sources.any { it.relativePath.endsWith("di/AppContainer.kt") })
        val found = offenders(sources.filterNot { source -> allowed.any { source.relativePath.endsWith(it) } }, listOf("FileRepository("))
        assertNone("FileRepository constructed outside di/AppContainer.kt (ARCH-02)", found)
    }

    @Test
    fun noSeparateWindowsInUi() {
        val ui = scan(appMain).filter { it.relativePath.startsWith(uiDir) }
        assertTrue("no ui/ source scanned", ui.isNotEmpty())
        val tokens = listOf(
            "Dialog(", "ModalBottomSheet(", "DropdownMenu(", "ExposedDropdownMenu", "Popup(",
            "import androidx.compose.ui.window.", "material3.Snackbar", "SnackbarHost",
        )
        assertNone("separate-window APIs in ui/ (they break the native glass)", offenders(ui, tokens))
    }

    @Test
    fun noLoggingInUiOrDomain() {
        val sources = scan(appMain).filter { it.relativePath.startsWith(uiDir) || it.relativePath.startsWith(domainDir) }
        assertTrue("no ui/ or domain/ source scanned", sources.isNotEmpty())
        val tokens = listOf("android.util.Log", "Log.d(", "Log.i(", "Log.w(", "Log.e(", "Log.v(", "println(")
        assertNone("logging in ui/ or domain/ (entry text must never be emitted)", offenders(sources, tokens))
    }

    @Test
    fun coreIsPure() {
        val sources = scan(coreMain)
        assertTrue("no source scanned under ${coreMain.path}", sources.isNotEmpty())
        val found = offenders(
            sources,
            listOf("java.io.File", "java.io.RandomAccessFile", "java.nio.file", "java.nio.channels", "import android."),
        )
        assertNone("file I/O or Android code in core", found)
    }
}
