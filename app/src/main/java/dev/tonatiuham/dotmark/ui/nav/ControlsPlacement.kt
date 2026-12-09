package dev.tonatiuham.dotmark.ui.nav

/** Where the one-pane Configuración and Filtros circles go. */
enum class ControlsPlacement { TOP, ABOVE_CAPSULE, HIDDEN }

/** Signature only (RED). */
fun controlsPlacement(windowHeightDp: Float, listTopDp: Float, navBarDp: Float): ControlsPlacement = ControlsPlacement.HIDDEN
