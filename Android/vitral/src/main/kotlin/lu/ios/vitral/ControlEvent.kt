package lu.ios.vitral

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import lu.ios.vitral.tokens.ValueScale

/**
 * What happened to a continuous control (a [Knob], a [Fader]), as it physically happened.
 *
 * The overloads taking `onEvent` report these and change nothing themselves: the app decides what each
 * one means. That lets an app driving a remote device tell the user's hand from the device's echoes,
 * and send one message for a double tap instead of one per touch.
 *
 * A drag reads [Pressed], [Changed]…, [Released]. A tap that moves nothing reads [Pressed],
 * [Cancelled], and so does a touch that turns out to scroll the page. A double tap reads both twice and
 * one [ResetRequested]. TalkBack and the arrow keys read one [Stepped] each, complete on its own.
 */
@Immutable
public sealed interface ControlEvent {
    /** A finger is down on the control; nothing has changed yet. */
    public data object Pressed : ControlEvent

    /** The finger moved the value to [value]. */
    public data class Changed(val value: Double) : ControlEvent

    /** The finger lifted after changing the value. */
    public data object Released : ControlEvent

    /** The finger lifted, or went on to scroll, without changing anything. */
    public data object Cancelled : ControlEvent

    /** A double tap: the app's reset value is wanted. */
    public data object ResetRequested : ControlEvent

    /** One step by TalkBack or a key: the new value, a complete change on its own. */
    public data class Stepped(val value: Double) : ControlEvent
}

/** The `onValueChange` way of the controls, on top of their events. */
internal fun writingEvents(resetValue: Double?, onValueChange: (Double) -> Unit, onFinished: () -> Unit): (ControlEvent) -> Unit = { event ->
    when (event) {
        ControlEvent.Pressed, ControlEvent.Cancelled -> Unit
        is ControlEvent.Changed -> onValueChange(event.value)
        ControlEvent.Released -> onFinished()
        ControlEvent.ResetRequested -> if (resetValue != null) {
            onValueChange(resetValue)
            onFinished()
        }
        is ControlEvent.Stepped -> {
            onValueChange(event.value)
            onFinished()
        }
    }
}

/** What a drag does to a value: given where it began, where the finger is, and the control's size. */
internal class ControlDrag(
    /** Which way the finger must go to take the touch from a scrolling page; `null` for any way. */
    val along: Orientation?,
    /** Whether a tap alone sets the value where it lands. */
    val tapSets: Boolean,
    val valueAt: Density.(startValue: Double, down: Offset, now: Offset, size: IntSize) -> Double,
)

/**
 * Everything a finger, a key and TalkBack do to a continuous control, reported as [ControlEvent]s.
 *
 * A touch that starts across the control's own direction is left to whatever scrolls around it.
 */
@Composable
internal fun Modifier.continuousControl(
    value: Double,
    scale: ValueScale,
    label: String,
    valueText: String,
    enabled: Boolean,
    resets: Boolean,
    drag: ControlDrag,
    detents: List<Double>,
    onDraggingChange: (Boolean) -> Unit,
    onEvent: (ControlEvent) -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(value)
    val how by rememberUpdatedState(drag)
    val stops by rememberUpdatedState(detents)
    val dragging by rememberUpdatedState(onDraggingChange)
    val emit by rememberUpdatedState(onEvent)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val gestures = if (!enabled) Modifier else Modifier.pointerInput(resets) {
        var lastTap: Long? = null
        awaitEachGesture {
            val down = awaitFirstDown()
            val start = current
            var last = start
            fun change(to: Double) {
                if (to != last && to in stops) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                last = to
                emit(ControlEvent.Changed(to))
            }
            fun at(now: Offset) = how.valueAt(this, start, down.position, now, size)
            emit(ControlEvent.Pressed)
            val moved = when (how.along) {
                Orientation.Horizontal -> awaitHorizontalTouchSlopOrCancellation(down.id) { it, _ -> it.consume() }
                Orientation.Vertical -> awaitVerticalTouchSlopOrCancellation(down.id) { it, _ -> it.consume() }
                null -> awaitTouchSlopOrCancellation(down.id) { it, _ -> it.consume() }
            }
            if (moved != null) {
                dragging(true)
                change(at(moved.position))
                drag(moved.id) {
                    it.consume()
                    change(at(it.position))
                }
                dragging(false)
                emit(ControlEvent.Released)
                return@awaitEachGesture
            }
            val up = currentEvent.changes.firstOrNull { it.id == down.id }
            val tapped = up != null && !up.pressed && !up.isConsumed
            when {
                tapped && resets -> {
                    emit(ControlEvent.Cancelled)
                    val isSecond = lastTap?.let { down.uptimeMillis - it < viewConfiguration.doubleTapTimeoutMillis } == true
                    lastTap = if (isSecond) null else up.uptimeMillis
                    if (isSecond) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        emit(ControlEvent.ResetRequested)
                    }
                }
                tapped && how.tapSets -> {
                    change(at(down.position))
                    emit(ControlEvent.Released)
                }
                else -> emit(ControlEvent.Cancelled)
            }
        }
    }
    return this
        // A layer of its own: as it moves, the glass around it isn't drawn again.
        .graphicsLayer()
        .then(gestures)
        .onKeyEvent {
            val by = when (it.key) {
                Key.DirectionUp, Key.Plus -> 1
                Key.DirectionDown, Key.Minus -> -1
                Key.DirectionRight -> if (isRtl) -1 else 1
                Key.DirectionLeft -> if (isRtl) 1 else -1
                else -> 0
            }
            if (by == 0 || !enabled) return@onKeyEvent false
            if (it.type == KeyEventType.KeyDown) emit(ControlEvent.Stepped(scale.stepped(current, by)))
            true
        }
        .focusable(enabled)
        .clearAndSetSemantics {
            contentDescription = label
            stateDescription = valueText
            progressBarRangeInfo = ProgressBarRangeInfo(scale.fractionOf(value).toFloat(), 0f..1f)
            if (!enabled) disabled()
            setProgress { asked ->
                // TalkBack asks for a twentieth more or less; a coarse step may round that away.
                val from = scale.fractionOf(current)
                val target = scale.valueAt(asked.toDouble())
                val next = if (target != current) target else scale.stepped(current, if (asked > from) 1 else -1)
                if (next == current) false else { emit(ControlEvent.Stepped(next)); true }
            }
        }
}
