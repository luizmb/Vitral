package lu.ios.vitral

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import lu.ios.vitral.tokens.DialGeometry
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.TrackGeometry
import lu.ios.vitral.tokens.ValueScale
import lu.ios.vitral.tokens.VitralColors

/** How a knob is turned. */
@Immutable
public sealed interface KnobDrag {
    /** Round the knob: it points where the finger is, and a tap sets it too, unless a double tap resets. */
    public data object Circular : KnobDrag

    /** Up and down, the finger free to leave the knob: [travel] from the lowest value to the highest. */
    public data class Vertical(val travel: Dp = 200.dp) : KnobDrag
}

/** What a [KnobStyle] draws. */
@Immutable
public class KnobState internal constructor(
    public val value: Double,
    /** Where the value sits, 0..1. */
    public val fraction: Float,
    public val scale: ValueScale,
    /** Where it points at the lowest value, in degrees clockwise from twelve o'clock. */
    public val startAngle: Float,
    /** And at the highest. */
    public val endAngle: Float,
    public val isDragging: Boolean,
    /** How a value reads: the knob's own. */
    public val valueText: (Double) -> String,
) {
    /** Where it points now. */
    public val angle: Float get() = angleOf(value)

    /** The angle [value]'s mark sits at. */
    public fun angleOf(value: Double): Float = DialGeometry.angleFor(scale.fractionOf(value), startAngle.toDouble(), endAngle.toDouble()).toFloat()
}

/** How a knob looks. Implement it to draw one entirely your own way; [GlassKnobStyle] is the default. */
@Stable
public interface KnobStyle {
    /** Draws the knob, filling [modifier]'s square. */
    @Composable
    public fun Content(state: KnobState, modifier: Modifier)
}

private val LocalKnobStyle = staticCompositionLocalOf<KnobStyle> { GlassKnobStyle() }

/** Draws every knob in [content] with [style] unless it's given its own: an amp panel's worth in one line. */
@Composable
public fun ProvideKnobStyle(style: KnobStyle, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalKnobStyle provides style, content = content)
}

/** What knobs are drawn with unless told otherwise. */
public object KnobDefaults {
    /** The style [ProvideKnobStyle] set, else glass. */
    @Composable
    @ReadOnlyComposable
    public fun style(): KnobStyle = LocalKnobStyle.current
}

/**
 * A knob to turn between the ends of [scale]. Size it with [modifier]; it stays square.
 *
 * ```
 * Knob(gain, onValueChange = { gain = it }, label = "Gain", valueText = ::decibels, Modifier.size(96.dp))
 * ```
 *
 * In a scrolling page [KnobDrag.Circular] takes any drag that starts on it.
 *
 * @param label what TalkBack calls it.
 * @param valueText how a value reads: the app's, in its locale.
 * @param startAngle where it points at the lowest value, in degrees clockwise from twelve o'clock.
 * @param detents values it's pulled onto when it passes near.
 * @param resetValue what a double tap returns it to; `null` for nothing.
 * @param onValueChangeFinished called when a change is over.
 */
@Composable
public fun Knob(
    value: Double,
    onValueChange: (Double) -> Unit,
    label: String,
    valueText: (Double) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scale: ValueScale = ValueScale(),
    drag: KnobDrag = KnobDrag.Circular,
    startAngle: Float = -135f,
    endAngle: Float = 135f,
    detents: List<Double> = emptyList(),
    resetValue: Double? = null,
    style: KnobStyle = KnobDefaults.style(),
    onValueChangeFinished: () -> Unit = {},
): Unit = Knob(
    value, label, valueText, writingEvents(resetValue, onValueChange, onValueChangeFinished), modifier, enabled, scale, drag, startAngle, endAngle, detents,
    resetsOnDoubleTap = resetValue != null, style,
)

/**
 * A knob that reports what happens to it as [ControlEvent]s and changes nothing itself, for a value
 * something else changes too.
 */
@Composable
public fun Knob(
    value: Double,
    label: String,
    valueText: (Double) -> String,
    onEvent: (ControlEvent) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scale: ValueScale = ValueScale(),
    drag: KnobDrag = KnobDrag.Circular,
    startAngle: Float = -135f,
    endAngle: Float = 135f,
    detents: List<Double> = emptyList(),
    resetsOnDoubleTap: Boolean = false,
    style: KnobStyle = KnobDefaults.style(),
) {
    var isDragging by remember { mutableStateOf(false) }
    val stops = detents.map(scale::fractionOf)
    fun snapped(fraction: Double) = scale.valueAt(TrackGeometry.snap(fraction, stops))
    val how = when (drag) {
        KnobDrag.Circular -> ControlDrag(null, tapSets = true) { _, _, now, size ->
            val angle = DialGeometry.angleOf((now.x - size.width / 2f).toDouble(), (now.y - size.height / 2f).toDouble())
            snapped(DialGeometry.fractionAt(angle, startAngle.toDouble(), endAngle.toDouble()))
        }
        is KnobDrag.Vertical -> ControlDrag(Orientation.Vertical, tapSets = false) { start, down, now, _ ->
            snapped(scale.fractionOf(start) + (down.y - now.y) / max(drag.travel.toPx(), 1f))
        }
    }
    Box(
        modifier
            .defaultMinSize(Sizes.HitTarget, Sizes.HitTarget)
            .aspectRatio(1f)
            .alpha(if (enabled) 1f else DISABLED)
            .continuousControl(value, scale, label, valueText(value), enabled, resetsOnDoubleTap, how, detents, { isDragging = it }, onEvent),
    ) { style.Content(KnobState(value, scale.fractionOf(value).toFloat(), scale, startAngle, endAngle, isDragging, valueText), Modifier.fillMaxSize()) }
}

/** What a glass knob's centre is made of. */
@Immutable
public sealed interface KnobFace {
    /** Glass all through. */
    public data object Glass : KnobFace

    /** One of Vitral's textures. */
    public data class Textured(val texture: Texture) : KnobFace

    /** A flat colour. */
    public data class Solid(val color: Color) : KnobFace

    /** Polished chrome, domed: a vintage amp's. */
    public data object Chrome : KnobFace
}

/** Where a glass knob's numbers go. */
public enum class KnobNumbers {
    None,

    /** On the face, just inside its edge. */
    Inside,

    /** Round the knob. */
    Outside,
}

/** What shows where a glass knob points. */
public enum class KnobPointer {
    /** A line from the edge towards the centre. */
    Line,

    /** A dot near the edge. */
    Dot,

    /** A raised bar across the whole knob: a chicken-head's. */
    Handle,

    /** A chrome bead standing out near the edge. */
    ChromeStud,

    /** A chrome dimple pressed in near the edge. */
    ChromeDimple,
}

/**
 * The glass knob: numbers, marks and an arc round a cap with a face and a pointer.
 *
 * @param faceSize how much of the cap the face covers, 0..1.
 * @param marks dashes round the knob, this many; 0 for none.
 * @param numberCount the most numbers written when there's no [numberInterval].
 * @param numberInterval a number every this much. It only labels the knob, which keeps its own step.
 * @param numberText how those numbers read; the knob's own when `null`.
 * @param showsArc an arc of the accent up to the value.
 * @param showsValue the value written under the knob.
 */
@Immutable
public data class GlassKnobStyle(
    val face: KnobFace = KnobFace.Glass,
    val faceSize: Float = 0.72f,
    val marks: Int = 0,
    val numbers: KnobNumbers = KnobNumbers.None,
    val numberCount: Int = 11,
    val numberInterval: Double? = null,
    val numberText: ((Double) -> String)? = null,
    val pointer: KnobPointer = KnobPointer.Line,
    val showsArc: Boolean = true,
    val showsValue: Boolean = false,
    val markColor: Color = Color.Unspecified,
    val numberColor: Color = Color.Unspecified,
    val valueColor: Color = Color.Unspecified,
    val pointerColor: Color = Color.Unspecified,
) : KnobStyle {
    @Composable
    override fun Content(state: KnobState, modifier: Modifier) {
        val colors = VitralTheme.colors
        val accent = VitralTheme.accent.base
        val measurer = rememberTextMeasurer()
        val swell by animateFloatAsState(if (state.isDragging) 1.04f else 1f, spring(0.7f, Spring.StiffnessMedium), label = "swell")
        val outerShare = if (numbers == KnobNumbers.Outside) 0.16f else 0f
        val ringShare = 1 - outerShare * 2
        val capShare = ringShare * 0.78f
        val written = remember(state.scale, numberInterval, numberCount) { numberInterval?.let { state.scale.marksEvery(it) } ?: state.scale.marks(numberCount) }
        val numbered = numberColor.takeOrElse { colors.inkMuted }
        fun DrawScope.numbers(radius: Float, textSize: Float) = written.forEach {
            val text = measurer.measure((numberText ?: state.valueText)(it), TextStyle(fontSize = textSize.toSp(), fontWeight = FontWeight.SemiBold), softWrap = false)
            drawText(text, numbered, center + onDial(state.angleOf(it), radius) - Offset(text.size.width / 2f, text.size.height / 2f))
        }
        Box(
            modifier.drawBehind {
                val side = size.minDimension
                val ring = side * ringShare
                if (numbers == KnobNumbers.Outside) numbers(side / 2 - side * outerShare / 2, side * outerShare * 0.62f)
                val count = if (marks > 0) max(marks, 2) else 0
                repeat(count) {
                    val angle = state.startAngle + (state.endAngle - state.startAngle) * it / (count - 1)
                    val length = ring * 0.06f
                    drawLine(markColor.takeOrElse { colors.inkFaint }, center + onDial(angle, ring / 2), center + onDial(angle, ring / 2 - length), max(length * 0.25f, 1.dp.toPx()), StrokeCap.Round)
                }
                if (showsArc) {
                    val diameter = ring * 0.92f
                    val corner = center - Offset(diameter / 2, diameter / 2)
                    val stroke = Stroke(ring * 0.035f, cap = StrokeCap.Round)
                    val sweep = state.endAngle - state.startAngle
                    drawArc(colors.hairline, state.startAngle - 90, sweep, false, corner, Size(diameter, diameter), style = stroke)
                    if (state.fraction > 0) drawArc(accent, state.startAngle - 90, sweep * state.fraction, false, corner, Size(diameter, diameter), style = stroke)
                }
            },
            Alignment.Center,
        ) {
            Box(
                Modifier.fillMaxSize(capShare).graphicsLayer {
                    scaleX = swell
                    scaleY = swell
                }.glass(Glass.Regular, CircleShape, elevated = true),
                Alignment.Center,
            ) {
                val faced = Modifier.fillMaxSize(faceSize.coerceIn(0f, 1f))
                when (face) {
                    KnobFace.Glass -> Unit
                    is KnobFace.Textured -> Spacer(faced.finish(Finish.texture(face.texture), CircleShape).border(1.dp, colors.hairline, CircleShape))
                    is KnobFace.Solid -> Spacer(faced.background(face.color, CircleShape))
                    KnobFace.Chrome -> Spacer(faced.drawBehind { chromeDome(colors) })
                }
                Spacer(Modifier.fillMaxSize().drawBehind { pointer(state.angle, pointerColor.takeOrElse { if (pointer == KnobPointer.Handle) colors.onAccent else accent }, colors) })
            }
            if (numbers == KnobNumbers.Inside) {
                Spacer(
                    Modifier.fillMaxSize().drawBehind {
                        val ring = size.minDimension * ringShare
                        numbers(ring * 0.39f * (if (faceSize >= 0.9f) 0.76f else (1 + faceSize) / 2), ring * 0.09f)
                    },
                )
            }
            if (showsValue) {
                Spacer(
                    Modifier.fillMaxSize().drawBehind {
                        val ring = size.minDimension * ringShare
                        val text = measurer.measure(state.valueText(state.value), TextStyle(fontSize = (ring * 0.11f).toSp(), fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace), softWrap = false)
                        // Under the knob, in the gap between the highest and the lowest.
                        val down = if (numbers == KnobNumbers.Outside) size.minDimension * (0.5f - outerShare / 2) else ring * 0.46f
                        drawText(text, valueColor.takeOrElse { colors.ink }, center + Offset(-text.size.width / 2f, down - text.size.height / 2f))
                    },
                )
            }
        }
    }

    private fun DrawScope.pointer(angle: Float, color: Color, colors: VitralColors) {
        val diameter = size.minDimension
        when (pointer) {
            KnobPointer.Line -> drawLine(color, center + onDial(angle, diameter * 0.405f), center + onDial(angle, diameter * 0.195f), diameter * 0.05f, StrokeCap.Round)
            KnobPointer.Dot -> drawCircle(color, diameter * 0.05f, center + onDial(angle, diameter * 0.36f))
            KnobPointer.Handle -> {
                val end = onDial(angle, diameter * 0.4f)
                drawLine(colors.scrim, center - end + Offset(0f, diameter * 0.02f), center + end + Offset(0f, diameter * 0.02f), diameter * 0.18f, StrokeCap.Round)
                drawLine(colors.ink.copy(alpha = 0.85f), center - end, center + end, diameter * 0.16f, StrokeCap.Round)
                drawLine(color, center + onDial(angle, diameter * 0.43f), center + onDial(angle, diameter * 0.17f), diameter * 0.04f, StrokeCap.Round)
            }
            // Placed by angle but not turned with it: the light comes from above, whatever the knob does.
            KnobPointer.ChromeStud, KnobPointer.ChromeDimple -> chromeBead(center + onDial(angle, diameter * 0.34f), diameter * 0.07f, pointer == KnobPointer.ChromeDimple, colors)
        }
    }
}

/** The point [radius] out from a dial's centre at [degrees] clockwise from twelve o'clock. */
private fun onDial(degrees: Float, radius: Float): Offset = (degrees * PI.toFloat() / 180).let { Offset(sin(it) * radius, -cos(it) * radius) }

/** Polished chrome, domed: reflections turning round it, and a highlight up where the light catches it. */
private fun DrawScope.chromeDome(colors: VitralColors) {
    val (light, mid, dark) = Triple(colors.chromeHighlight, colors.chromeMid, colors.chromeShadow)
    drawCircle(Brush.sweepGradient(listOf(light, mid, dark, mid, light, mid, dark, mid, light)))
    drawCircle(Brush.radialGradient(listOf(light, light.copy(alpha = 0f)), Offset(size.width * 0.35f, size.height * 0.3f), size.minDimension * 0.6f), blendMode = BlendMode.Screen)
    drawCircle(Brush.radialGradient(0.3f to Color.Transparent, 1f to dark.copy(alpha = 0.55f), radius = size.minDimension * 0.7f))
    drawCircle(dark, size.minDimension / 2 - 0.5.dp.toPx(), style = Stroke(1.dp.toPx()))
}

/** A half sphere of chrome: standing out and lit on top, or pressed in and lit from below. */
private fun DrawScope.chromeBead(at: Offset, radius: Float, pressedIn: Boolean, colors: VitralColors) {
    val metal = listOf(colors.chromeHighlight, colors.chromeMid, colors.chromeShadow)
    if (!pressedIn) drawCircle(colors.scrim, radius * 1.1f, at + Offset(0f, 1.dp.toPx()))
    drawCircle(Brush.verticalGradient(if (pressedIn) metal.asReversed() else metal, at.y - radius, at.y + radius), radius, at)
    drawCircle(colors.chromeHighlight.copy(alpha = 0.9f), radius * 0.25f, at + Offset(-radius * 0.2f, if (pressedIn) radius * 0.35f else -radius * 0.35f))
    drawCircle(colors.chromeShadow, radius, at, style = Stroke(0.6.dp.toPx()))
}

/**
 * An endless dial, a jog wheel's: turned round and round, it reports how far each move turned it, in
 * degrees (negative the other way). What a turn does, a playhead's step or a scrub, is the app's.
 *
 * ```
 * JogDial(rotation, onRotate = { rotation += it }, label = "Scrub")
 * ```
 *
 * @param rotation how far round it is drawn, in degrees, any number.
 * @param marks grooves round the edge; TalkBack and the arrow keys turn it by one.
 */
@Composable
public fun JogDial(rotation: Float, onRotate: (degrees: Float) -> Unit, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, marks: Int = 24, onRotateFinished: () -> Unit = {}) {
    val colors = VitralTheme.colors
    val haptics = LocalHapticFeedback.current
    val rotate by rememberUpdatedState(onRotate)
    val finished by rememberUpdatedState(onRotateFinished)
    val groove = 360f / max(marks, 1)
    var isTurning by remember { mutableStateOf(false) }
    val swell by animateFloatAsState(if (isTurning) 1.02f else 1f, label = "swell")
    val currentRotation by rememberUpdatedState(rotation)
    fun step(by: Int) {
        rotate(groove * by)
        finished()
    }
    val gestures = if (!enabled) Modifier else Modifier.pointerInput(groove) {
        awaitEachGesture {
            val down = awaitFirstDown()
            fun angle(at: Offset) = DialGeometry.angleOf((at.x - size.width / 2f).toDouble(), (at.y - size.height / 2f).toDouble())
            val moved = awaitTouchSlopOrCancellation(down.id) { it, _ -> it.consume() } ?: return@awaitEachGesture
            var last = angle(down.position)
            fun turn(to: Offset) {
                val now = angle(to)
                val by = DialGeometry.turn(last, now).toFloat()
                last = now
                if (floor(currentRotation / groove) != floor((currentRotation + by) / groove)) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                rotate(by)
            }
            isTurning = true
            turn(moved.position)
            drag(moved.id) {
                it.consume()
                turn(it.position)
            }
            isTurning = false
            finished()
        }
    }
    Box(
        modifier
            .defaultMinSize(Sizes.HitTarget, Sizes.HitTarget)
            .aspectRatio(1f)
            .alpha(if (enabled) 1f else DISABLED)
            .then(gestures)
            .onKeyEvent {
                val by = when (it.key) {
                    Key.DirectionUp, Key.DirectionRight -> 1
                    Key.DirectionDown, Key.DirectionLeft -> -1
                    else -> 0
                }
                if (by != 0 && enabled && it.type == KeyEventType.KeyDown) step(by)
                by != 0 && enabled
            }
            .focusable(enabled)
            .clearAndSetSemantics {
                contentDescription = label
                // No ends, so it always sits in the middle: TalkBack can turn it either way for ever.
                progressBarRangeInfo = ProgressBarRangeInfo(0.5f, 0f..1f)
                if (!enabled) disabled()
                setProgress {
                    step(if (it > 0.5f) 1 else -1)
                    true
                }
            }
            .graphicsLayer {
                scaleX = swell
                scaleY = swell
            }
            .glass(Glass.Regular, CircleShape, elevated = true)
            .drawBehind {
                val side = size.minDimension
                repeat(marks) {
                    val angle = it * groove + rotation
                    drawLine(colors.inkFaint, center + onDial(angle, side * 0.465f), center + onDial(angle, side * 0.395f), side * 0.012f, StrokeCap.Round)
                }
                val dimple = center + onDial(rotation, side * 0.28f)
                drawCircle(colors.neutralSurface, side * 0.08f, dimple)
                drawCircle(colors.hairline, side * 0.08f, dimple, style = Stroke(1.dp.toPx()))
            },
        Alignment.Center,
    ) { Spacer(Modifier.fillMaxSize(0.3f).glass(Glass.Regular, CircleShape)) }
}
