package app.p3rl.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import kotlin.math.PI

/** Timeline helpers: everything on the Stats Up screen is a pure function of the elapsed time in ms. */
internal object Motion {
    val OutCubic = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
    val InCubic = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)
    val InOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    val InQuad = CubicBezierEasing(0.11f, 0f, 0.5f, 0f)

    /** Overshoots past the end and settles back: slabs and rows sliding in. */
    val Overshoot = CubicBezierEasing(0.2f, 1.4f, 0.4f, 1f)

    /** Gentler overshoot for pops and stamps. */
    val Back = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

    /** 0..1 progress of a segment that starts at [start] ms and lasts [dur] ms. */
    fun seg(t: Float, start: Float, dur: Float): Float = ((t - start) / dur).coerceIn(0f, 1f)

    fun eased(t: Float, start: Float, dur: Float, e: Easing): Float = e.transform(seg(t, start, dur))

    fun lerp(a: Float, b: Float, f: Float): Float = a + (b - a) * f

    const val DEG = (PI / 180.0).toFloat()
}
