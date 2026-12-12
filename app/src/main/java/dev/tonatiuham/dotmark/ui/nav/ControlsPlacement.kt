package dev.tonatiuham.dotmark.ui.nav

/**
 * Where the one-pane Configuración and Filtros circles go (spec 17 §3.2 and §6): at the top, level with the screen title
 * ([TOP], ADR-250 (b)), just above
 * the capsule in the bottom column ([ABOVE_CAPSULE], ADR-231) or nowhere ([HIDDEN], ADR-232).
 */
enum class ControlsPlacement { TOP, ABOVE_CAPSULE, HIDDEN }

// The geometry of the one-pane controls in dp (UI-SPEC "One pane (closed screen): the floating controls", D12, D14).

/** A Configuración or Filtros circle is 52 x 52 dp (spec 17 §3.2, answer 14 a). */
internal const val CIRCLE_SIZE_DP = 52f

/** The gap between the two circles, `space.md` (`Spacing.md`). */
internal const val CIRCLE_GAP_DP = 12f

/** The screen title block: the 28 sp `titleLarge` line plus `space.md` above and below (UI-SPEC P-3). */
internal const val TITLE_BLOCK_DP = 52f

/** The section capsule: four 52 dp segments (D14). */
internal const val CAPSULE_HEIGHT_DP = 4 * 52f

/** The gap between the capsule and the "+", and between Filtros and the capsule when stacked (`space.md`). */
internal const val STACK_GAP_DP = 12f

/** The "+" (`AddButtonSize`) and its `space.lg` margin from the bottom (ADR-222 (d), unchanged). */
internal const val ADD_SIZE_DP = 56f
internal const val ADD_MARGIN_DP = 16f

/**
 * Decides where the circles go in a one-pane window [windowHeightDp] tall, with the list starting at [listTopDp] (the
 * status-bar inset or the bottom of the banners, `Shell`'s `listTop`) and a navigation bar [navBarDp] tall. The capsule's
 * top is `capsuleTop = windowHeight - navBar - 16 - 56 - 12 - 208` (the "+" margin and size, the stack gap and the capsule).
 *
 * - [ControlsPlacement.TOP] when `listTop + 52 + 52 + 12 + 52 <= capsuleTop`: the title block and the two circles with
 *   their gap end above the capsule (ADR-231 (a)). The circles now sit level with the title (ADR-250 (b)); the band is kept
 *   as it was, since a test of the circles alone would leave no window for [ControlsPlacement.ABOVE_CAPSULE].
 * - [ControlsPlacement.ABOVE_CAPSULE] otherwise, when `capsuleTop - 12 - 52 - 12 - 52 >= listTop`: Configuración, gap,
 *   Filtros and gap fit between the list top and the capsule (ADR-231).
 * - [ControlsPlacement.HIDDEN] otherwise: not even the stacked column fits (below about 470 dp), so only the capsule and the
 *   "+" show; the circles come back when the window grows (ADR-232, which amends ADR-231 (a)).
 *
 * Pure dp arithmetic, so the bands are JVM tests (RESEARCH Pattern 5, Pitfall 9).
 */
fun controlsPlacement(windowHeightDp: Float, listTopDp: Float, navBarDp: Float): ControlsPlacement {
    val capsuleTop = windowHeightDp - navBarDp - ADD_MARGIN_DP - ADD_SIZE_DP - STACK_GAP_DP - CAPSULE_HEIGHT_DP
    val circles = CIRCLE_SIZE_DP + CIRCLE_GAP_DP + CIRCLE_SIZE_DP
    return when {
        listTopDp + TITLE_BLOCK_DP + circles <= capsuleTop -> ControlsPlacement.TOP
        capsuleTop - STACK_GAP_DP - circles >= listTopDp -> ControlsPlacement.ABOVE_CAPSULE
        else -> ControlsPlacement.HIDDEN
    }
}
