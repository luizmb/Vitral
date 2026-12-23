package lu.ios.vitral.gallery.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import lu.ios.vitral.ActionBar
import lu.ios.vitral.ActionBarButton
import lu.ios.vitral.Badge
import lu.ios.vitral.ButtonDefaults
import lu.ios.vitral.ButtonSize
import lu.ios.vitral.CheckboxRow
import lu.ios.vitral.DateField
import lu.ios.vitral.EntryList
import lu.ios.vitral.FieldContainer
import lu.ios.vitral.FieldStatus
import lu.ios.vitral.GlassIconButton
import lu.ios.vitral.GlassPanel
import lu.ios.vitral.GlassPill
import lu.ios.vitral.GlassTextField
import lu.ios.vitral.IconPicker
import lu.ios.vitral.JumpStepper
import lu.ios.vitral.LatchButton
import lu.ios.vitral.MenuField
import lu.ios.vitral.NumberField
import lu.ios.vitral.PasswordField
import lu.ios.vitral.PrimaryButton
import lu.ios.vitral.RadioGroup
import lu.ios.vitral.SearchField
import lu.ios.vitral.SecondaryButton
import lu.ios.vitral.SegmentedControl
import lu.ios.vitral.SelectionMark
import lu.ios.vitral.StepperField
import lu.ios.vitral.SwatchPicker
import lu.ios.vitral.SwitchRow
import lu.ios.vitral.TimeField
import lu.ios.vitral.ValueField
import lu.ios.vitral.VitralIcons
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.gallery.GalleryScope
import lu.ios.vitral.gallery.Sample
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.stableColorFor

@Composable
fun GalleryScope.ButtonsPage() {
    var muted by rememberSaveable { mutableStateOf(true) }
    var solo by rememberSaveable { mutableStateOf(false) }
    Sample("GlassPill and GlassIconButton") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium), verticalAlignment = Alignment.CenterVertically) {
            GlassPill { Text("Twelve") }
            GlassPill({}, active = true) { Text("Following") }
            GlassIconButton({}) { Icon(painterResource(VitralIcons.Play), "Play") }
        }
    }
    Sample("PrimaryButton") {
        ButtonSize.entries.reversed().forEach { size -> PrimaryButton({}, size = size) { Text(size.name) } }
        PrimaryButton({}) {
            Icon(painterResource(VitralIcons.Play), null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text("Solve")
        }
        PrimaryButton({}, loading = true) { Text("Solving") }
        PrimaryButton({}, enabled = false) { Text("Disabled") }
        PrimaryButton({}, Modifier.fillMaxWidth()) { Text("As wide as its place") }
    }
    Sample("SecondaryButton") {
        SecondaryButton({}) { Text("Cancel") }
        SecondaryButton({}, size = ButtonSize.Small) { Text("Small") }
        SecondaryButton({}, loading = true) { Text("Loading") }
        SecondaryButton({}, destructive = true) { Text("Delete") }
    }
    Sample("LatchButton: a desk's mute and solo") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            LatchButton(muted, { muted = it }) { Text("M") }
            LatchButton(solo, { solo = it }, litColor = VitralTheme.colors.washAmber, litContentColor = VitralTheme.colors.fixedBlack) { Text("S") }
        }
    }
    Sample("ActionBar") {
        GlassPanel(contentPadding = PaddingValues()) {
            ActionBar {
                ActionBarButton({}, { Icon(painterResource(VitralIcons.Play), null) }) { Text("Open") }
                ActionBarButton({}, { Icon(painterResource(VitralIcons.Add), null) }) { Text("Copy") }
                ActionBarButton({}, { Icon(painterResource(VitralIcons.Close), "Delete") }, destructive = true)
            }
        }
    }
}

@Composable
fun GalleryScope.SelectionPage() {
    var track by rememberSaveable { mutableStateOf(true) }
    var grid by rememberSaveable { mutableStateOf(false) }
    Sample("CheckboxRow") {
        GlassPanel {
            CheckboxRow(track, { track = it }) { Text("Track the activity") }
            CheckboxRow(grid, { grid = it }) { Text("Show the grid") }
            CheckboxRow(true, {}, enabled = false) { Text("Disabled") }
        }
    }
    Sample("SwitchRow") {
        GlassPanel {
            SwitchRow(track, { track = it }) { Text("Track the activity") }
            SwitchRow(grid, { grid = it }, supporting = { Text("Lines every 28 dp") }) { Text("Show the grid") }
            SwitchRow(false, {}, enabled = false) { Text("Disabled") }
        }
    }
    Sample("SelectionMark") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
            SelectionMark(true)
            SelectionMark(false)
            SelectionMark(true, shape = VitralTheme.shapes.extraSmall)
            SelectionMark(false, shape = VitralTheme.shapes.extraSmall)
        }
    }
}

@Composable
fun GalleryScope.PickersPage() {
    var scale by rememberSaveable { mutableStateOf("Logarithmic") }
    var method by rememberSaveable { mutableStateOf("Birchall") }
    var days by rememberSaveable { mutableIntStateOf(200) }
    var least by rememberSaveable { mutableIntStateOf(1) }
    Sample("SegmentedControl") {
        GlassPanel {
            SegmentedControl(listOf("Linear", "Logarithmic"), scale, { scale = it }, Modifier.fillMaxWidth()) { Text(it) }
            SegmentedControl(listOf("Day", "Week", "Month"), "Week", {}) { Text(it) }
        }
    }
    Sample("RadioGroup") {
        RadioGroup(listOf("Birchall" to "exact", "Runge-Kutta 4" to "fixed step", "Runge-Kutta 45" to "adaptive"), null, {}, enabled = false, detail = { Text(it.second) }) { Text(it.first) }
        RadioGroup(listOf("Birchall", "Runge-Kutta 4", "Runge-Kutta 45"), method, { method = it }) { Text(it) }
    }
    Sample("JumpStepper") {
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                JumpStepper(days, { days = it }, { if (it < 0) "Minus ${-it}" else "Plus $it" }, coarse = 20, text = formats.whole)
                JumpStepper(least, { least = it }, { if (it < 0) "Minus ${-it}" else "Plus $it" }, coarse = 20, text = formats.whole)
            }
        }
    }
}

@Composable
fun GalleryScope.FieldsPage() {
    var name by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable { mutableStateOf("U-234 Inhalation") }
    var secret by rememberSaveable { mutableStateOf("a secret") }
    var query by rememberSaveable { mutableStateOf("Highway") }
    Sample("GlassTextField") {
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                GlassTextField(name, { name = it }, "Name")
                GlassTextField(model, { model = it }, "Name")
                GlassTextField("0.001", {}, "Step", textStyle = VitralTheme.typography.code, suffix = { Text("d") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        }
    }
    Sample("FieldStatus") {
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                GlassTextField("someone@example.org", {}, "Email", status = FieldStatus.Success(listOf("Looks right.")))
                GlassTextField("0.0001", {}, "Step", suffix = { Text("d") }, status = FieldStatus.Warning(listOf("Small steps take longer.")))
                GlassTextField("abc", {}, "Tolerance", status = FieldStatus.Error(listOf("Must be a number.", "Must be between 1e-14 and 1e-2.")))
                GlassTextField("", {}, "Name", status = FieldStatus.Error())
            }
        }
    }
    Sample("PasswordField") { GlassPanel { PasswordField(secret, { secret = it }, "Access token") } }
    Sample("FieldContainer: a field of your own") {
        GlassPanel { FieldContainer(status = FieldStatus.Warning(listOf("That's a Sunday.")), leadingIcon = { Icon(painterResource(VitralIcons.Info), null) }) { Text("9 May 2027") } }
    }
    Sample("SearchField") {
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                SearchField("", {}, "Name, artist or tag", "Clear")
                SearchField(query, { query = it }, "Name, artist or tag", "Clear")
            }
        }
    }
}

@Composable
fun GalleryScope.FormsPage() {
    var channels by rememberSaveable { mutableStateOf("Stereo") }
    var tempo by rememberSaveable { mutableStateOf("120.5") }
    var bars by rememberSaveable { mutableStateOf(2.0) }
    var day by rememberSaveable { mutableStateOf(20_582L) }
    var picksDay by rememberSaveable { mutableStateOf(false) }
    var minute by rememberSaveable { mutableIntStateOf(1_290) }
    var picksTime by rememberSaveable { mutableStateOf(false) }
    var entries by rememberSaveable { mutableStateOf(listOf("Metronome", "Tempo", "Count in")) }
    var draft by rememberSaveable { mutableStateOf("") }
    val colors = TintNames.zip(VitralTheme.colors.tints.all.map { it.ink })
    var color by rememberSaveable { mutableStateOf("teal") }
    var icon by rememberSaveable { mutableStateOf("Play") }
    Sample("MenuField: a menu of options") { GlassPanel { MenuField(listOf("Mono", "Stereo", "Surround"), channels, { channels = it }) { Text("Channels") } } }
    Sample("ValueField: a value to read") { GlassPanel { ValueField(label = { Text("Length") }) { Text("3:28") } } }
    Sample("NumberField: a number as the app writes it, with a unit") { GlassPanel { NumberField(tempo, { tempo = it }, "Tempo", suffix = { Text("bpm") }) } }
    Sample("StepperField: its label says the value") { GlassPanel { StepperField(bars, { bars = it }, 0.0..8.0, "Fewer bars", "More bars") { Text("Bars before: ${bars.toInt()}") } } }
    Sample("DateField") { GlassPanel { DateField(day, { day = it }, picksDay, { picksDay = it }, formats.date(day)) { Text("Date") } } }
    Sample("TimeField") { GlassPanel { TimeField(minute, { minute = it }, picksTime, { picksTime = it }, formats.time(minute), is24Hour = true) { Text("Doors open") } } }
    Sample("EntryList: entries to remove, and one to add") {
        GlassPanel {
            EntryList(
                entries, { at -> entries = entries.filterIndexed { index, _ -> index != at } }, draft, { draft = it },
                onAdd = {
                    entries = entries + draft
                    draft = ""
                },
                placeholder = "Another name", addText = "Add", removeDescription = { "Remove $it" },
            )
        }
    }
    Sample("SwatchPicker") { GlassPanel { SwatchPicker(colors, colors.first { it.first == color }, { color = it.first }, { it.second }, { it.first }) } }
    Sample("IconPicker, with badges") {
        val icons = listOf("Play" to VitralIcons.Play, "Search" to VitralIcons.Search, "Lock" to VitralIcons.Lock, "Light" to VitralIcons.AppearanceLight, "Dark" to VitralIcons.AppearanceDark)
        GlassPanel {
            IconPicker(icons, icons.first { it.first == icon }, { icon = it.first }, { it.first }) {
                Badge(color = VitralTheme.colors.stableColorFor(it.first), diameter = 28.dp) { Icon(painterResource(it.second), null, Modifier.size(18.dp)) }
            }
        }
    }
}
