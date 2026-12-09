package dev.tonatiuham.dotmark.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * NAV-11 source scan (spec 17 §3.1, §7 criterion 11): the action rail (`ActionRail`) and the screens menu (`ScreensMenu`)
 * are gone from both layouts, and no control is announced as one of the old rail's buttons. Source is read as text with
 * comments stripped, as in `ArchitectureGuardTest`; offenders are reported sorted by path with the matched token. The
 * Gradle unit-test working directory is the `app` module directory.
 *
 * The tokens are the names the deleted files declared at 7dca7fc: the two composables, the menu row tag constant, the
 * rail's screens description constant and the rail's filter label (now "Filtros", spec 17 §3.2).
 */
class NavRemovalTest {
    private val appMain = File("src/main/java")
    private val layoutDir = "dev/tonatiuham/dotmark/ui/layout/"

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

    /** `path: match` for every match of [pattern] in [sources], sorted. */
    private fun matches(sources: List<Source>, pattern: Regex): List<String> =
        sources.flatMap { source -> pattern.findAll(source.code).map { "${source.relativePath}: ${it.value}" } }.sorted()

    private fun assertNone(what: String, found: List<String>) {
        assertTrue("$what:\n${found.joinToString("\n")}", found.isEmpty())
    }

    private fun mainSources(): List<Source> {
        val sources = scan(appMain)
        assertTrue("no source scanned under ${appMain.path}", sources.isNotEmpty())
        assertTrue("${layoutDir}NavPane.kt not among the scanned sources", sources.any { it.relativePath.endsWith("${layoutDir}NavPane.kt") })
        return sources
    }

    @Test
    fun noRailOrScreensMenuInTheApp() {
        val tokens = listOf("ActionRail", "ScreensMenu", "SCREENS_MENU_ENTRY_TAG", "DESCRIPTION_SCREENS")
        assertNone("the rail or the screens menu is still in the app (spec 17 §3.1)", offenders(mainSources(), tokens))
    }

    @Test
    fun noControlIsAnnouncedAsTheOldRailButtons() {
        val sources = mainSources()
        // The rail's filter button was "Filtrar"; the circle and the sidebar row are "Filtros" (spec 17 §3.2, §4.5).
        assertNone("the old rail's filter label is still in the app", offenders(sources, listOf("\"Filtrar\"")))
        // "Pantallas" is the sidebar heading only (spec 17 §3.3): one constant, never a spoken control name.
        val pantallas = matches(sources, Regex("\"Pantallas\""))
        assertTrue(
            "\"Pantallas\" must be declared once, as the sidebar heading NAV_SECTION_SCREENS:\n${pantallas.joinToString("\n")}",
            pantallas == listOf("${layoutDir}NavPane.kt: \"Pantallas\""),
        )
        val navPane = sources.single { it.relativePath == "${layoutDir}NavPane.kt" }
        assertTrue("NAV_SECTION_SCREENS is not the \"Pantallas\" literal", navPane.code.contains("NAV_SECTION_SCREENS = \"Pantallas\""))
        assertNone(
            "\"Pantallas\" is used as the spoken name of a control (the old rail's screens button)",
            matches(sources, Regex("contentDescription\\s*=\\s*(\"Pantallas\"|NAV_SECTION_SCREENS)")),
        )
    }

    @Test
    fun theRailAndMenuFilesAreGone() {
        assertTrue("${appMain.path} does not exist", appMain.isDirectory)
        assertFalse("ui/layout/ActionRail.kt still exists", File(appMain, "${layoutDir}ActionRail.kt").exists())
        assertFalse("ui/layout/ScreensMenu.kt still exists", File(appMain, "${layoutDir}ScreensMenu.kt").exists())
    }
}
