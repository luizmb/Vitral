package lu.ios.vitral

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import lu.ios.vitral.tokens.Spacing

/** By day, at night, with large text, and right to left. */
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Large text", fontScale = 1.8f)
@Preview(name = "Right to left", locale = "ar")
private annotation class VitralPreviews

@Composable
private fun PreviewScene(content: @Composable ColumnScope.() -> Unit) = VitralTheme(isSystemInDarkTheme()) {
    GlassScene({ Backdrop(BackdropStyle.Waves()) }, Modifier.width(380.dp)) {
        Column(Modifier.padding(Spacing.Large), Arrangement.spacedBy(Spacing.Medium), content = content)
    }
}

@VitralPreviews
@Composable
private fun ButtonsPreview() = PreviewScene {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium), verticalAlignment = Alignment.CenterVertically) {
        PrimaryButton({}) { Text("Save") }
        SecondaryButton({}) { Text("Cancel") }
        LatchButton(true, {}) { Text("M") }
    }
    SegmentedControl(listOf("Day", "Week", "Month"), "Week", {}) { Text(it) }
}

@VitralPreviews
@Composable
private fun ListPreview() = PreviewScene {
    PanelList {
        ListRow(onClick = {}, subtitle = { Text("Respiratory tract") }, detail = { Text("2.1e-4") }, showChevron = true) { Text("Lungs") }
        ListRow(state = RowState.Selected) { Text("Blood") }
        ListRow(state = RowState.Highlighted()) { Text("Liver") }
    }
    GlassCard({ Text("U-238 Ingestion") }, subtitle = { Text("ICRP 137") }) { TagCloud { Tag { Text("Uranium") } } }
}

@VitralPreviews
@Composable
private fun FieldsPreview() = PreviewScene {
    GlassPanel {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
            GlassTextField("U-234", {}, "Name")
            GlassTextField("abc", {}, "Tolerance", status = FieldStatus.Error(listOf("Must be a number.")))
            CheckboxRow(true, {}) { Text("Track") }
            SwitchRow(true, {}) { Text("Show the grid") }
        }
    }
    Banner(BannerStyle.Warning) { Text("Small steps take longer.") }
}

@VitralPreviews
@Composable
private fun KnobAndFaderPreview() = PreviewScene {
    Knob(0.6, {}, "Gain", { "$it" }, Modifier.size(140.dp), style = GlassKnobStyle(marks = 11, showsValue = true))
    Fader(0.4, {}, "Level", { "$it" }, labels = FaderLabels.Top)
}
