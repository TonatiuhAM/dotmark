package dev.tonatiuham.dotmark.ui.morph

/** Values of the morphs of spec 18 that are not a spring nor a fade of spec 01 section 8. */
internal object MorphTokens {
    /**
     * The scale of the "short scale" (spec 18 section 3.5): what a surface with no origin in sight opens from and closes
     * to. Chosen by the user on the Z Fold on 2026-12-09 (ADR-238).
     */
    const val FADE_SCALE: Float = 0.92f

    /** The scrim over what is behind an open surface (ADR-167, ADR-223), which blurs nothing (ADR-238). */
    const val SCRIM_ALPHA: Float = 0.32f

    /** The part of the expansion the content of a surface starts to appear at (spec 18 sections 3.2 and 4.3). */
    private const val CONTENT_FROM: Float = 0.5f

    /** The part of the expansion a text field waits for to ask for the focus, so the keyboard does not move the flight. */
    const val FOCUS_FROM: Float = 0.6f

    /**
     * The part of a close that a whole back gesture goes through (spec 18 section 3.5). It is a part of its time, and a
     * spring does most of its way early. To be felt on the Fold in plan 05.1-21.
     */
    const val BACK_SEEK_MAX: Float = 0.25f

    /** How long a panel that has written waits for the list to show it, in milliseconds, before it closes without a card. */
    const val CARD_WAIT_MS: Long = 100L

    /** How far apart the options of an anchored surface appear (spec 18 section 3.2). */
    const val STAGGER_MS: Int = 25

    /**
     * What half of an expansion takes, in milliseconds: the first option of an anchored surface waits for it to appear, and
     * all of them leave in it. To be felt on the Fold in plan 05.1-14.
     */
    const val HALF_WAY_MS: Int = 100

    /** How far the icon of an origin turns while it fades, in degrees (spec 18 section 4.3). */
    const val ICON_TURN: Float = 45f

    /** Over what flies: the controls of a list under a day that does. */
    const val CONTROLS_Z: Float = 0.25f

    /** Over everything else that flies: an origin that [morphSource] fades over its surface, and what travels over both. */
    const val FADING_ORIGIN_Z: Float = 0.5f
    const val ELEMENT_Z: Float = 1f

    /** Over those: a surface that fades over one that morphs. */
    const val LIFTED_Z: Float = 2f

    /** The alpha of the content of a surface at [progress] of its expansion (0 at its origin's size, 1 at its own). */
    fun contentAlpha(progress: Float): Float = ((progress - CONTENT_FROM) / (1f - CONTENT_FROM)).coerceIn(0f, 1f)

    /** How much is left at [progress] of what the origin shows: all of it at its size, nothing once the content appears. */
    fun faceAlpha(progress: Float): Float = (1f - progress / CONTENT_FROM).coerceIn(0f, 1f)
}
