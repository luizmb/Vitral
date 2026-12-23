package lu.ios.vitral

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import lu.ios.vitral.tokens.ValueScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What a finger, a key and TalkBack do to a knob and a fader. */
@RunWith(RobolectricTestRunner::class)
class ContinuousControlTests {
    @get:Rule
    val compose = createComposeRule()

    private var value by mutableStateOf(0.5)
    private val events = mutableListOf<ControlEvent>()
    private val control get() = compose.onNodeWithContentDescription("Level")

    private fun show(content: @Composable () -> Unit) = compose.setContent { VitralTheme(darkTheme = false) { content() } }

    /** A fader that writes down what it reports and does as it's told, as an app would. */
    private fun showFader(orientation: Orientation = Orientation.Horizontal, drag: FaderDrag = FaderDrag.Absolute, resets: Boolean = false, enabled: Boolean = true, scale: ValueScale = ValueScale(0.0..1.0)) = show {
        Fader(
            value, "Level", { "$it" },
            { event ->
                events += event
                if (event is ControlEvent.Changed) value = event.value
                if (event is ControlEvent.Stepped) value = event.value
            },
            if (orientation == Orientation.Horizontal) Modifier.width(300.dp) else Modifier.height(300.dp),
            enabled = enabled, orientation = orientation, drag = drag, resetsOnDoubleTap = resets, scale = scale,
        )
    }

    @Test
    fun aDragReadsPressedChangedReleased() {
        showFader()
        control.performTouchInput { down(center); moveBy(Offset(width / 4f, 0f)); moveBy(Offset(width / 8f, 0f)); up() }
        assertEquals(ControlEvent.Pressed, events.first())
        assertEquals(ControlEvent.Released, events.last())
        assertTrue(events.drop(1).dropLast(1).all { it is ControlEvent.Changed })
        assertTrue("$value", value in 0.8..0.95)
    }

    @Test
    fun aTapSetsAnAbsoluteFader() {
        showFader()
        control.performTouchInput { click(Offset(width * 0.25f, centerY)) }
        assertTrue("$value", value in 0.18..0.3)
        assertEquals(ControlEvent.Released, events.last())
    }

    @Test
    fun aTapLeavesARelativeFaderAlone() {
        showFader(Orientation.Vertical, FaderDrag.Relative)
        control.performTouchInput { click(Offset(centerX, height * 0.1f)) }
        assertEquals(listOf(ControlEvent.Pressed, ControlEvent.Cancelled), events)
    }

    @Test
    fun aRelativeFaderMovesByWhatTheFingerDoes() {
        showFader(Orientation.Vertical, FaderDrag.Relative)
        control.performTouchInput { down(Offset(centerX, height * 0.95f)); moveBy(Offset(0f, -height * 0.25f)); up() }
        assertTrue("$value", value in 0.68..0.85)
    }

    @Test
    fun aDoubleTapAsksForAReset() {
        showFader(resets = true)
        control.performTouchInput { doubleClick() }
        assertEquals(1, events.count { it == ControlEvent.ResetRequested })
        assertTrue(events.none { it is ControlEvent.Changed })
    }

    @Test
    fun aDisabledFaderReportsNothing() {
        showFader(enabled = false)
        control.performTouchInput { down(center); moveBy(Offset(width / 4f, 0f)); up() }
        control.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
        assertTrue(events.isEmpty())
    }

    @Test
    fun talkBackStepsAndReadsTheValue() {
        showFader(scale = ValueScale(0.0..10.0, 1.0, 0).also { value = 5.0 })
        control.performSemanticsAction(SemanticsActions.SetProgress) { it(0.55f) }
        assertEquals(listOf(ControlEvent.Stepped(6.0)), events)
        control.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "6.0"))
    }

    @Test
    fun arrowKeysStepAndMirrorInRightToLeft() {
        value = 5.0
        show {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Fader(value, { value = it }, "Level", { "$it" }, Modifier.width(300.dp), scale = ValueScale(0.0..10.0, 1.0, 0))
            }
        }
        control.performSemanticsAction(SemanticsActions.RequestFocus)
        control.performKeyInput { pressKey(Key.DirectionLeft) }
        compose.runOnIdle { assertEquals(6.0, value, 0.0) }
        control.performKeyInput { pressKey(Key.DirectionDown) }
        compose.runOnIdle { assertEquals(5.0, value, 0.0) }
    }

    @Test
    fun aRightToLeftFaderGrowsLeftwards() {
        show {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Fader(value, { value = it }, "Level", { "$it" }, Modifier.width(300.dp)) }
        }
        control.performTouchInput { click(Offset(width * 0.1f, centerY)) }
        compose.runOnIdle { assertTrue("$value", value > 0.85) }
    }

    @Test
    fun aTouchAcrossAFaderScrollsThePage() {
        lateinit var scroll: ScrollState
        show {
            scroll = rememberScrollState()
            Column(Modifier.height(200.dp).verticalScroll(scroll)) {
                Spacer(Modifier.height(100.dp))
                Fader(value, { value = it }, "Level", { "$it" }, Modifier.width(300.dp))
                Spacer(Modifier.height(1000.dp))
            }
        }
        control.performTouchInput { down(center); repeat(5) { moveBy(Offset(0f, -30f)) }; up() }
        compose.runOnIdle {
            assertTrue(scroll.value > 0)
            assertEquals(0.5, value, 0.0)
        }
    }

    @Test
    fun aKnobTurnsWithTheFinger() {
        show { Knob(value, { value = it }, "Level", { "$it" }, Modifier.size(200.dp)) }
        // From the top, round to the right: a quarter turn.
        control.performTouchInput {
            down(Offset(centerX, height * 0.1f))
            listOf(0.65f to 0.13f, 0.8f to 0.23f, 0.88f to 0.38f, 0.9f to 0.5f).forEach { (x, y) -> moveTo(Offset(width * x, height * y)) }
            up()
        }
        compose.runOnIdle { assertTrue("$value", value in 0.78..0.88) }
    }

    @Test
    fun aVerticalKnobGoesUpWithTheFingerAndResets() {
        var finished = 0
        show { Knob(value, { value = it }, "Level", { "$it" }, Modifier.size(100.dp), drag = KnobDrag.Vertical(), resetValue = 0.5, onValueChangeFinished = { finished++ }) }
        control.performTouchInput { down(center); repeat(4) { moveBy(Offset(0f, -20f)) }; up() }
        compose.runOnIdle {
            assertTrue("$value", value > 0.5)
            assertEquals(1, finished)
        }
        control.performTouchInput { doubleClick() }
        compose.runOnIdle { assertEquals(0.5, value, 0.0) }
    }

    @Test
    fun aJogDialAddsUpItsTurns() {
        var turned = 0f
        show { Box { JogDial(turned, { turned += it }, "Level", Modifier.size(200.dp)) } }
        control.performTouchInput {
            down(Offset(centerX, height * 0.1f))
            listOf(0.9f to 0.5f, 0.5f to 0.9f, 0.1f to 0.5f, 0.5f to 0.1f, 0.9f to 0.5f).forEach { (x, y) -> moveTo(Offset(width * x, height * y)) }
            up()
        }
        compose.runOnIdle { assertTrue("$turned", turned in 350f..455f) }
    }
}
