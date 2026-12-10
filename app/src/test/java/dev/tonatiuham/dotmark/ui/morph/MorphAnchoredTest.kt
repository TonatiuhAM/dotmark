package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassParams
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.glass.LocalGlassBackend
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.MorePopover
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val MENU = "Más"
private const val OUTER_SCREEN = "w411dp-h891dp"

/** The three segments of the capsule that stay while the menu is open. */
private val OTHER_SEGMENTS = listOf("Pendientes", "Notas", "Terminadas")

/** How far apart the options of an anchored surface appear, in milliseconds (spec 18 section 3.2). */
private const val STAGGER = 25f

/**
 * The anchored surfaces of spec 18 section 3.2 in the real app (MORPH-04, MORPH-05): they are born from the control that
 * opens them, end at their place beside it and go back into it, and their options appear one after another.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = OUTER_SCREEN)
class MorphAnchoredTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var app: LaunchedApp

    private fun launch(leftHanded: Boolean = false, glass: GlassBackend? = null) {
        app = rule.launchApp(folder, leftHanded = leftHanded, glass = glass)
    }

    private fun dp(value: Float): Float = with(rule.density) { value.dp.toPx() }

    private fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun described(description: String): Rect = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun segmentNode(name: String) = rule.onNode(hasContentDescription(name) and hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG)))

    private fun segment(name: String): Rect = segmentNode(name).fetchSemanticsNode().boundsInRoot

    private fun tapMore() {
        segmentNode(MENU).performClick()
    }

    /** A tap on the scrim, far from everything that opens. */
    private fun tapScrim() {
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(centerLeft)
            up()
        }
    }

    private fun flight(title: String, change: () -> Unit): List<Rect> =
        rule.eachFrame(change = change) { rule.surfaceBounds(title) }.filterNotNull()

    private fun menuFlight(change: () -> Unit): List<Rect> = flight(MENU, change)

    /** It is at its final place in every frame, only scaled, and never less than the short scale. */
    private fun assertFades(flight: List<Rect>, rest: Rect) {
        assertTrue("there is a flight", flight.size > 2)
        flight.forEachIndexed { i, it ->
            assertEquals("the centre in frame $i: x", rest.center.x, it.center.x, 1.5f)
            assertEquals("the centre in frame $i: y", rest.center.y, it.center.y, 1.5f)
            val scale = it.width / rest.width
            assertTrue("the scale in frame $i is $scale", scale in (MorphTokens.FADE_SCALE - 0.01f)..1.01f)
        }
    }

    // ---- "Más" ----

    /** What is around the "Más" segment. */
    private fun surroundings(): Map<String, Rect> = buildMap {
        put("the capsule", tagged(SECTION_CAPSULE_TAG))
        for (name in OTHER_SEGMENTS) put(name, segment(name))
        for (name in listOf("Configuración", "Filtros", "Agregar")) put(name, described(name))
    }

    /** Where the menu rests: what MorePopoverTest pins, 8 dp from the capsule and at the bottom of the segment. */
    private fun assertTheMenuIsBesideTheCapsule(menu: Rect, segment: Rect, leftHanded: Boolean) {
        val capsule = tagged(SECTION_CAPSULE_TAG)
        if (leftHanded) {
            assertEquals("8 dp after the capsule", capsule.right + dp(8f), menu.left, 1f)
        } else {
            assertEquals("8 dp before the capsule", capsule.left - dp(8f), menu.right, 1f)
        }
        assertEquals("its bottom is the segment's", segment.bottom, menu.bottom, 1f)
        assertTrue("from 200 to 280 dp wide: ${menu.width}", menu.width in (dp(200f) - 1f)..(dp(280f) + 1f))
    }

    private fun assertTheMenuIsItsSegment(leftHanded: Boolean) {
        launch(leftHanded)
        val segment = segment(MENU)
        val around = surroundings()
        class Frame(val menu: Rect?, val around: Map<String, Rect>)
        fun frames(change: () -> Unit) = rule.eachFrame(change = change) { Frame(rule.surfaceBounds(MENU), surroundings()) }

        val opening = frames(::tapMore)
        val rest = checkNotNull(rule.surfaceBounds(MENU))
        val closing = frames(::tapMenuClosed)

        assertBounds("the first frame is the segment", segment, opening.mapNotNull { it.menu }.first())
        assertTheMenuIsBesideTheCapsule(rest, segment, leftHanded)
        assertBounds("the last frame is the segment", segment, closing.mapNotNull { it.menu }.last(), tolerance = 2f)
        assertNull("the menu is gone", rule.surfaceBounds(MENU))
        for (frame in opening + closing) {
            for ((name, bounds) in frame.around) assertBounds("$name does not move", around.getValue(name), bounds)
        }
        assertBounds("the segment is back", segment, segment(MENU))
    }

    /** Closes the menu from its view model, as its scrim does. */
    private fun tapMenuClosed() = rule.runOnUiThread { app.viewModel.closeMenu() }

    @Test
    fun masIsItsSegmentGrown() = assertTheMenuIsItsSegment(leftHanded = false)

    @Test
    fun masIsItsSegmentGrownLeftHanded() = assertTheMenuIsItsSegment(leftHanded = true)

    @Test
    fun aDragReleasedOverMasOpensItFromTheSegmentToo() {
        launch()
        val segment = segment(MENU)
        segmentNode("Pendientes").performTouchInput {
            down(center)
            moveBy(Offset(0f, viewConfiguration.touchSlop + 1f))
            repeat(12) { moveBy(Offset(0f, 3f * height / 12)) }
        }
        rule.waitForIdle()

        val opening = menuFlight { segmentNode("Pendientes").performTouchInput { up() } }

        assertBounds("the first frame is the segment", segment, opening.first())
        assertTheMenuIsBesideTheCapsule(opening.last(), segment, leftHanded = false)
        assertEquals("the section is the same", Screen.Home, app.viewModel.screen.value)
    }

    /** How much the picture changes inside [area], as the channel that changes most. */
    private fun Bitmap.contrastIn(area: Rect): Float {
        var most = 0f
        val first = Color(getPixel(area.left.roundToInt(), area.top.roundToInt()))
        for (x in area.left.roundToInt() until area.right.roundToInt()) {
            for (y in area.top.roundToInt() until area.bottom.roundToInt()) {
                val color = Color(getPixel(x, y))
                most = maxOf(most, abs(color.red - first.red), abs(color.green - first.green), abs(color.blue - first.blue))
            }
        }
        return most
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theSegmentsIconIsNotDrawnWhileTheMenuIsOpen() {
        launch(glass = FlatGlass)
        val icon = Rect(segment(MENU).center, dp(12f))
        fun contrast() = windowPixels(rule.activity).contrastIn(icon)
        val before = contrast()
        assertTrue("there is an icon: $before", before > 0.2f)

        rule.eachFrame(change = ::tapMore) {}
        assertEquals("with the menu open there is none", 0f, contrast(), 0.02f)

        rule.eachFrame(change = ::tapMenuClosed) {}
        assertEquals("and it comes back", before, contrast(), 0.02f)
    }

    /** Glass that can be told in a picture: a flat colour in the surface's own outline. */
    private object FlatGlass : GlassBackend {
        @Composable
        override fun rememberSource(): GlassSource = remember { GlassSource() }

        override fun Modifier.glassSource(source: GlassSource): Modifier = this

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier = clip(params.shape).background(Color.Black)
    }

    /**
     * How much of each row of the menu is seen in each frame of an opening, and how far the menu has grown. The origin is
     * where the menu rests and a little narrower, so nothing but the options changes place.
     */
    private fun optionFrames(reduceMotion: Boolean): List<Pair<Float, List<Float>>> {
        var open by mutableStateOf(false)
        var origin by mutableStateOf<Rect?>(null)
        rule.setContent {
            CompositionLocalProvider(LocalGlassBackend provides FlatGlass, LocalReduceMotion provides reduceMotion) {
                DotmarkTheme(themeMode = ThemeMode.DARK) {
                    MorphHost {
                        Box(Modifier.fillMaxSize()) {
                            origin?.let {
                                val size = with(rule.density) { DpSize(it.width.toDp(), it.height.toDp()) }
                                Box(
                                    Modifier
                                        .offset { IntOffset(it.left.roundToInt(), it.top.roundToInt()) }
                                        .morphSource(MorphKey.More)
                                        .size(size),
                                )
                            }
                            MorePopover(open, Screen.Home, false, true, ThumbSide.End, onSelect = {}, onRitual = {}, onDismiss = {})
                        }
                    }
                }
            }
        }
        rule.runOnUiThread { open = true }
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(MENU))
        val rows = rule.onAllNodesWithTag(MORE_ENTRY_TAG).fetchSemanticsNodes().map { it.boundsInRoot }.sortedBy { it.top }
        val icons = rows.map { Rect(Offset(it.left + dp(24f), it.center.y), dp(12f)) }
        assertEquals("there are three rows", 3, icons.size)
        rule.runOnUiThread { open = false }
        rule.waitForIdle()
        rule.runOnUiThread { origin = Rect(rest.left, rest.top, rest.left + rest.width * 0.75f, rest.bottom) }
        rule.waitForIdle()

        val frames = rule.eachFrame(change = { rule.runOnUiThread { open = true } }) {
            rule.surfaceBounds(MENU)?.let { menu ->
                val picture = windowPixels(rule.activity)
                (menu.width / rest.width - 0.75f) / 0.25f to icons.map { picture.contrastIn(it) }
            }
        }.filterNotNull()
        val whole = frames.last().second
        whole.forEach { assertTrue("every row is seen at the end: $whole", it > 0.2f) }
        return frames.map { (grown, seen) -> grown to seen.mapIndexed { i, row -> row / whole[i] } }
    }

    /** When, in milliseconds, what goes from 0 to 1 in [seen] is half seen, between one frame and the next. */
    private fun halfSeenAt(seen: List<Float>): Float {
        val after = seen.indexOfFirst { it >= 0.5f }
        assertTrue("it is not seen at once: $seen", after > 0)
        return (after - 1 + (0.5f - seen[after - 1]) / (seen[after] - seen[after - 1])) * FRAME_MS
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theRowsAppearOneAfterAnother25MillisecondsApart() {
        val frames = optionFrames(reduceMotion = false)

        val times = List(3) { row -> halfSeenAt(frames.map { it.second[row] }) }
        assertEquals("the second after the first: $times", STAGGER, times[1] - times[0], 5f)
        assertEquals("the third after the second: $times", STAGGER, times[2] - times[1], 5f)
        val early = frames.filter { it.first < 0.5f }
        assertTrue("there are frames under half way", early.size > 2)
        early.forEach { (grown, rows) -> assertTrue("rows $rows at $grown of the way", rows.all { it < 0.05f }) }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withReduceMotionTheRowsAppearTogether() {
        val frames = optionFrames(reduceMotion = true)

        frames.forEach { (_, rows) -> rows.forEach { assertEquals("all the same: $rows", rows.first(), it, 0.06f) } }
        val until = frames.indexOfFirst { (_, rows) -> rows.all { it > 0.98f } }
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        assertTrue("the fade takes $until frames", until in (fade - 3)..(fade + 2))
    }

    @Test
    fun aScrollThatHidesTheControlsClosesTheMenuWithTheFade() {
        launch()
        rule.eachFrame(change = ::tapMore) {}
        val rest = checkNotNull(rule.surfaceBounds(MENU))

        val closing = menuFlight {
            rule.onNodeWithTag(SHELL_LIST_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, dp(300f)) }
        }

        assertFades(closing, rest)
        assertFalse("the menu is closed", app.viewModel.menuOpen.value)
        assertNull("nothing is left of it", rule.surfaceBounds(MENU))
    }

    /** The controls hide while the menu is still opening from the segment: it closes all the same. */
    @Test
    fun aScrollThatHidesTheControlsInTheMiddleOfTheOpeningClosesTheMenu() {
        launch()
        rule.mainClock.autoAdvance = false
        tapMore()
        repeat(8) { rule.mainClock.advanceTimeByFrame() }
        rule.onNodeWithTag(SHELL_LIST_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, dp(300f)) }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertFalse("the menu is closed", app.viewModel.menuOpen.value)
        assertNull("nothing is left of it", rule.surfaceBounds(MENU))
    }

    @Test
    fun choosingMigradasShrinksTheMenuWhileTheListSlides() {
        launch()
        val segment = segment(MENU)
        rule.eachFrame(change = ::tapMore) {}
        val before = app.file.readBytes()
        class Frame(val menu: Rect?, val titles: Int)

        val frames = rule.eachFrame(change = { rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText("Migradas")).performClick() }) {
            Frame(rule.surfaceBounds(MENU), rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().size)
        }

        assertBounds("the menu shrinks to its segment", segment, frames.mapNotNull { it.menu }.last(), tolerance = 2f)
        assertTrue("the two lists slide meanwhile", frames.count { it.titles == 2 && it.menu != null } > 3)
        assertEquals(Screen.Entries(ListScreen.MIGRADAS), app.viewModel.screen.value)
        assertArrayEquals("nothing is written", before, app.file.readBytes())
    }

    @Test
    fun aDragOverTheScrimClosesNothingInAnyMomentOfTheFlight() {
        launch()
        val before = app.file.readBytes()
        val title = tagged(SHELL_TITLE_TAG)
        rule.mainClock.autoAdvance = false
        tapMore()
        repeat(6) { rule.mainClock.advanceTimeByFrame() }
        fun drag() = rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(centerLeft)
            repeat(10) { moveBy(Offset(0f, -20f)) }
            up()
        }
        drag()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertTrue("in flight", app.viewModel.menuOpen.value)
        drag()
        rule.waitForIdle()

        assertTrue("at rest", app.viewModel.menuOpen.value)
        assertBounds("the list did not scroll", title, tagged(SHELL_TITLE_TAG))
        assertArrayEquals("nothing is written", before, app.file.readBytes())
    }

    @Test
    fun aTapOnTheScrimWhileTheMenuClosesOpensItAgain() {
        launch()
        rule.eachFrame(change = ::tapMore) {}
        val rest = checkNotNull(rule.surfaceBounds(MENU))
        rule.mainClock.autoAdvance = false
        tapScrim()
        repeat(6) { rule.mainClock.advanceTimeByFrame() }
        assertTrue("it is closing", checkNotNull(rule.surfaceBounds(MENU)).width < rest.width - 1f)

        tapScrim()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertTrue("it is open again", app.viewModel.menuOpen.value)
        assertBounds("at its place", rest, checkNotNull(rule.surfaceBounds(MENU)))
    }

    @Test
    fun theMenuFollowsTheBackGesture() {
        launch()
        val segment = segment(MENU)
        rule.eachFrame(change = ::tapMore) {}
        val rest = checkNotNull(rule.surfaceBounds(MENU))
        fun at(progress: Float) = BackEventCompat(0f, 400f, progress, BackEventCompat.EDGE_LEFT)
        val back = rule.activity.onBackPressedDispatcher
        rule.runOnUiThread { back.dispatchOnBackStarted(at(0f)) }
        rule.waitForIdle()
        rule.runOnUiThread { back.dispatchOnBackProgressed(at(0.8f)) }
        rule.waitForIdle()

        val held = checkNotNull(rule.surfaceBounds(MENU))
        assertTrue("it follows the finger: $held in $rest", held.width < rest.width - 1f && held.width > segment.width)

        val closing = menuFlight { rule.runOnUiThread { back.onBackPressed() } }
        assertBounds("it ends on the segment", segment, closing.last(), tolerance = 2f)
        assertFalse(app.viewModel.menuOpen.value)
    }
}
