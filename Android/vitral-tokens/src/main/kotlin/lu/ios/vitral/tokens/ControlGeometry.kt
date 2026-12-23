package lu.ios.vitral.tokens

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max

/** The geometry of a dial: angles in degrees, clockwise from twelve o'clock. */
public object DialGeometry {
    /** The angle [fraction] (0..1) points at, between [start] and [end]. */
    public fun angleFor(fraction: Double, start: Double, end: Double): Double = start + (end - start) * fraction

    /** The angle of a point [dx], [dy] from the centre (y down), −180..180. */
    public fun angleOf(dx: Double, dy: Double): Double = atan2(dx, -dy) * 180 / PI

    /** The fraction a touch at [angle] asks for; in the gap between the ends, the nearer end. */
    public fun fractionAt(angle: Double, start: Double, end: Double): Double {
        val sweep = end - start
        val along = ((angle - start) % 360).let { if (it < 0) it + 360 else it }
        return when {
            along <= sweep -> along / sweep
            along - sweep < 360 - along -> 1.0
            else -> 0.0
        }
    }

    /** The turn between two angles the short way round, −180..180, for an endless dial. */
    public fun turn(from: Double, to: Double): Double = ((to - from) % 360).let {
        when {
            it > 180 -> it - 360
            it < -180 -> it + 360
            else -> it
        }
    }
}

/**
 * The geometry of a track a thumb slides along: positions measured from the track's start, where the
 * thumb's centre can travel between half a thumb from each end. Any one unit, dp or pixels.
 */
public object TrackGeometry {
    /** How far the thumb's centre travels. */
    public fun travel(length: Double, thumb: Double): Double = max(length - thumb, 1.0)

    /** Where the thumb's centre is for [fraction]; [reversed] runs the values the other way. */
    public fun positionOf(fraction: Double, length: Double, thumb: Double, reversed: Boolean): Double =
        thumb / 2 + travel(length, thumb) * (if (reversed) 1 - fraction else fraction)

    /** The fraction a touch at [position] asks for. */
    public fun fractionAt(position: Double, length: Double, thumb: Double, reversed: Boolean): Double =
        ((position - thumb / 2) / travel(length, thumb)).coerceIn(0.0, 1.0).let { if (reversed) 1 - it else it }

    /** [fraction], pulled onto the nearest of [detents] when within [reach] of it. */
    public fun snap(fraction: Double, detents: List<Double>, reach: Double = 0.025): Double =
        detents.minByOrNull { abs(it - fraction) }?.takeIf { abs(it - fraction) <= reach } ?: fraction
}
