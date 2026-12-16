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
    private val widgetDir = "dev/tonatiuham/dotmark/widget/"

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

    /** The widget's sources draw and hand over journal text too (research V7, T-06-14), so they are scanned with ui/ and domain/. */
    @Test
    fun noLoggingInUiOrDomain() {
        val sources = scan(appMain).filter {
            it.relativePath.startsWith(uiDir) || it.relativePath.startsWith(domainDir) || it.relativePath.startsWith(widgetDir)
        }
        assertTrue("no ui/ or domain/ source scanned", sources.isNotEmpty())
        assertTrue("no widget/ source scanned", sources.any { it.relativePath.startsWith(widgetDir) })
        val tokens = listOf("android.util.Log", "Log.d(", "Log.i(", "Log.w(", "Log.e(", "Log.v(", "println(")
        assertNone("logging in ui/, domain/ or widget/ (entry text must never be emitted)", offenders(sources, tokens))
    }

    /** Glance has its own composables; Compose UI components do not draw in a widget (research Pitfall 1). */
    @Test
    fun widgetUsesNoComposeUiComponents() {
        val widget = scan(appMain).filter { it.relativePath.startsWith(widgetDir) }
        assertTrue("no widget/ source scanned", widget.isNotEmpty())
        val tokens = listOf("import androidx.compose.foundation", "import androidx.compose.material3", "import androidx.compose.material.")
        assertNone("Compose UI components in widget/ (Glance only)", offenders(widget, tokens))
    }

    /** The animations of one file: how many times it calls each, and what it moves. */
    private class Motion(val why: String, vararg val calls: Pair<String, Int>)

    /**
     * Every animation of `ui/` outside `ui/morph/`. None of them opens anything (spec 18 section 4.1): what opens is a
     * `MorphSurface`, and a new opening adds nothing here.
     */
    private val motions = mapOf(
        "AppRoot.kt" to Motion("the change of section (spec 17 section 4.3)", "AnimatedContent" to 1),
        "layout/Shell.kt" to Motion(
            "the lists of two sections, and the controls that hide on a scroll (spec 17 sections 3.4 and 4.3)",
            "updateTransition" to 1, "AnimatedContent" to 1, "AnimatedVisibility" to 2,
            "slideInVertically" to 3, "slideOutVertically" to 3, "fadeIn" to 5, "fadeOut" to 5,
        ),
        "ritual/RitualScreen.kt" to Motion(
            "the next card of the ritual (spec 01 section 8)",
            "AnimatedContent" to 1, "slideInHorizontally" to 1, "slideOutHorizontally" to 1, "fadeIn" to 2, "fadeOut" to 2,
        ),
        "filter/InlineFilter.kt" to Motion(
            "the Filtros of the sidebar, which unfolds in place (spec 18 section 3.4 row 14)",
            "SeekableTransitionState" to 1, "rememberTransition" to 1, "updateTransition" to 1, "AnimatedVisibility" to 1,
            "expandVertically" to 1, "shrinkVertically" to 1, "fadeIn" to 1, "fadeOut" to 1,
        ),
        "motion/Press.kt" to Motion("a press", "animateFloatAsState" to 2),
        "motion/RubberBandOverscrollEffect.kt" to Motion("the end of a scroll", "animate" to 1),
        "components/StateIndicators.kt" to Motion("the circle of a task", "animateFloatAsState" to 1),
        "components/SwipeRow.kt" to Motion("a swipe", "animate" to 1, "animateFloatAsState" to 2),
        "components/TagPill.kt" to Motion("a tag that is assigned or removed", "animateFloatAsState" to 2),
        "sheets/TagField.kt" to Motion("the pills as they change order", "animateItem" to 1),
        "lists/EntryList.kt" to Motion("the rows as they change place", "animateItem" to 2),
        "lists/HomeBlocks.kt" to Motion("the headers of the home blocks as the rows change place", "animateItem" to 3),
        "lists/DayRows.kt" to Motion("the headings of the days as the rows change place (ADR-264 P-1)", "animateItem" to 1),
        "filter/DayFilterBlock.kt" to Motion(
            "the fill and the text of a shortcut chip of the day filter, which cross-fade (ADR-264 P-12)",
            "animateColorAsState" to 2,
        ),
        "filter/DayRangeCalendar.kt" to Motion(
            "the band, the stronger ends and the outline of today of a day of the calendar of the day filter, which cross-fade (ADR-264 P-12)",
            "animateColorAsState" to 3,
        ),
        "lists/RowHighlight.kt" to Motion("the highlight of a task opened from the widget", "Animatable" to 1),
        "nav/SectionCapsule.kt" to Motion("a drag on the capsule", "animateFloatAsState" to 1),
        "nav/SectionIndicatorState.kt" to Motion("the pill of the section", "Animatable" to 2),
        "nav/SectionName.kt" to Motion(
            "the name of the section beside the capsule, which fades and shifts out of it (spec 17 section 4.3, ADR-247)",
            "Animatable" to 2,
        ),
        "components/GlassControls.kt" to Motion(
            "the controls of glass of the settings (spec 15 section 4.1): the sphere of a switch and the pill of the theme " +
                "that slide, the number of the stepper that changes, and a time or an end of the stepper that dims",
            "Animatable" to 4, "AnimatedContent" to 1, "animateFloatAsState" to 3,
            "fadeIn" to 2, "fadeOut" to 2, "slideInVertically" to 1, "slideOutVertically" to 1,
        ),
        "components/ActionPill.kt" to Motion(
            "the primary button of the panel Crear, that turns on and whose label changes with the kind (spec 07 section 4.1)",
            "AnimatedContent" to 1, "animateFloatAsState" to 1, "fadeIn" to 1, "fadeOut" to 1,
        ),
        "sheets/EntryComposer.kt" to Motion(
            "the icon and the hint of the text field of the panel Crear, that change with the kind (spec 07 section 4.1)",
            "Crossfade" to 2,
        ),
        "settings/SettingsScreen.kt" to Motion(
            "the highlight of the active recent that slides, the radio of a recent, the ring of the accent and the soft " +
                "change of the accent (spec 15 section 4.1)",
            "Animatable" to 2, "animateColorAsState" to 1, "animateFloatAsState" to 2,
        ),
    )

    /** A call that animates; `animateTo` is of a state that is made by one of the others. */
    private val animation = Regex(
        """\b(Animated\w+|Crossfade|\w*Transition|\w+TransitionState|Animatable|AnimationState|scaleIn|scaleOut|""" +
            """slide(?:In|Out)\w*|expand(?:In|Vertically|Horizontally)|shrink(?:Out|Vertically|Horizontally)|""" +
            """fadeIn|fadeOut|(?!animateTo\b)animate\w*)\s*(?:<[^>()]*>\s*)?[({]""",
    )

    /** Spec 18 section 4.1: one mechanism opens everything, so nothing else has an animation but the ones in [motions]. */
    @Test
    fun openingsOnlyThroughMorph() {
        val ui = scan(appMain).filter { it.relativePath.startsWith(uiDir) }
        assertTrue("no ui/morph/ source scanned", ui.any { it.relativePath.startsWith("${uiDir}morph/") })
        val others = ui.filterNot { it.relativePath.startsWith("${uiDir}morph/") }
        assertNone(
            "shared bounds outside ui/morph/ (spec 18 section 4.1)",
            offenders(others, listOf("SharedTransitionLayout", "sharedBounds", "sharedElement", "SeekableTransitionState<List")),
        )
        fun described(calls: Map<String, Int>) = calls.entries.sortedBy { it.key }.joinToString { "${it.key} x${it.value}" }
        val found = others.mapNotNull { source ->
            val calls = animation.findAll(source.code).groupingBy { it.groupValues[1] }.eachCount()
            if (calls.isEmpty()) null else source.relativePath.removePrefix(uiDir) to calls
        }.toMap()
        val unexpected = found.filter { (path, calls) -> calls != motions[path]?.calls?.toMap() }
            .map { (path, calls) -> "$path: ${described(calls)} (expected: ${motions[path]?.let { described(it.calls.toMap()) } ?: "none"})" }
        assertNone("animations outside ui/morph/ that are not in the table", unexpected.sorted())
        assertNone("animations of the table that are no more", motions.filterKeys { it !in found }.map { (path, motion) -> "$path: ${motion.why}" })
    }

    /** The scrim of what is open is the one of the morph (spec 18 section 4.2). */
    @Test
    fun theOnlyScrimIsTheOneOfTheMorph() {
        val ui = scan(appMain).filter { it.relativePath.startsWith(uiDir) }
        assertTrue("no ui/morph/ source scanned", ui.any { it.relativePath.startsWith("${uiDir}morph/") })
        val others = ui.filterNot { it.relativePath.startsWith("${uiDir}morph/") || it.relativePath == "${uiDir}sheets/SheetTags.kt" }
        assertNone("a scrim outside ui/morph/", offenders(others, listOf("SCRIM", "0.32f", "Color.Black.copy", "drawRect(Color.Black")))
        val drawn = ui.filter { it.code.contains(".testTag(SHEET_SCRIM_TAG)") }.map { it.relativePath }
        assertTrue("the scrim is drawn in one place: $drawn", drawn == listOf("${uiDir}morph/MorphSurface.kt"))
        val values = ui.sumOf { Regex("""\b0\.32f""").findAll(it.code).count() }
        assertTrue("its darkness is written once: $values", values == 1)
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
