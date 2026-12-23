package lu.ios.vitral

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.TrackGeometry
import lu.ios.vitral.tokens.ValueScale

/** How a fader follows the finger. */
public enum class FaderDrag {
    /** The thumb goes where the finger is; a tap on the track moves it there too, unless a double tap resets. */
    Absolute,

    /** The thumb moves by as much as the finger does, wherever the drag starts, as a desk's cap is pushed. */
    Relative,
}

/** Where a fader's label and value are written. */
public enum class FaderLabels {
    /** Nowhere: TalkBack alone says them. */
    None,

    /** Before the track. */
    Start,

    /** After the track. */
    End,

    /** Over the track, the label at its start and the value at its end. */
    Top,

    /** Under the track, the same way. */
    Bottom,

    /** On the track itself, for a thick one. */
    Inside,
}

/** What a [FaderStyle] draws. */
@Immutable
public class FaderState internal constructor(
    public val value: Double,
    /** Where the value sits, 0..1 from the lowest. */
    public val fraction: Float,
    /** Where the fill grows from, 0..1: the lowest value, or a two-way fader's origin. */
    public val originFraction: Float,
    public val scale: ValueScale,
    public val orientation: Orientation,
    public val isDragging: Boolean,
    /** How a value reads: the fader's own. */
    public val valueText: (Double) -> String,
)

/**
 * How a fader looks. Implement it to draw one entirely your own way; [GlassFaderStyle] is the default,
 * [ConsoleFaderStyle] a mixing desk's.
 */
@Stable
public interface FaderStyle {
    /** The thumb's length along the track: its centre stops half of it from each end. */
    public val thumbLength: Dp

    /** The fader's thickness across the track. */
    public val breadth: Dp

    /** Draws the fader, filling [modifier]'s size. */
    @Composable
    public fun Content(state: FaderState, modifier: Modifier)
}

private val LocalFaderStyle = staticCompositionLocalOf<FaderStyle> { GlassFaderStyle() }

/** Draws every fader in [content] with [style] unless it's given its own: a mixing desk's worth in one line. */
@Composable
public fun ProvideFaderStyle(style: FaderStyle, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFaderStyle provides style, content = content)
}

/** What faders are drawn with unless told otherwise. */
public object FaderDefaults {
    /** The style [ProvideFaderStyle] set, else glass. */
    @Composable
    @ReadOnlyComposable
    public fun style(): FaderStyle = LocalFaderStyle.current
}

/**
 * A thumb along a track between the ends of [scale]: Material's `Slider`, for a mixing desk. It goes
 * either way up, spreads its values unevenly if asked, and pulls onto [detents].
 *
 * ```
 * Fader(pan, onValueChange = { pan = it }, label = "Pan", valueText = ::panText, origin = 0.0, resetValue = 0.0)
 * ```
 *
 * Give a vertical one a height, a horizontal one a width (it fills what it's given).
 *
 * @param label what it's called, written where [labels] says and always read by TalkBack.
 * @param valueText how a value reads: the app's, in its locale.
 * @param origin where the fill grows from, for a two-way fader (a pan's centre); `null` for the lowest.
 * @param detents values the thumb is pulled onto when it passes near.
 * @param resetValue what a double tap returns it to; `null` for nothing.
 * @param onValueChangeFinished called when a change is over: the moment to commit it, or mark an undo.
 */
@Composable
public fun Fader(
    value: Double,
    onValueChange: (Double) -> Unit,
    label: String,
    valueText: (Double) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scale: ValueScale = ValueScale(),
    orientation: Orientation = Orientation.Horizontal,
    drag: FaderDrag = FaderDrag.Absolute,
    origin: Double? = null,
    detents: List<Double> = emptyList(),
    resetValue: Double? = null,
    labels: FaderLabels = FaderLabels.None,
    style: FaderStyle = FaderDefaults.style(),
    onValueChangeFinished: () -> Unit = {},
): Unit = Fader(
    value, label, valueText, writingEvents(resetValue, onValueChange, onValueChangeFinished), modifier, enabled, scale, orientation, drag, origin, detents,
    resetsOnDoubleTap = resetValue != null, labels, style,
)

/**
 * A fader that reports what happens to it as [ControlEvent]s and changes nothing itself, for a value
 * something else changes too.
 */
@Composable
public fun Fader(
    value: Double,
    label: String,
    valueText: (Double) -> String,
    onEvent: (ControlEvent) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scale: ValueScale = ValueScale(),
    orientation: Orientation = Orientation.Horizontal,
    drag: FaderDrag = FaderDrag.Absolute,
    origin: Double? = null,
    detents: List<Double> = emptyList(),
    resetsOnDoubleTap: Boolean = false,
    labels: FaderLabels = FaderLabels.None,
    style: FaderStyle = FaderDefaults.style(),
) {
    val isHorizontal = orientation == Orientation.Horizontal
    val track: @Composable (Modifier) -> Unit = { place ->
        var isDragging by remember { mutableStateOf(false) }
        val reversed = !isHorizontal || LocalLayoutDirection.current == LayoutDirection.Rtl
        val stops = detents.map(scale::fractionOf)
        fun snapped(fraction: Double) = scale.valueAt(TrackGeometry.snap(fraction, stops))
        val how = ControlDrag(orientation, drag == FaderDrag.Absolute) { start, down, now, size ->
            val length = (if (isHorizontal) size.width else size.height).toDouble()
            val thumb = style.thumbLength.toPx().toDouble()
            val at = if (isHorizontal) now.x else now.y
            when (drag) {
                FaderDrag.Absolute -> snapped(TrackGeometry.fractionAt(at.toDouble(), length, thumb, reversed))
                FaderDrag.Relative -> {
                    val by = (at - if (isHorizontal) down.x else down.y) * if (reversed) -1 else 1
                    snapped(scale.fractionOf(start) + by / TrackGeometry.travel(length, thumb))
                }
            }
        }
        Box(
            place
                .alpha(if (enabled) 1f else DISABLED)
                .then(if (isHorizontal) Modifier.fillMaxWidth().height(style.breadth) else Modifier.fillMaxHeight().width(style.breadth))
                .continuousControl(value, scale, label, valueText(value), enabled, resetsOnDoubleTap, how, detents, { isDragging = it }, onEvent),
        ) {
            style.Content(
                FaderState(value, scale.fractionOf(value).toFloat(), origin?.let { scale.fractionOf(it).toFloat() } ?: 0f, scale, orientation, isDragging, valueText),
                Modifier.fillMaxSize(),
            )
            if (labels == FaderLabels.Inside) LabelAndValue(label, valueText(value), Modifier.align(Alignment.Center).padding(horizontal = Spacing.Medium))
        }
    }
    when (labels) {
        FaderLabels.None, FaderLabels.Inside -> track(modifier)
        FaderLabels.Start, FaderLabels.End -> Row(modifier, Arrangement.spacedBy(Spacing.Medium), Alignment.CenterVertically) {
            if (labels == FaderLabels.Start) LabelOverValue(label, valueText(value), Alignment.Start)
            track(if (isHorizontal) Modifier.weight(1f) else Modifier)
            if (labels == FaderLabels.End) LabelOverValue(label, valueText(value), Alignment.End)
        }
        FaderLabels.Top, FaderLabels.Bottom -> Column(modifier, Arrangement.spacedBy(Spacing.ExtraSmall)) {
            if (labels == FaderLabels.Top) LabelAndValue(label, valueText(value))
            track(if (isHorizontal) Modifier else Modifier.weight(1f))
            if (labels == FaderLabels.Bottom) LabelAndValue(label, valueText(value))
        }
    }
}

// The control itself says both to TalkBack, so what's written is hidden from it.
@Composable
private fun LabelOverValue(label: String, value: String, alignment: Alignment.Horizontal) {
    Column(Modifier.clearAndSetSemantics { }, Arrangement.spacedBy(Spacing.Hairline), alignment) {
        Text(label, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail)
        Text(value, color = VitralTheme.colors.ink, style = VitralTheme.typography.value)
    }
}

@Composable
private fun LabelAndValue(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clearAndSetSemantics { }, Arrangement.spacedBy(Spacing.Small)) {
        Text(label, Modifier.weight(1f), VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail)
        Text(value, color = VitralTheme.colors.ink, style = VitralTheme.typography.detail.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"))
    }
}

/** Places things along a track, whichever way it lies, measured from its lowest end. */
internal class Track(private val orientation: Orientation, private val thumb: Float, private val size: Size, private val isRtl: Boolean) {
    private val isHorizontal get() = orientation == Orientation.Horizontal
    val length: Float get() = if (isHorizontal) size.width else size.height

    /** How far from the lowest end [fraction] sits. */
    fun along(fraction: Float): Float = TrackGeometry.positionOf(fraction.toDouble(), length.toDouble(), thumb.toDouble(), false).toFloat()

    /** The point [along] from the lowest end, [across] off the middle line. */
    fun point(along: Float, across: Float): Offset = when {
        !isHorizontal -> Offset(size.width / 2 + across, length - along)
        isRtl -> Offset(length - along, size.height / 2 + across)
        else -> Offset(along, size.height / 2 + across)
    }

    /** A size [along] by [across], whichever way the track lies. */
    fun size(along: Float, across: Float): Size = if (isHorizontal) Size(along, across) else Size(across, along)

    /** The rectangle of that size centred on that point. */
    fun rect(along: Float, across: Float, length: Float, breadth: Float): Rect = size(length, breadth).let { it -> Rect(point(along, across) - Offset(it.width / 2, it.height / 2), it) }
}

/** Lays its content out in a rectangle of the track it's on. */
private fun Modifier.onTrack(style: FaderStyle, orientation: Orientation, rect: Density.(Track) -> Rect): Modifier = layout { measurable, constraints ->
    val track = Track(orientation, style.thumbLength.toPx(), Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), layoutDirection == LayoutDirection.Rtl)
    val place = rect(track)
    val placeable = measurable.measure(Constraints.fixed(max(place.width.roundToInt(), 0), max(place.height.roundToInt(), 0)))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(place.left.roundToInt(), place.top.roundToInt()) }
}

private fun DrawScope.track(style: FaderStyle, orientation: Orientation) = Track(orientation, style.thumbLength.toPx(), size, layoutDirection == LayoutDirection.Rtl)

/** The part of a glass fader the finger moves. */
public enum class FaderThumb(internal val length: Dp, internal val breadth: Dp) {
    /** A round one. */
    Round(28.dp, 28.dp),

    /** A capsule lying across the track. */
    Capsule(22.dp, 34.dp),

    /** None: the fill is the value, on a thick track. */
    None(0.dp, 0.dp),
}

/**
 * The glass fader.
 *
 * @param trackThickness a thick one with no thumb fills like a volume panel's.
 * @param gradient colours along the track instead of a fill: a temperature's blue to amber.
 * @param marks dashes beside the track, this many; 0 for none.
 * @param numberInterval a number beside the track every this much; `null` for none.
 * @param numberText how those numbers read (fewer places than the value, say); the fader's own when `null`.
 * @param markColor of the dashes, for the panel they sit on; so with [numberColor].
 * @param thumbFinish what the thumb is made of; the theme's control finish, else glass, when `null`.
 * @param fillFinish what the fill is made of; the accent when `null`.
 */
@Immutable
public data class GlassFaderStyle(
    val trackThickness: Dp = 6.dp,
    val thumb: FaderThumb = FaderThumb.Round,
    val gradient: List<Color> = emptyList(),
    val showsFill: Boolean = true,
    val marks: Int = 0,
    val numberInterval: Double? = null,
    val numberText: ((Double) -> String)? = null,
    val markColor: Color = Color.Unspecified,
    val numberColor: Color = Color.Unspecified,
    val thumbFinish: Finish? = null,
    val fillFinish: Finish? = null,
) : FaderStyle {
    private val hasScale get() = marks > 0 || numberInterval != null
    override val thumbLength: Dp get() = thumb.length
    override val breadth: Dp
        get() = maxOf(trackThickness, if (thumb == FaderThumb.None) 0.dp else 36.dp, if (hasScale) 0.dp else Sizes.HitTarget) + if (hasScale) 36.dp else 0.dp

    @Composable
    override fun Content(state: FaderState, modifier: Modifier) {
        val colors = VitralTheme.colors
        val measurer = rememberTextMeasurer()
        val numberStyle = VitralTheme.typography.captionSmall.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
        val marked = markColor.takeOrElse { colors.inkFaint }
        val numbered = numberColor.takeOrElse { colors.inkMuted }
        val numbers = remember(state.scale, numberInterval) { numberInterval?.let { state.scale.marksEvery(it) }.orEmpty() }
        // Marks and numbers beside it move the track off the middle.
        val shift = if (hasScale) (-12).dp else 0.dp
        val swell by animateFloatAsState(if (state.isDragging) 1.12f else 1f, spring(0.6f, Spring.StiffnessMedium), label = "swell")
        Box(
            modifier.drawBehind {
                val track = track(this@GlassFaderStyle, state.orientation)
                val count = if (marks > 0) max(marks, 2) else 0
                repeat(count) { mark ->
                    val rect = track.rect(track.along(mark / (count - 1f)), (shift + 14.dp).toPx() + 3.dp.toPx(), 1.dp.toPx(), (if (mark % 5 == 0) 8 else 5).dp.toPx())
                    drawRect(marked, rect.topLeft, rect.size)
                }
                numbers.forEach { number ->
                    val text = measurer.measure((numberText ?: state.valueText)(number), numberStyle, softWrap = false)
                    val at = track.point(track.along(state.scale.fractionOf(number).toFloat()), (shift + 34.dp).toPx())
                    drawText(text, numbered, at - Offset(text.size.width / 2f, text.size.height / 2f))
                }
            },
        ) {
            Box(
                Modifier
                    .onTrack(this@GlassFaderStyle, state.orientation) { it.rect(it.length / 2, shift.toPx(), it.length, trackThickness.toPx()) }
                    .glass(Glass.Clear, CircleShape)
                    .drawBehind {
                        val brush = if (gradient.size < 2) {
                            SolidColor(gradient.firstOrNull() ?: colors.hairline)
                        } else if (state.orientation == Orientation.Vertical) {
                            Brush.verticalGradient(gradient.asReversed())
                        } else {
                            Brush.horizontalGradient(if (layoutDirection == LayoutDirection.Rtl) gradient.asReversed() else gradient)
                        }
                        val round = CornerRadius(size.minDimension / 2)
                        drawRoundRect(brush, cornerRadius = round)
                        drawRoundRect(colors.hairline, cornerRadius = round, style = Stroke(0.5.dp.toPx()))
                    },
            )
            if (showsFill && gradient.isEmpty()) {
                Box(
                    Modifier
                        .onTrack(this@GlassFaderStyle, state.orientation) { track ->
                            val from = min(state.originFraction, state.fraction)
                            val to = max(state.originFraction, state.fraction)
                            // From the track's very end at the lowest value, so no stub of it shows past the fill.
                            val start = if (from <= 0) 0f else track.along(from)
                            val end = if (to >= 1) track.length else track.along(to)
                            val length = max(end - start, trackThickness.toPx())
                            track.rect((start + end) / 2, shift.toPx(), length, trackThickness.toPx())
                        }
                        .finish(fillFinish ?: Finish.solid(VitralTheme.accent.base), CircleShape),
                )
            }
            if (thumb != FaderThumb.None) {
                Box(
                    Modifier
                        .onTrack(this@GlassFaderStyle, state.orientation) { it.rect(it.along(state.fraction), shift.toPx(), thumb.length.toPx(), thumb.breadth.toPx()) }
                        .graphicsLayer {
                            scaleX = swell
                            scaleY = swell
                        }
                        .finish(thumbFinish ?: VitralTheme.controlFinish ?: Finish.glass(Glass.Regular), CircleShape, elevated = true),
                )
            }
        }
    }
}

/**
 * A mixing desk's fader: a dark slot, a ridged metal cap with a line across, and the scale printed
 * beside it.
 *
 * @param ticks the values printed, in the scale's own (gains on a gain scale).
 * @param unity the tick printed longest and boldest: 0 dB.
 * @param tickText how the ticks read (whole decibels); the fader's own when `null`.
 */
@Immutable
public data class ConsoleFaderStyle(
    val ticks: List<Double>,
    val unity: Double = 0.0,
    val tickText: ((Double) -> String)? = null,
    val slotColor: Color = Color.Unspecified,
    val scaleColor: Color = Color.Unspecified,
    val lineColor: Color = Color.Unspecified,
) : FaderStyle {
    override val thumbLength: Dp get() = 34.dp
    override val breadth: Dp get() = 76.dp

    @Composable
    override fun Content(state: FaderState, modifier: Modifier) {
        val colors = VitralTheme.colors
        val measurer = rememberTextMeasurer()
        val style = VitralTheme.typography.captionSmall.copy(fontFeatureSettings = "tnum")
        val printed = scaleColor.takeOrElse { colors.inkMuted }
        val isVertical = state.orientation == Orientation.Vertical
        Box(
            modifier.drawBehind {
                val track = track(this@ConsoleFaderStyle, state.orientation)
                val slot = track.rect(track.length / 2, (-10).dp.toPx(), track.length - 8.dp.toPx(), 4.dp.toPx())
                drawRoundRect(slotColor.takeOrElse { colors.fixedBlack }, slot.topLeft, slot.size, CornerRadius(2.dp.toPx()))
                drawRoundRect(colors.chromeShadow, slot.topLeft, slot.size, CornerRadius(2.dp.toPx()), Stroke(0.5.dp.toPx()))
                ticks.forEach { tick ->
                    val along = track.along(state.scale.fractionOf(tick).toFloat())
                    val mark = track.rect(along, 20.dp.toPx(), 1.dp.toPx(), (if (tick == unity) 10 else 6).dp.toPx())
                    drawRect(printed, mark.topLeft, mark.size)
                    val text = measurer.measure((tickText ?: state.valueText)(tick), style.copy(fontWeight = if (tick == unity) FontWeight.Bold else FontWeight.Medium), softWrap = false)
                    // From just past the tick, not centred on a point: a wider label would run under it.
                    val at = if (isVertical) track.point(along, 28.dp.toPx()) - Offset(0f, text.size.height / 2f) else track.point(along, 26.dp.toPx()) - Offset(text.size.width / 2f, 0f)
                    drawText(text, printed, at)
                }
            },
        ) {
            Box(
                Modifier
                    .onTrack(this@ConsoleFaderStyle, state.orientation) { it.rect(it.along(state.fraction), (-10).dp.toPx(), 34.dp.toPx(), 46.dp.toPx()) }
                    .shadow(if (state.isDragging) 6.dp else 3.dp, RoundedCornerShape(4.dp))
                    .drawBehind {
                        drawRect(Brush.verticalGradient(listOf(colors.chromeHighlight, colors.chromeMid, colors.chromeShadow)))
                        val line = lineColor.takeOrElse { colors.fixedWhite }
                        val along = if (isVertical) size.height else size.width
                        fun rule(at: Float, color: Color, width: Float) = if (isVertical) {
                            drawLine(color, Offset(0f, at), Offset(size.width, at), width)
                        } else {
                            drawLine(color, Offset(at, 0f), Offset(at, size.height), width)
                        }
                        // Ridges for the finger, and the line where it reads.
                        repeat(5) { rule(along / 2 + (it - 2) * 6.dp.toPx(), colors.chromeShadow.copy(alpha = 0.6f), 1.dp.toPx()) }
                        rule(along / 2, line, 2.dp.toPx())
                    },
            )
        }
    }
}
