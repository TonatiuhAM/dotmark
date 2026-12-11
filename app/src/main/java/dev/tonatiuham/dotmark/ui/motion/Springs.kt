package dev.tonatiuham.dotmark.ui.motion

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable

/** A spring as spec 01 section 8 states it: damping ratio (zeta) and stiffness (k). */
data class SpringToken(val dampingRatio: Float, val stiffness: Float)

/** `spring.*` tokens of spec 01 section 8 (ADR-106). */
object Springs {
    /** Screen and menu transitions. */
    val smooth = SpringToken(dampingRatio = 1.00f, stiffness = 157.9f)

    /** No moment is mapped to it yet in spec 01 section 8. */
    val snappy = SpringToken(dampingRatio = 0.85f, stiffness = 157.9f)

    /** The floating controls hiding and returning, and row repositioning. */
    val bouncy = SpringToken(dampingRatio = 0.70f, stiffness = 157.9f)

    /** Response to a press. */
    val press = SpringToken(dampingRatio = 0.90f, stiffness = 987.0f)

    /** `spring.morph.open` (ADR-236): everything that opens, about 400 ms with a light bounce (spec 18). */
    val morphOpen = SpringToken(dampingRatio = 0.80f, stiffness = 247f)

    /** `spring.morph.close` (ADR-236): everything that closes, about 280 ms with no bounce (spec 18). */
    val morphClose = SpringToken(dampingRatio = 1.00f, stiffness = 504f)

    /** Every spring when reduce motion is on. */
    val reduced = SpringToken(dampingRatio = 1.00f, stiffness = 322.3f)
}

/** `motion.*` and `press.*` tokens of spec 01 section 8 (ADR-106, ADR-229). */
object MotionTokens {
    /** `motion.fade`, in milliseconds. */
    const val FADE_MS: Int = 180

    /** `motion.fade.reduced`, in milliseconds. */
    const val FADE_REDUCED_MS: Int = 150

    /** `press.scale`. */
    const val PRESS_SCALE: Float = 0.96f

    /**
     * `press.scale.control` (ADR-229, spec 17 section 4.3): the press scale of the navigation controls only, that is
     * the capsule segments, the Filtros and Configuracion circles, the "+", the "Mas" options and the sidebar gear.
     * Every other glass button keeps [PRESS_SCALE].
     */
    const val PRESS_SCALE_CONTROL: Float = 0.92f

    /** `press.brighten`, added alpha on the rim and tint. */
    const val PRESS_BRIGHTEN: Float = 0.10f

    /** `motion.overscroll`: the `c` of the iOS rubber band. */
    const val OVERSCROLL_RESISTANCE: Float = 0.55f
}

/** This token as a Compose spring, or `Springs.reduced` when [reduce] is true. */
fun <T> SpringToken.spec(reduce: Boolean): SpringSpec<T> {
    val effective = if (reduce) Springs.reduced else this
    return spring(dampingRatio = effective.dampingRatio, stiffness = effective.stiffness)
}

/** [token] as a spring that already honours [LocalReduceMotion]. */
@Composable
fun <T> motionSpring(token: SpringToken): SpringSpec<T> = token.spec(LocalReduceMotion.current)
