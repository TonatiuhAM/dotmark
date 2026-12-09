package dev.tonatiuham.dotmark.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The short-window rule of the one-pane circles (spec 17 §3.2 and §6, ADR-231, ADR-232; UI-SPEC "Short window" and
 * "Window too short even for the stacked column"). With the capsule's top at `h - navBar - 16 - 56 - 12 - 208`, the circles
 * stay under the title (TOP) while `listTop + 52 + 52 + 12 + 52` is at most that top, move just above the capsule
 * (ABOVE_CAPSULE) while `capsuleTop - 12 - 52 - 12 - 52` is at least `listTop`, and hide (HIDDEN) below that.
 */
class ControlsPlacementTest {
    /** The height at which the circles under the title end exactly at the capsule's top: 24 + 168 + 292. */
    private val topBoundary = 484f

    /** The height at which the stacked column (Configuración, gap, Filtros, gap) starts exactly at listTop: 24 + 128 + 292. */
    private val aboveBoundary = 444f

    @Test
    fun atTheBoundaryHeightTheCirclesStayUnderTheTitle() {
        assertEquals(ControlsPlacement.TOP, controlsPlacement(topBoundary, listTopDp = 24f, navBarDp = 0f))
    }

    @Test
    fun oneDpBelowTheTopBoundaryTheCirclesMoveAboveTheCapsule() {
        assertEquals(ControlsPlacement.ABOVE_CAPSULE, controlsPlacement(topBoundary - 1f, listTopDp = 24f, navBarDp = 0f))
    }

    @Test
    fun atTheStackedBoundaryHeightTheCirclesStillFitAboveTheCapsule() {
        assertEquals(ControlsPlacement.ABOVE_CAPSULE, controlsPlacement(aboveBoundary, listTopDp = 24f, navBarDp = 0f))
    }

    @Test
    fun oneDpBelowTheStackedBoundaryTheCirclesHide() {
        assertEquals(ControlsPlacement.HIDDEN, controlsPlacement(aboveBoundary - 1f, listTopDp = 24f, navBarDp = 0f))
    }

    @Test
    fun theOuterScreenInPortraitKeepsTheCirclesUnderTheTitle() {
        assertEquals(ControlsPlacement.TOP, controlsPlacement(751.2f, listTopDp = 24f, navBarDp = 0f))
    }

    @Test
    fun theOuterScreenInLandscapeStacksTheCirclesAboveTheCapsule() {
        assertEquals(ControlsPlacement.ABOVE_CAPSULE, controlsPlacement(475.4f, listTopDp = 24f, navBarDp = 0f))
    }

    @Test
    fun aSplitScreenHalfHidesTheCircles() {
        assertEquals(ControlsPlacement.HIDDEN, controlsPlacement(375f, listTopDp = 24f, navBarDp = 0f))
    }

    @Test
    fun aNavigationBarLowersTheCapsuleTopByItsHeight() {
        val navBar = 48f
        assertEquals(ControlsPlacement.TOP, controlsPlacement(topBoundary + navBar, listTopDp = 24f, navBarDp = navBar))
        assertEquals(ControlsPlacement.ABOVE_CAPSULE, controlsPlacement(topBoundary + navBar - 1f, listTopDp = 24f, navBarDp = navBar))
        assertEquals(ControlsPlacement.ABOVE_CAPSULE, controlsPlacement(aboveBoundary + navBar, listTopDp = 24f, navBarDp = navBar))
        assertEquals(ControlsPlacement.HIDDEN, controlsPlacement(aboveBoundary + navBar - 1f, listTopDp = 24f, navBarDp = navBar))
    }

    @Test
    fun aLowerListTopMovesBothBoundariesByTheSameAmount() {
        assertEquals(ControlsPlacement.TOP, controlsPlacement(topBoundary - 24f, listTopDp = 0f, navBarDp = 0f))
        assertEquals(ControlsPlacement.ABOVE_CAPSULE, controlsPlacement(topBoundary - 25f, listTopDp = 0f, navBarDp = 0f))
        assertEquals(ControlsPlacement.ABOVE_CAPSULE, controlsPlacement(aboveBoundary - 24f, listTopDp = 0f, navBarDp = 0f))
        assertEquals(ControlsPlacement.HIDDEN, controlsPlacement(aboveBoundary - 25f, listTopDp = 0f, navBarDp = 0f))
    }

    @Test
    fun growingTheWindowCrossesTheBandsInOrderAndShrinkingItCrossesThemInReverse() {
        val heights = (300..800).map { it.toFloat() }
        val growing = heights.map { controlsPlacement(it, listTopDp = 24f, navBarDp = 24f) }
        val expected = heights.map {
            when {
                it >= topBoundary + 24f -> ControlsPlacement.TOP
                it >= aboveBoundary + 24f -> ControlsPlacement.ABOVE_CAPSULE
                else -> ControlsPlacement.HIDDEN
            }
        }
        assertEquals("growing: HIDDEN, then ABOVE_CAPSULE, then TOP", expected, growing)
        val shrinking = heights.reversed().map { controlsPlacement(it, listTopDp = 24f, navBarDp = 24f) }
        assertEquals("shrinking crosses the same bands in reverse", expected.reversed(), shrinking)
        assertEquals("each band is reached once", listOf(ControlsPlacement.HIDDEN, ControlsPlacement.ABOVE_CAPSULE, ControlsPlacement.TOP), growing.distinct())
    }
}
