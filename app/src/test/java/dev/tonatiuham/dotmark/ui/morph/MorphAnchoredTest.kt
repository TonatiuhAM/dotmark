package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import android.provider.Settings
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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.TagFilterSheet
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassParams
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.glass.LocalGlassBackend
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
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
import java.time.YearMonth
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
private const val FILTER = "Aplicar filtro"
private const val OUTER_SCREEN = "w411dp-h891dp"
private const val INNER_SCREEN = "w933dp-h704dp"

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

    private fun launch(
        leftHanded: Boolean = false,
        glass: GlassBackend? = null,
        layout: PaneLayout = PaneLayout.ONE,
        tasks: List<String> = (1..30).map { "\$CASA: tarea $it" },
    ) {
        app = rule.launchApp(folder, layout, leftHanded, glass, tasks)
    }

    private fun window(): Rect = rule.onRoot().fetchSemanticsNode().boundsInRoot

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
     * How much of each of the [options] of the surface titled [title] is seen in each frame of an opening, and how far it has
     * grown. [surface] composes it, open or not, and [options] are where they are once it is open. Its origin is where the
     * surface rests and [narrower] or lower, so nothing but the options changes place.
     */
    private fun optionFrames(
        key: MorphKey,
        title: String,
        reduceMotion: Boolean,
        narrower: Boolean,
        options: () -> List<Rect>,
        surface: @Composable (open: Boolean) -> Unit,
    ): List<Pair<Float, List<Float>>> {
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
                                        .morphSource(key, radius = 16.dp)
                                        .size(size),
                                )
                            }
                            surface(open)
                        }
                    }
                }
            }
        }
        rule.runOnUiThread { open = true }
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(title))
        val areas = options()
        rule.runOnUiThread { open = false }
        rule.waitForIdle()
        val small = if (narrower) rest.copy(right = rest.left + rest.width * 0.75f) else rest.copy(bottom = rest.top + rest.height * 0.75f)
        rule.runOnUiThread { origin = small }
        rule.waitForIdle()

        fun size(bounds: Rect) = bounds.width + bounds.height
        val frames = rule.eachFrame(change = { rule.runOnUiThread { open = true } }) {
            rule.surfaceBounds(title)?.let { bounds ->
                val picture = windowPixels(rule.activity)
                (size(bounds) - size(small)) / (size(rest) - size(small)) to
                    areas.map { area -> if (area.topLeft in bounds && area.bottomRight in bounds) picture.contrastIn(area) else 0f }
            }
        }.filterNotNull()
        assertBounds("it opens where it did", rest, checkNotNull(rule.surfaceBounds(title)))
        val whole = frames.last().second
        whole.forEach { assertTrue("every option is seen at the end: $whole", it > 0.2f) }
        return frames.map { (grown, seen) -> grown to seen.mapIndexed { i, option -> option / whole[i] } }
    }

    private fun rowFrames(reduceMotion: Boolean) = optionFrames(
        MorphKey.More,
        MENU,
        reduceMotion,
        narrower = true,
        options = {
            val rows = rule.onAllNodesWithTag(MORE_ENTRY_TAG).fetchSemanticsNodes().map { it.boundsInRoot }.sortedBy { it.top }
            assertEquals("there are three rows", 3, rows.size)
            rows.map { Rect(Offset(it.left + dp(24f), it.center.y), dp(12f)) }
        },
    ) { open -> MorePopover(open, Screen.Home, false, true, ThumbSide.End, onSelect = {}, onRitual = {}, onDismiss = {}) }

    private fun blockFrames(reduceMotion: Boolean, showDays: Boolean = false) = optionFrames(
        MorphKey.Filter,
        FILTER,
        reduceMotion,
        narrower = false,
        options = {
            // With the day part it is the first option, above «Incluir» (ADR-264 P-2).
            listOfNotNull(rule.onNodeWithText("Día").takeIf { showDays }?.fetchSemanticsNode()?.boundsInRoot) + listOf(
                rule.onNodeWithText("Incluir").fetchSemanticsNode().boundsInRoot,
                rule.onNodeWithText("Y (todos)").fetchSemanticsNode().boundsInRoot,
                rule.onNodeWithText("Excluir").fetchSemanticsNode().boundsInRoot,
                tagged(FILTER_GROUP_TAG),
                tagged(FILTER_APPLY_TAG),
            )
        },
    ) { open ->
        TagFilterSheet(
            listOf("CASA"), TagFilter(), false, { Color.White }, onApply = { _, _, _ -> }, onDismiss = {}, visible = open,
            showDays = showDays, today = java.time.LocalDate.of(2026, 12, 15), entryDays = emptyList(),
        )
    }

    /** When, in milliseconds, what goes from 0 to 1 in [seen] is half seen, between one frame and the next. */
    private fun halfSeenAt(seen: List<Float>): Float {
        val after = seen.indexOfFirst { it >= 0.5f }
        assertTrue("it is not seen at once: $seen", after > 0)
        return (after - 1 + (0.5f - seen[after - 1]) / (seen[after] - seen[after - 1])) * FRAME_MS
    }

    /** Each option is half seen 25 ms after the one before, and none is seen before the surface has grown half way. */
    private fun assertOneAfterAnother(frames: List<Pair<Float, List<Float>>>) {
        val times = frames.first().second.indices.map { option -> halfSeenAt(frames.map { it.second[option] }) }
        times.zipWithNext { before, after -> assertEquals("one after another: $times", STAGGER, after - before, 5f) }
        val early = frames.filter { it.first < 0.5f }
        assertTrue("there are frames under half way", early.size > 2)
        early.forEach { (grown, seen) -> assertTrue("$seen at $grown of the way", seen.all { it < 0.05f }) }
    }

    /** All the options are seen the same in every frame, and whole when the reduced fade ends. */
    private fun assertTogether(frames: List<Pair<Float, List<Float>>>) {
        frames.forEach { (_, seen) -> seen.forEach { assertEquals("all the same: $seen", seen.first(), it, 0.06f) } }
        val until = frames.indexOfFirst { (_, seen) -> seen.all { it > 0.98f } }
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        assertTrue("the fade takes $until frames", until in (fade - 3)..(fade + 2))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theRowsAppearOneAfterAnother25MillisecondsApart() = assertOneAfterAnother(rowFrames(reduceMotion = false))

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withReduceMotionTheRowsAppearTogether() = assertTogether(rowFrames(reduceMotion = true))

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
        repeat(8) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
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
        repeat(6) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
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
        repeat(6) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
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

    // ---- Filtros ----

    private fun tapFilter() {
        rule.onNodeWithContentDescription("Filtros").performClick()
    }

    private fun closeFilter() = rule.runOnUiThread { app.viewModel.closeFilter() }

    private fun filterFlight(change: () -> Unit): List<Rect> = flight(FILTER, change)

    private fun aroundTheFilter(): Map<String, Rect> = buildMap {
        put("the list", tagged(SHELL_LIST_TAG))
        put("the capsule", tagged(SECTION_CAPSULE_TAG))
        for (name in listOf("Configuración", "Agregar")) put(name, described(name))
    }

    private fun assertInsideTheWindow(filter: Rect) {
        val window = window()
        assertTrue("$filter is inside $window", filter.left >= 0f && filter.right <= window.right)
        assertTrue("$filter is inside $window", filter.top >= 0f && filter.bottom <= window.bottom - dp(8f) + 1f)
        assertTrue("at most 320 dp wide: ${filter.width}", filter.width <= dp(320f) + 0.5f)
        assertTrue("and as wide as what it shows needs: ${filter.width}", filter.width > dp(250f))
    }

    private fun assertTheFilterIsItsCircle(leftHanded: Boolean) {
        launch(leftHanded)
        val circle = described("Filtros")
        val around = aroundTheFilter()
        class Frame(val filter: Rect?, val around: Map<String, Rect>)
        fun frames(change: () -> Unit) = rule.eachFrame(change = change) { Frame(rule.surfaceBounds(FILTER), aroundTheFilter()) }

        val opening = frames(::tapFilter)
        val rest = checkNotNull(rule.surfaceBounds(FILTER))
        val closing = frames(::closeFilter)

        assertBounds("the first frame is the circle", circle, opening.mapNotNull { it.filter }.first())
        if (leftHanded) {
            assertEquals("its left edge is the circle's", circle.left, rest.left, 1f)
        } else {
            assertEquals("its right edge is the circle's", circle.right, rest.right, 1f)
        }
        assertEquals("its top is the circle's", circle.top, rest.top, 1f)
        assertInsideTheWindow(rest)
        assertBounds("the last frame is the circle", circle, closing.mapNotNull { it.filter }.last(), tolerance = 2f)
        assertNull("the filter is gone", rule.surfaceBounds(FILTER))
        for (frame in opening + closing) {
            for ((name, bounds) in frame.around) assertBounds("$name does not move", around.getValue(name), bounds)
        }
        assertBounds("the circle is back", circle, described("Filtros"))
    }

    @Test
    fun theFilterIsItsCircleGrown() = assertTheFilterIsItsCircle(leftHanded = false)

    @Test
    fun theFilterIsItsCircleGrownLeftHanded() = assertTheFilterIsItsCircle(leftHanded = true)

    @Test
    @Config(qualifiers = "w411dp-h440dp")
    fun overTheCapsuleTheFilterGrowsUp() {
        launch()
        val circle = described("Filtros")
        val capsule = tagged(SECTION_CAPSULE_TAG)
        assertEquals("the circles sit over the capsule", capsule.top - dp(12f), circle.bottom, 1f)

        val opening = filterFlight(::tapFilter)

        val rest = opening.last()
        assertBounds("the first frame is the circle", circle, opening.first())
        assertEquals("its bottom is the circle's", circle.bottom, rest.bottom, 1f)
        assertEquals("its right edge too", circle.right, rest.right, 1f)
        assertTrue("it grows up: $rest", rest.top < circle.top)
        assertInsideTheWindow(rest)
        rule.onNodeWithTag(FILTER_APPLY_TAG).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aFilterThatDoesNotFitScrollsInside() {
        launch(tasks = (1..90).map { "\$ETIQUETA$it: tarea" })

        rule.eachFrame(change = ::tapFilter) {}

        val rest = checkNotNull(rule.surfaceBounds(FILTER))
        assertInsideTheWindow(rest)
        assertEquals("it takes the room there is", window().bottom - dp(8f), rest.bottom, 1f)
        rule.onNodeWithTag(FILTER_APPLY_TAG).performScrollTo().assertIsDisplayed()
        assertBounds("what scrolls is inside", rest, checkNotNull(rule.surfaceBounds(FILTER)))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theBlocksOfTheFilterAppearOneAfterAnother25MillisecondsApart() = assertOneAfterAnother(blockFrames(reduceMotion = false))

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withReduceMotionTheBlocksOfTheFilterAppearTogether() = assertTogether(blockFrames(reduceMotion = true))

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withTheDayPartTheSixOptionsOfTheFilterAppearOneAfterAnother25MillisecondsApart() {
        val frames = blockFrames(reduceMotion = false, showDays = true)

        assertEquals("the day, the four blocks and the button", 6, frames.first().second.size)
        assertOneAfterAnother(frames)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withTheDayPartAndReduceMotionTheOptionsAppearTogether() = assertTogether(blockFrames(reduceMotion = true, showDays = true))

    private fun includeCasa() = rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA")

    @Test
    fun aTapOnTheScrimWhileTheFilterClosesPutsItsDraftBack() {
        launch()
        rule.eachFrame(change = ::tapFilter) {}
        val rest = checkNotNull(rule.surfaceBounds(FILTER))
        includeCasa().performClick()
        rule.waitForIdle()
        val id = app.viewModel.filterSheet.value?.id
        fun tap() = rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(bottomLeft + Offset(4f, -4f))
            up()
        }
        rule.mainClock.autoAdvance = false
        tap()
        repeat(6) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
        assertTrue("it is closing", checkNotNull(rule.surfaceBounds(FILTER)).width < rest.width - 1f)

        tap()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertEquals("it is the same one", id, app.viewModel.filterSheet.value?.id)
        assertBounds("at its place", rest, checkNotNull(rule.surfaceBounds(FILTER)))
        includeCasa().assertIsOn()
        rule.runOnUiThread { app.viewModel.closeFilter() }
        rule.waitForIdle()
        tapFilter()
        rule.waitForIdle()
        includeCasa().assertIsOff()
    }

    // ---- The calendar of the day part inside the popover (ADR-264 D-15, P-10) ----

    private val dayToggleTag = FILTER_DAY_TAG_PREFIX + "calendar"

    /** On the inner screen there is no circle: the filter is opened from the model, in the corner of its pane. */
    private fun openFilterFromTheModel() = rule.runOnUiThread { app.viewModel.openFilter() }

    private fun dayToggle() = rule.onNodeWithTag(dayToggleTag)

    private fun firstCellOfThisMonth() = DAY_RANGE_DAY_TAG_PREFIX + YearMonth.from(app.viewModel.today.value).atDay(1)

    private fun assertInside(what: String, bounds: Rect, surface: Rect) {
        assertTrue("$what is inside the surface: $bounds in $surface", bounds.top >= surface.top - 1f && bounds.bottom <= surface.bottom + 1f)
    }

    @Test
    @Config(qualifiers = "w933dp-h300dp")
    fun unfoldingTheCalendarInAPopoverThatDoesNotFitScrollsTheRowAndTheFirstWeeksIntoViewAndTheSurfaceDoesNotChange() {
        // A 284 dp popover: the row at 108 dp and the two first weeks under it end past its bottom edge until it scrolls.
        launch(layout = PaneLayout.TWO)
        rule.eachFrame(change = ::openFilterFromTheModel) {}
        val rest = checkNotNull(rule.surfaceBounds(FILTER))
        val rowBefore = tagged(dayToggleTag)

        dayToggle().performClick()
        rule.waitForIdle()

        val surface = checkNotNull(rule.surfaceBounds(FILTER))
        assertBounds("the popover does not change size", rest, surface)
        assertInside("the row", tagged(dayToggleTag), surface)
        assertInside("the first week", tagged(firstCellOfThisMonth()), surface)
        assertTrue("it scrolled to bring them: ${tagged(dayToggleTag)} from $rowBefore", tagged(dayToggleTag).top < rowBefore.top)
    }

    @Test
    @Config(qualifiers = "w933dp-h300dp")
    fun withReduceMotionTheCalendarArrivesInViewWithNoScrollAnimation() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launch(layout = PaneLayout.TWO)
        rule.eachFrame(change = ::openFilterFromTheModel) {}
        val rowBefore = tagged(dayToggleTag)

        val tops = rule.eachFrame(change = { dayToggle().performClick() }) { tagged(dayToggleTag).top }

        // The row stays where it is, then goes once to its place: no frame in between.
        assertEquals("the row only jumps once: $tops", 2, tops.distinct().size)
        assertEquals(rowBefore.top, tops.first(), 1f)
        val surface = checkNotNull(rule.surfaceBounds(FILTER))
        assertInside("the row", tagged(dayToggleTag), surface)
        assertInside("the first week", tagged(firstCellOfThisMonth()), surface)
    }

    @Test
    fun aPopoverClosedAndPutBackKeepsTheDayOfItsDraft() {
        launch()
        rule.eachFrame(change = ::tapFilter) {}
        val rest = checkNotNull(rule.surfaceBounds(FILTER))
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").performClick()
        rule.waitForIdle()
        val id = app.viewModel.filterSheet.value?.id
        fun tap() = rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(bottomLeft + Offset(4f, -4f))
            up()
        }
        rule.mainClock.autoAdvance = false
        tap()
        repeat(6) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
        assertTrue("it is closing", checkNotNull(rule.surfaceBounds(FILTER)).width < rest.width - 1f)

        tap()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertEquals("it is the same one", id, app.viewModel.filterSheet.value?.id)
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").assertIsSelected()
        rule.onNodeWithText("Quitar día").assertIsDisplayed()
        // Nothing was applied by closing it, and a new opening starts again with no day.
        assertNull(app.viewModel.views.value.values.firstNotNullOfOrNull { it.days })
        rule.runOnUiThread { app.viewModel.closeFilter() }
        rule.waitForIdle()
        tapFilter()
        rule.waitForIdle()
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").assertIsNotSelected()
    }

    @Test
    fun applyingTheFilterShrinksItToItsCircle() {
        launch(tasks = listOf("\$CASA: una", "otra"))
        val circle = described("Filtros")
        rule.eachFrame(change = ::tapFilter) {}
        includeCasa().performClick()
        rule.waitForIdle()

        val closing = filterFlight { rule.onNodeWithTag(FILTER_APPLY_TAG).performClick() }

        assertBounds("it ends on the circle", circle, closing.last(), tolerance = 2f)
        assertEquals(setOf("CASA"), app.viewModel.views.value.values.single { it.filter.isActive }.filter.included)
    }

    /** Where the filter opens with no circle: the corner of its pane under the status bar, on the side of the thumb. */
    private fun assertInTheCornerOfThePane(filter: Rect, leftHanded: Boolean) {
        val pane = tagged(CONTENT_PANE_TAG)
        assertEquals("under the status bar", pane.top + dp(8f), filter.top, 1f)
        if (leftHanded) {
            assertEquals("18 dp from the left", pane.left + dp(18f), filter.left, 1f)
        } else {
            assertEquals("18 dp from the right", pane.right - dp(18f), filter.right, 1f)
        }
        assertTrue("inside its pane", filter.left >= pane.left && filter.right <= pane.right)
        assertTrue("at most 320 dp wide", filter.width <= dp(320f) + 0.5f)
    }

    private fun assertFadesInTheCornerOfThePane(leftHanded: Boolean) {
        launch(leftHanded, layout = PaneLayout.TWO)

        val opening = filterFlight { rule.runOnUiThread { app.viewModel.openFilter() } }

        val rest = checkNotNull(rule.surfaceBounds(FILTER))
        assertInTheCornerOfThePane(rest, leftHanded)
        assertFades(opening, rest)
        assertFades(filterFlight(::closeFilter), rest)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun withNoCircleTheFilterFadesInTheCornerOfItsPane() = assertFadesInTheCornerOfThePane(leftHanded = false)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun withNoCircleTheFilterFadesInTheCornerOfItsPaneLeftHanded() = assertFadesInTheCornerOfThePane(leftHanded = true)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun unfoldedWithTheFilterOpenItStaysWithItsDraftAndClosesWithTheFade() {
        launch()
        rule.eachFrame(change = ::tapFilter) {}
        includeCasa().performClick()
        rule.waitForIdle()

        rule.runOnUiThread { app.layout = PaneLayout.TWO }
        rule.waitForIdle()

        includeCasa().assertIsOn()
        val rest = checkNotNull(rule.surfaceBounds(FILTER))
        assertInTheCornerOfThePane(rest, leftHanded = false)
        assertFades(filterFlight(::closeFilter), rest)
        assertNull("nothing is left of it", rule.surfaceBounds(FILTER))
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun foldedWithTheFilterOpenItIsBesideItsCircleAndClosesOnIt() {
        launch(layout = PaneLayout.TWO)
        rule.runOnUiThread { app.viewModel.openFilter() }
        rule.waitForIdle()

        rule.runOnUiThread { app.layout = PaneLayout.ONE }
        rule.waitForIdle()

        val circle = described("Filtros")
        val rest = checkNotNull(rule.surfaceBounds(FILTER))
        assertEquals("its right edge is the circle's", circle.right, rest.right, 1f)
        assertEquals("its top is the circle's", circle.top, rest.top, 1f)
        assertBounds("it closes on it", circle, filterFlight(::closeFilter).last(), tolerance = 2f)
    }

    /** ADR-177: a file that is not valid UTF-8 is read-only, and its list is empty. */
    @Test
    fun inAReadOnlyFileTheFilterOpensFromItsCircleOverTheEmptyList() {
        launch()
        val bytes = app.file.readBytes() + byteArrayOf(0xE9.toByte(), '\n'.code.toByte())
        app.file.writeBytes(bytes)
        rule.runOnUiThread { app.viewModel.retry() }
        rule.waitUntil(5_000) { app.viewModel.repositoryState.value is RepositoryState.ReadOnly }
        rule.waitForIdle()
        val circle = described("Filtros")

        val opening = filterFlight(::tapFilter)

        assertBounds("the first frame is the circle", circle, opening.first())
        assertEquals("its top is the circle's", circle.top, opening.last().top, 1f)
        rule.onNodeWithTag(FILTER_APPLY_TAG).performClick()
        rule.waitForIdle()
        assertArrayEquals("nothing is written", bytes, app.file.readBytes())
    }

    @Test
    fun aDragOverTheScrimOfTheFilterClosesNothing() {
        launch()
        val title = tagged(SHELL_TITLE_TAG)
        rule.eachFrame(change = ::tapFilter) {}

        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(bottomLeft + Offset(4f, -4f))
            repeat(10) { moveBy(Offset(0f, -20f)) }
            up()
        }
        rule.waitForIdle()

        assertTrue("it is open", app.viewModel.filterSheet.value != null)
        assertBounds("the list did not scroll", title, tagged(SHELL_TITLE_TAG))
    }
}
