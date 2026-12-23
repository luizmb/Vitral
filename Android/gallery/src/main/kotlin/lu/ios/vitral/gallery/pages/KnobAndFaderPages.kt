package lu.ios.vitral.gallery.pages

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import lu.ios.vitral.BackdropStyle
import lu.ios.vitral.Banner
import lu.ios.vitral.BannerStyle
import lu.ios.vitral.CodeBlock
import lu.ios.vitral.CodeSpan
import lu.ios.vitral.ConsoleFaderStyle
import lu.ios.vitral.ControlEvent
import lu.ios.vitral.Fader
import lu.ios.vitral.FaderDrag
import lu.ios.vitral.FaderLabels
import lu.ios.vitral.FaderThumb
import lu.ios.vitral.GlassFaderStyle
import lu.ios.vitral.GlassKnobStyle
import lu.ios.vitral.GlassPanel
import lu.ios.vitral.JogDial
import lu.ios.vitral.Knob
import lu.ios.vitral.KnobDrag
import lu.ios.vitral.KnobFace
import lu.ios.vitral.KnobNumbers
import lu.ios.vitral.KnobPointer
import lu.ios.vitral.LabelledGroup
import lu.ios.vitral.ProvideFaderStyle
import lu.ios.vitral.ProvideKnobStyle
import lu.ios.vitral.Texture
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.gallery.Adaptive
import lu.ios.vitral.gallery.GalleryScope
import lu.ios.vitral.gallery.OnBackdrop
import lu.ios.vitral.gallery.Sample
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.ValueScale

@Composable
private fun KnobSample(caption: String, knob: @Composable (Modifier) -> Unit) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Spacing.Small), Alignment.CenterHorizontally) {
        knob(Modifier.size(120.dp))
        Text(caption, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AmpPanel(backdrop: BackdropStyle, knob: @Composable (Modifier) -> Unit) {
    OnBackdrop(backdrop) { knob(Modifier.size(150.dp).align(Alignment.CenterHorizontally)) }
}

@Composable
fun GalleryScope.KnobsPage() {
    val c = VitralTheme.colors
    var gain by rememberSaveable { mutableStateOf(0.4) }
    var volume by rememberSaveable { mutableStateOf(0.6) }
    var pan by rememberSaveable { mutableStateOf(30.0) }
    var drive by rememberSaveable { mutableStateOf(5.0) }
    var frequency by rememberSaveable { mutableStateOf(1_000.0) }
    var preamp by rememberSaveable { mutableStateOf(11.0) }
    var amp by rememberSaveable { mutableStateOf(7.0) }
    var turned by rememberSaveable { mutableFloatStateOf(0f) }
    val ten = ValueScale(0.0..10.0)
    Sample("Knob") {
        Adaptive(140.dp, Spacing.Large) {
            KnobSample("Glass, turned round") { Knob(gain, { gain = it }, "Gain", formats.number(2), it) }
            KnobSample("Dragged up and down") { Knob(volume, { volume = it }, "Volume", formats.number(2), it, drag = KnobDrag.Vertical(), style = GlassKnobStyle(marks = 11, showsValue = true)) }
            KnobSample("A pan: a double tap centres it") {
                Knob(pan, { pan = it }, "Pan", formats.number(0), it, scale = ValueScale(-100.0..100.0, precision = 0), drag = KnobDrag.Vertical(), resetValue = 0.0, style = GlassKnobStyle(marks = 21, showsValue = true))
            }
            KnobSample("A texture in the middle") { Knob(gain, { gain = it }, "Tone", formats.number(2), it, style = GlassKnobStyle(KnobFace.Textured(Texture.Wood), marks = 21, pointer = KnobPointer.Dot)) }
            KnobSample("A chicken-head, whole numbers only") {
                Knob(drive, { drive = it }, "Drive", formats.number(0), it, scale = ValueScale(0.0..10.0, 1.0, 0), style = GlassKnobStyle(marks = 11, pointer = KnobPointer.Handle, showsArc = false))
            }
            KnobSample("Logarithmic, 20 Hz to 20 kHz") {
                Knob(frequency, { frequency = it }, "Frequency", formats.number(0), it, scale = ValueScale(20.0..20_000.0, precision = 0, taper = ValueScale.Taper.Logarithmic), style = GlassKnobStyle(marks = 31, showsValue = true))
            }
            KnobSample("A Soldano: up to 11") {
                Knob(
                    preamp, { preamp = it }, "Preamp", formats.number(1), it, scale = ValueScale(1.0..11.0, precision = 1),
                    style = GlassKnobStyle(KnobFace.Solid(c.fixedBlack), 0.5f, numbers = KnobNumbers.Inside, numberInterval = 1.0, numberText = formats.number(0), pointer = KnobPointer.Dot, showsArc = false, showsValue = true),
                )
            }
        }
    }
    Sample("A Marshall: numbered 0 to 10, it rests between them") {
        AmpPanel(BackdropStyle.Textured(Texture.Leather)) {
            Knob(
                amp, { amp = it }, "Presence", formats.number(2), it, scale = ten, startAngle = -150f, endAngle = 150f,
                style = GlassKnobStyle(
                    KnobFace.Solid(c.fixedGold), marks = 11, numbers = KnobNumbers.Outside, numberInterval = 1.0, numberText = formats.number(0), showsArc = false, showsValue = true,
                    markColor = c.fixedGold, numberColor = c.fixedGold, valueColor = c.fixedGold, pointerColor = c.fixedBlack,
                ),
            )
        }
    }
    Sample("A Fender blackface: numbers on a black skirt, 1 to 10") {
        AmpPanel(BackdropStyle.BrushedMetal) {
            Knob(
                amp.coerceAtLeast(1.0), { amp = it }, "Treble", formats.number(2), it, scale = ValueScale(1.0..10.0), startAngle = -150f, endAngle = 150f,
                style = GlassKnobStyle(
                    KnobFace.Solid(c.fixedBlack), 1f, numbers = KnobNumbers.Inside, numberInterval = 1.0, numberText = formats.number(0), pointer = KnobPointer.Dot, showsArc = false, showsValue = true,
                    numberColor = c.fixedWhite, pointerColor = c.fixedWhite,
                ),
            )
        }
    }
    Sample("A Mesa Boogie: black knobs on diamond plate") {
        AmpPanel(BackdropStyle.Textured(Texture.MetalPlate)) {
            Knob(
                amp, { amp = it }, "Gain", formats.number(2), it, scale = ten, startAngle = -150f, endAngle = 150f,
                style = GlassKnobStyle(
                    KnobFace.Solid(c.fixedBlack), 0.9f, marks = 21, numbers = KnobNumbers.Outside, numberInterval = 1.0, numberText = formats.number(0), showsArc = false, showsValue = true,
                    markColor = c.fixedWhite, numberColor = c.fixedWhite, valueColor = c.fixedWhite, pointerColor = c.fixedWhite,
                ),
            )
        }
    }
    Sample("Chrome domes: a dimple, a stud") {
        listOf(KnobPointer.ChromeDimple to Texture.Slate, KnobPointer.ChromeStud to Texture.LeatherRed).forEach { (pointer, texture) ->
            AmpPanel(BackdropStyle.Textured(texture)) {
                Knob(
                    amp, { amp = it }, "Bass", formats.number(2), it, scale = ten, startAngle = -150f, endAngle = 150f,
                    style = GlassKnobStyle(
                        KnobFace.Chrome, 1f, marks = 11, numbers = KnobNumbers.Outside, numberInterval = 1.0, numberText = formats.number(0), pointer = pointer, showsArc = false, showsValue = true,
                        markColor = c.fixedCream, numberColor = c.fixedCream, valueColor = c.fixedCream,
                    ),
                )
            }
        }
    }
    Sample("ProvideKnobStyle: every knob on a panel, one line") {
        OnBackdrop(BackdropStyle.Textured(Texture.Leather)) {
            ProvideKnobStyle(GlassKnobStyle(KnobFace.Chrome, 1f, marks = 11, pointer = KnobPointer.ChromeStud, showsArc = false, markColor = c.fixedCream)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                    listOf("Bass", "Middle", "Treble").forEach { name ->
                        Column(Modifier.weight(1f), Arrangement.spacedBy(Spacing.Small), Alignment.CenterHorizontally) {
                            Knob(amp, { amp = it }, name, formats.number(1), Modifier.fillMaxWidth(), scale = ten)
                            Text(name, color = c.fixedCream, style = VitralTheme.typography.detail)
                        }
                    }
                }
            }
        }
    }
    Sample("JogDial: endless") {
        JogDial(turned, { turned += it }, "Scrub", Modifier.size(200.dp).align(Alignment.CenterHorizontally))
        Text("${(turned / 15).roundToInt()} steps", Modifier.align(Alignment.CenterHorizontally), VitralTheme.colors.inkMuted)
    }
}

@Composable
fun GalleryScope.FadersPage() {
    val c = VitralTheme.colors
    val two = formats.number(2)
    val none = formats.number(0)
    var level by rememberSaveable { mutableStateOf(0.4) }
    var brightness by rememberSaveable { mutableStateOf(70.0) }
    var kelvin by rememberSaveable { mutableStateOf(5_500.0) }
    var tint by rememberSaveable { mutableStateOf(0.0) }
    var exposure by rememberSaveable { mutableStateOf(0.35) }
    Sample("Labels in every place") {
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                Fader(level, { level = it }, "Level", two)
                Fader(level, { level = it }, "Opacity", two, labels = FaderLabels.Top)
                Fader(level, { level = it }, "Mix", two, labels = FaderLabels.Start)
                Fader(level, { level = it }, "Wet", two, labels = FaderLabels.End)
                Fader(level, { level = it }, "Blend", two, labels = FaderLabels.Bottom)
                Fader(level, {}, "Disabled", two, enabled = false, labels = FaderLabels.Top)
            }
        }
    }
    Sample("A volume panel's: thick, the value inside") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large), verticalAlignment = Alignment.CenterVertically) {
            Fader(brightness, { brightness = it }, "Brightness", none, Modifier.weight(1f), scale = ValueScale(0.0..100.0, precision = 0), labels = FaderLabels.Inside, style = GlassFaderStyle(48.dp, FaderThumb.None))
            Fader(level, { level = it }, "Volume", two, Modifier.height(160.dp), orientation = Orientation.Vertical, style = GlassFaderStyle(56.dp, FaderThumb.None))
        }
    }
    Sample("A photo editor's: from the middle, gradients, a double tap resets") {
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                Fader(
                    kelvin, { kelvin = it }, "Temperature", none, scale = ValueScale(2_000.0..50_000.0, precision = 0, taper = ValueScale.Taper.Logarithmic), resetValue = 5_500.0, labels = FaderLabels.Top,
                    style = GlassFaderStyle(gradient = listOf(c.washTeal, c.fixedWhite, c.washAmber)),
                )
                Fader(
                    tint, { tint = it }, "Tint", none, scale = ValueScale(-150.0..150.0, precision = 0), detents = listOf(0.0), resetValue = 0.0, labels = FaderLabels.Top,
                    style = GlassFaderStyle(gradient = listOf(c.washGreen, c.fixedWhite, c.washPink)),
                )
                Fader(exposure, { exposure = it }, "Exposure", two, scale = ValueScale(-5.0..5.0), origin = 0.0, detents = listOf(0.0), resetValue = 0.0, labels = FaderLabels.Top)
            }
        }
    }
    Sample("Upright, with marks and numbers") {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            listOf("Low", "Mid", "High").forEach { band ->
                var boost by rememberSaveable { mutableStateOf(0.0) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Fader(
                        boost, { boost = it }, band, formats.number(1), Modifier.height(200.dp), scale = ValueScale(-12.0..12.0, precision = 1), orientation = Orientation.Vertical, origin = 0.0,
                        detents = listOf(0.0), resetValue = 0.0, style = GlassFaderStyle(marks = 25, numberInterval = 6.0, numberText = none),
                    )
                    Text(band, color = c.inkMuted, style = VitralTheme.typography.detail)
                }
            }
        }
    }
    Sample("A mixing desk: decibels, pushed from anywhere on the strip") {
        // Gains from silence to +6 dB, unity two thirds of the way up, printed in decibels.
        val gain = remember { ValueScale.consoleGain() }
        val desk = ConsoleFaderStyle(listOf(6.0, 0.0, -6.0, -12.0, -24.0, -40.0).map(ValueScale::gainOf) + 0.0, unity = 1.0, tickText = formats.decibels(0), scaleColor = c.fixedWhite)
        OnBackdrop(BackdropStyle.Textured(Texture.MetalPlate), padding = Spacing.Small) {
            ProvideFaderStyle(desk) {
                Row {
                    listOf("Kick", "Snare", "Bass", "Keys").forEach { channel ->
                        var pan by rememberSaveable { mutableStateOf(0.0) }
                        var strip by rememberSaveable { mutableStateOf(1.0) }
                        Column(Modifier.weight(1f).padding(vertical = Spacing.Medium), Arrangement.spacedBy(Spacing.Small), Alignment.CenterHorizontally) {
                            Fader(
                                pan, { pan = it }, "$channel pan", two, Modifier.width(70.dp), scale = ValueScale(-1.0..1.0), origin = 0.0, detents = listOf(0.0), resetValue = 0.0,
                                style = GlassFaderStyle(4.dp, FaderThumb.Capsule),
                            )
                            Fader(strip, { strip = it }, "$channel level", formats.decibels(1), Modifier.height(260.dp), scale = gain, orientation = Orientation.Vertical, drag = FaderDrag.Relative, detents = listOf(1.0), resetValue = 1.0)
                            Text(formats.decibels(1)(strip) + " dB", color = c.fixedWhite, style = VitralTheme.typography.captionSmall)
                            Text(channel, color = c.fixedWhite, style = VitralTheme.typography.detail)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GalleryScope.ControlEventsPage() {
    var turned by rememberSaveable { mutableStateOf(0.3) }
    var pushed by rememberSaveable { mutableStateOf(0.5) }
    var log by rememberSaveable { mutableStateOf(emptyList<String>()) }
    fun note(control: String, event: ControlEvent, change: (Double) -> Unit) {
        when (event) {
            is ControlEvent.Changed -> change(event.value)
            is ControlEvent.Stepped -> change(event.value)
            ControlEvent.ResetRequested -> change(0.5)
            else -> Unit
        }
        val line = "$control: $event"
        // A drag's changes keep to one line.
        log = (if (event is ControlEvent.Changed && log.lastOrNull()?.startsWith("$control: Changed") == true) log.dropLast(1) else log).plus(line).takeLast(8)
    }
    Banner(BannerStyle.Info) { Text("These report what happens to them and change nothing: the page does, as an app driving a remote device would.") }
    Sample("Knob(onEvent = …)") {
        Knob(turned, "Gain", formats.number(2), { note("Knob", it) { value -> turned = value } }, Modifier.size(140.dp).align(Alignment.CenterHorizontally), resetsOnDoubleTap = true, style = GlassKnobStyle(marks = 11, showsValue = true))
    }
    Sample("Fader(onEvent = …)") {
        GlassPanel { Fader(pushed, "Level", formats.number(2), { note("Fader", it) { value -> pushed = value } }, resetsOnDoubleTap = true, labels = FaderLabels.Top) }
    }
    LabelledGroup("What they reported") { CodeBlock(listOf(CodeSpan(log.joinToString("\n").ifEmpty { "Nothing yet: touch one." }))) }
}
