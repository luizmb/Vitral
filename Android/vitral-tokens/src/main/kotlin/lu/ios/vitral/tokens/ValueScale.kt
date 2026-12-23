package lu.ios.vitral.tokens

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * The values a control can take: a range, an optional step, how many decimal places they keep, and
 * how they spread along the control (the [taper]). Plain maths, so the code that owns the value can
 * use the same functions the control does. It writes nothing: how a value reads is the app's.
 *
 * Values are `Double`: a gain or a frequency needs more digits than a `Float` keeps.
 *
 * @property range the lowest and highest values.
 * @property step values land on multiples of it from the lowest; `null` for any value.
 * @property precision decimal places kept.
 */
@Immutable
public data class ValueScale(
    val range: ClosedFloatingPointRange<Double> = 0.0..1.0,
    val step: Double? = null,
    val precision: Int = 2,
    val taper: Taper = Taper.Linear,
) {
    /** How values spread along the control. */
    public sealed interface Taper {
        /** Evenly. */
        public data object Linear : Taper

        /** By ratio, as hearing and frequency go (needs a range above zero; otherwise linear). */
        public data object Logarithmic : Taper

        /** Bunched at the low end for an [exponent] above 1, at the high end below 1. */
        public data class Power(val exponent: Double) : Taper

        /**
         * Straight lines between [points], for a travel shaped exactly (a desk's gain fader). The
         * values rise with the fractions; past the first and last points the control holds theirs.
         */
        public data class Breakpoints(val points: List<Breakpoint>, val measure: Measure = Measure.Value) : Taper
    }

    /** A [value] at a place along the control, [fraction] 0..1 from the lowest. */
    public data class Breakpoint(val fraction: Double, val value: Double)

    /** What a taper's breakpoints are written in. */
    public enum class Measure {
        /** The values themselves. */
        Value,

        /**
         * Decibels of a gain (1 for unity): the values are gains, the breakpoints decibels. The first
         * breakpoint is the floor: at or below it, silence (0).
         */
        Decibels,
    }

    private val lower get() = range.start
    private val upper get() = range.endInclusive
    private val span get() = upper - lower

    /** Where [value] sits along the control, 0..1. */
    public fun fractionOf(value: Double): Double = tapered(clamped(value))

    /** The value at [fraction] (0..1) along the control, on a step and rounded to the precision. */
    public fun valueAt(fraction: Double): Double = snap(untapered(min(max(fraction, 0.0), 1.0)))

    /** [value] within the range, on a step, rounded to the precision. */
    public fun snap(value: Double): Double = rounded(clamped(onStep(value)))

    /** [value] moved [steps] steps (a step, or a hundredth of the range without one). */
    public fun stepped(value: Double, steps: Int): Double = snap(value + steps * (step ?: (span / 100)))

    /** The value after dragging [distance] along a control [length] long from [start]. */
    public fun dragged(start: Double, distance: Double, length: Double): Double =
        valueAt(fractionOf(start) + distance / max(length, 1.0))

    /** Values for marks: each step when there are at most [limit], otherwise [limit] spread evenly. */
    public fun marks(limit: Int = 11): List<Double> {
        val count = max(limit, 2)
        val interval = step?.takeIf { it > 0 }
        return if (interval != null && span / interval <= limit - 1) {
            (0..Math.round(span / interval).toInt()).map { rounded(lower + it * interval) }
        } else {
            (0 until count).map { valueAt(it.toDouble() / (count - 1)) }
        }
    }

    /** Values for marks every [interval] from the lowest to the highest. */
    public fun marksEvery(interval: Double): List<Double> =
        if (interval > 0) (0..floor(span / interval + 1e-9).toInt()).map { rounded(lower + it * interval) } else listOf(lower, upper)

    private fun clamped(value: Double) = min(max(value, lower), upper)

    private fun linearFraction(value: Double) = if (span == 0.0) 0.0 else (value - lower) / span

    private fun tapered(value: Double): Double = when {
        taper is Taper.Logarithmic && lower > 0 -> ln(value / lower) / ln(upper / lower)
        taper is Taper.Power && taper.exponent > 0 -> linearFraction(value).pow(1 / taper.exponent)
        taper is Taper.Breakpoints && taper.points.size > 1 -> taper.fractionOf(value)
        else -> linearFraction(value)
    }

    private fun untapered(fraction: Double): Double = when {
        taper is Taper.Logarithmic && lower > 0 -> lower * (upper / lower).pow(fraction)
        taper is Taper.Power && taper.exponent > 0 -> lower + span * fraction.pow(taper.exponent)
        taper is Taper.Breakpoints && taper.points.size > 1 -> taper.valueAt(fraction)
        else -> lower + span * fraction
    }

    private fun onStep(value: Double) =
        step?.takeIf { it > 0 }?.let { lower + roundedHalfAway((value - lower) / it) * it } ?: value

    private fun rounded(value: Double) = 10.0.pow(precision).let { roundedHalfAway(value * it) / it }

    public companion object {
        /** The gain [decibels] stands for: 1 at 0 dB, 2 at about +6, silence (0) at −∞. */
        public fun gainOf(decibels: Double): Double = 10.0.pow(decibels / 20)

        /** The decibels [gain] stands for: 0 at 1, about +6 at 2, −∞ at silence. */
        public fun decibelsOf(gain: Double): Double = if (gain > 0) 20 * log10(gain) else Double.NEGATIVE_INFINITY

        /** The decimal places [interval] needs to be written: 0 for 1, 1 for 0.5, 2 for 0.25. */
        public fun decimalsOf(interval: Double): Int = (0..6).firstOrNull { places ->
            (interval * 10.0.pow(places)).let { abs(roundedHalfAway(it) - it) < 1e-9 }
        } ?: 6

        /**
         * A mixing desk's gain fader: gains from silence to [headroom] decibels above unity, unity
         * [unity] of the way up, the [working] decibels below it over the next stretch down (where
         * most rides live), falling to [floor] decibels and then silence at the bottom.
         */
        public fun consoleGain(
            unity: Double = 2.0 / 3.0,
            headroom: Double = 20 * log10(2.0),
            working: Double = -12.0,
            floor: Double = -60.0,
            precision: Int = 4,
        ): ValueScale = ValueScale(
            range = 0.0..gainOf(headroom),
            precision = precision,
            taper = Taper.Breakpoints(
                listOf(Breakpoint(0.0, floor), Breakpoint(unity / 2, working), Breakpoint(unity, 0.0), Breakpoint(1.0, headroom)),
                Measure.Decibels,
            ),
        )
    }
}

private fun ValueScale.Taper.Breakpoints.fractionOf(value: Double): Double {
    val measured = if (measure == ValueScale.Measure.Decibels) ValueScale.decibelsOf(value) else value
    return points.zipWithNext().firstOrNull { (_, next) -> measured < next.value }?.let { (from, to) ->
        if (measured <= from.value) from.fraction else from.fraction + (to.fraction - from.fraction) * (measured - from.value) / (to.value - from.value)
    } ?: points.last().fraction
}

private fun ValueScale.Taper.Breakpoints.valueAt(fraction: Double): Double {
    val measured = points.zipWithNext().firstOrNull { (_, next) -> fraction < next.fraction }?.let { (from, to) ->
        if (fraction <= from.fraction) from.value else from.value + (to.value - from.value) * (fraction - from.fraction) / (to.fraction - from.fraction)
    } ?: points.last().value
    return when {
        measure == ValueScale.Measure.Value -> measured
        measured <= points.first().value -> 0.0
        else -> ValueScale.gainOf(measured)
    }
}

/** Rounds halves away from zero, as Swift does; `kotlin.math.round` rounds them to even. */
private fun roundedHalfAway(value: Double): Double = if (value < 0) -floor(-value + 0.5) else floor(value + 0.5)
