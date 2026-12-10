package dev.tonatiuham.dotmark.ui.morph

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.LocalGlassBackend
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import java.io.File
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.rules.TemporaryFolder

/** One test frame. */
internal const val FRAME_MS = 16

internal fun hasPaneTitle(title: String) =
    SemanticsMatcher("has the pane title $title") { it.config.getOrNull(SemanticsProperties.PaneTitle) == title }

/** The bounds of the surface titled [title], or null when it is not on the screen. */
internal fun ComposeContentTestRule.surfaceBounds(title: String): Rect? =
    onAllNodes(hasPaneTitle(title)).fetchSemanticsNodes().firstOrNull { it.layoutInfo.isPlaced }?.boundsInRoot

/** Runs [change] with the clock paused and [read]s every one of the next [frames] frames; the clock runs again after. */
internal fun <T> ComposeContentTestRule.eachFrame(frames: Int = 60, change: () -> Unit, read: () -> T): List<T> {
    waitForIdle()
    mainClock.autoAdvance = false
    change()
    val seen = List(frames) {
        mainClock.advanceTimeByFrame()
        read()
    }
    mainClock.autoAdvance = true
    waitForIdle()
    return seen
}

internal fun assertBounds(message: String, expected: Rect, actual: Rect, tolerance: Float = 1f) {
    assertEquals("$message: left", expected.left, actual.left, tolerance)
    assertEquals("$message: top", expected.top, actual.top, tolerance)
    assertEquals("$message: right", expected.right, actual.right, tolerance)
    assertEquals("$message: bottom", expected.bottom, actual.bottom, tolerance)
}

internal fun sameBounds(a: Rect, b: Rect, tolerance: Float = 1f): Boolean =
    abs(a.left - b.left) <= tolerance && abs(a.top - b.top) <= tolerance &&
        abs(a.right - b.right) <= tolerance && abs(a.bottom - b.bottom) <= tolerance

/**
 * The settle time of a flight in milliseconds, as MORPH-18 defines it: from the first frame in which the surface leaves the
 * bounds it starts from ([start]) until the first frame after which every frame, to rest, is within 1 % of the travel, on
 * the dimension that changes most. It is neither the first crossing of the target (about 265 ms when opening) nor full rest
 * (about 480 ms).
 */
internal fun settleMillis(flight: List<Rect>, start: Rect, end: Rect): Int {
    assertBounds("the flight starts where it should", start, flight.first())
    val leaves = flight.indexOfFirst { !sameBounds(it, start, 0.5f) }
    check(leaves >= 0) { "the surface never leaves $start" }
    val wide = abs(end.width - start.width) >= abs(end.height - start.height)
    val size = { r: Rect -> if (wide) r.width else r.height }
    val travel = abs(size(end) - size(start))
    val lastOutside = flight.indexOfLast { abs(size(it) - size(end)) > travel * 0.01f }
    return (lastOutside + 1 - leaves) * FRAME_MS
}

/** What the window of [activity] shows now, drawn without the display (needs the native graphics mode). */
internal fun windowPixels(activity: Activity): Bitmap {
    val view = activity.window.decorView
    return Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
}

/** The app a test opened: its state, its file and the panes it is shown in, which a test can change as a fold does. */
internal class LaunchedApp(val viewModel: AppViewModel, val file: File, layout: PaneLayout) {
    var layout by mutableStateOf(layout)
}

/**
 * The real app over a file in [folder] with one day of [tasks], thirty by default, on [layout] and for the given hand. The
 * lines [after] them are as they are. With a [keyboard], that is the one of the device.
 */
internal fun ComposeContentTestRule.launchApp(
    folder: TemporaryFolder,
    layout: PaneLayout = PaneLayout.ONE,
    leftHanded: Boolean = false,
    glass: GlassBackend? = null,
    tasks: List<String> = (1..30).map { "tarea $it" },
    after: List<String> = emptyList(),
    keyboard: SoftwareKeyboardController? = null,
): LaunchedApp {
    val today = LocalDate.of(2026, 12, 2)
    val lines = listOf("# 2026", "", dayHeading(today)) + tasks.map { "- [ ] $it" } + after
    val file = folder.newFile("bujo.md").also { it.writeText(lines.joinToString("\n", postfix = "\n")) }
    val preferences = InMemoryPreferencesStore()
    runBlocking { preferences.setLeftHanded(leftHanded) }
    val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
    runBlocking { repository.setActiveFile(file.absolutePath) }
    val viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
    val app = LaunchedApp(viewModel, file, layout)
    setContent {
        val backend = glass ?: LocalGlassBackend.current
        val keys = keyboard ?: LocalSoftwareKeyboardController.current
        CompositionLocalProvider(LocalGlassBackend provides backend, LocalSoftwareKeyboardController provides keys) { AppRoot(viewModel, paneLayout = app.layout) }
    }
    waitUntil(5_000) {
        onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().size == 1 && viewModel.settings.value.leftHanded == leftHanded
    }
    waitForIdle()
    return app
}
