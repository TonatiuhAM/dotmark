package dev.tonatiuham.dotmark.ui.morph

/** Values of the morphs of spec 18 that are not a spring nor a fade of spec 01 section 8. */
internal object MorphTokens {
    /**
     * The scale of the "short scale" (spec 18 section 3.5): what a surface with no origin in sight opens from and closes
     * to. A proposal: spec 18 section 8 leaves the amount to the user, who confirms it on the Fold in plan 05.1-21.
     */
    const val FADE_SCALE: Float = 0.92f

    /** The alpha of the content of a surface at [progress] of its expansion (0 at its origin's size, 1 at its own). */
    fun contentAlpha(progress: Float): Float = 1f
}
