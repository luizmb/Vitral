package lu.ios.vitral.gallery.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.roundToInt
import lu.ios.vitral.BackdropStyle
import lu.ios.vitral.Glass
import lu.ios.vitral.GlassDefaults
import lu.ios.vitral.GlassPanel
import lu.ios.vitral.Hairline
import lu.ios.vitral.Illustration
import lu.ios.vitral.IllustrationImage
import lu.ios.vitral.LabelledGroup
import lu.ios.vitral.ListRow
import lu.ios.vitral.PanelList
import lu.ios.vitral.SelectionMark
import lu.ios.vitral.Swatch
import lu.ios.vitral.Tag
import lu.ios.vitral.TagCloud
import lu.ios.vitral.VitralIcons
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.finish
import lu.ios.vitral.gallery.Adaptive
import lu.ios.vitral.gallery.GalleryScope
import lu.ios.vitral.gallery.OnBackdrop
import lu.ios.vitral.gallery.Sample
import lu.ios.vitral.glass
import lu.ios.vitral.tokens.Radii
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

@Composable
fun GalleryScope.ColorsPage() {
    val c = VitralTheme.colors
    listOf(
        "Ink" to listOf("ink" to c.ink, "inkMuted" to c.inkMuted, "inkFaint" to c.inkFaint, "onAccent" to c.onAccent),
        "Accent" to listOf("accent" to c.accent, "accentTop" to c.accentTop, "accentBottom" to c.accentBottom, "accentGlow" to c.accentGlow),
        "Counter-accent" to listOf("counterAccent" to c.counterAccent, "counterAccentTop" to c.counterAccentTop, "counterAccentBottom" to c.counterAccentBottom, "counterAccentGlow" to c.counterAccentGlow),
        "Fixed, the same in light and dark" to listOf("fixedBlack" to c.fixedBlack, "fixedCharcoal" to c.fixedCharcoal, "fixedWhite" to c.fixedWhite, "fixedCream" to c.fixedCream, "fixedGold" to c.fixedGold, "fixedSilver" to c.fixedSilver),
        "Tints" to TintNames.zip(c.tints.all).flatMap { (name, tint) -> listOf("$name.surface" to tint.surface, "$name.ink" to tint.ink) },
        "Feedback" to listOf("info" to c.info, "infoSurface" to c.infoSurface, "success" to c.success, "successSurface" to c.successSurface, "warning" to c.warning, "warningSurface" to c.warningSurface, "danger" to c.danger, "dangerSurface" to c.dangerSurface),
        "Surfaces" to listOf("neutralSurface" to c.neutralSurface, "selectedSurface" to c.selectedSurface, "backdrop" to c.backdrop, "gridLine" to c.gridLine, "gridLineMajor" to c.gridLineMajor, "hairline" to c.hairline, "outline" to c.outline),
    ).forEach { (title, entries) ->
        LabelledGroup(title) {
            PanelList {
                entries.forEach { (name, color) ->
                    ListRow(leading = { Swatch(color, diameter = Sizes.ControlSmall) }, detail = { Text(color.hex()) }) { Text(name) }
                }
            }
        }
    }
}

private fun Color.hex(): String {
    val argb = toArgb()
    val opacity = (alpha * 100).roundToInt()
    return "#%06X".format(Locale.ROOT, argb and 0xFFFFFF) + if (opacity < 100) " $opacity%" else ""
}

val TintNames = listOf("blue", "teal", "green", "amber", "pink", "violet")

@Composable
private fun MeasureList(entries: List<Pair<String, Dp>>) {
    PanelList { entries.forEach { (name, value) -> ListRow(detail = { Text(value.toString()) }) { Text(name) } } }
}

@Composable
fun SpacingPage() = MeasureList(
    listOf(
        "Hairline" to Spacing.Hairline, "ExtraSmall" to Spacing.ExtraSmall, "Small" to Spacing.Small, "Medium" to Spacing.Medium, "Large" to Spacing.Large,
        "ExtraLarge" to Spacing.ExtraLarge, "Huge" to Spacing.Huge,
    ),
)

@Composable
fun SizesPage() = MeasureList(
    listOf(
        "HitTarget" to Sizes.HitTarget, "ControlSmall" to Sizes.ControlSmall, "ControlMedium" to Sizes.ControlMedium, "ControlLarge" to Sizes.ControlLarge,
        "SelectionMark" to Sizes.SelectionMark, "Swatch" to Sizes.Swatch, "Hairline" to Sizes.Hairline,
    ),
)

@Composable
fun RadiiPage() {
    PanelList {
        listOf("ExtraSmall" to Radii.ExtraSmall, "Small" to Radii.Small, "Medium" to Radii.Medium, "Large" to Radii.Large, "Card" to Radii.Card, "Sheet" to Radii.Sheet).forEach { (name, value) ->
            ListRow(
                Modifier.padding(vertical = Spacing.ExtraSmall),
                leading = { Spacer(Modifier.size(Sizes.ControlLarge).glass(GlassDefaults.active(), RoundedCornerShape(value))) },
                detail = { Text(value.toString()) },
            ) { Text(name) }
        }
    }
}

@Composable
fun TypePage() {
    val t = VitralTheme.typography
    listOf(
        "title" to t.title, "body" to t.body, "bodyStrong" to t.bodyStrong, "control" to t.control, "controlSmall" to t.controlSmall, "detail" to t.detail,
        "value" to t.value, "code" to t.code, "codeSmall" to t.codeSmall, "sectionLabel" to t.sectionLabel,
    ).forEach { (name, style) -> LabelledGroup(name) { GlassPanel(Modifier.fillMaxWidth()) { Text("Glass, pieced together: 1,234.5", style = style) } } }
}

/** From clear to regular, the veil the dial in between. */
@Composable
fun glassLadder() = listOf(
    "Glass.Clear" to Glass.Clear, "veiled(0.2f)" to GlassDefaults.veiled(0.2f), "veiled(0.45f), the default" to GlassDefaults.veiled(),
    "veiled(0.7f)" to GlassDefaults.veiled(0.7f), "Glass.Regular" to Glass.Regular,
)

@Composable
fun GalleryScope.GlassPage() {
    listOf("graph paper" to BackdropStyle.Grid(), "the bus floor" to BackdropStyle.BusFloor(), "wood" to BackdropStyle.Wood, "an aurora" to BackdropStyle.Aurora()).forEach { (name, backdrop) ->
        LabelledGroup("Over $name") {
            OnBackdrop(backdrop, padding = Spacing.Medium) {
                glassLadder().forEach { (title, glass) -> ListRow(Modifier.glass(glass, VitralTheme.shapes.medium), subtitle = { Text("Glass over the backdrop") }) { Text(title) } }
            }
        }
    }
    Sample("GlassDefaults.active()") {
        GlassPanel(glass = GlassDefaults.active()) { TagCloud { listOf("Chosen", "glass").forEach { Tag { Text(it) } } } }
    }
    Sample("Modifier.finish: what a control's surface is made of") {
        Adaptive(96.dp, Spacing.Medium) {
            (finishes() + layeredFinishes()).forEach { (name, finish) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
                    Spacer(Modifier.fillMaxWidth().height(32.dp).finish(finish, CircleShape))
                    Text(name, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.captionSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun GalleryScope.IconsPage() {
    val icons = listOf(
        "Checkmark" to VitralIcons.Checkmark, "Close" to VitralIcons.Close, "Add" to VitralIcons.Add, "ChevronBack" to VitralIcons.ChevronBack, "ChevronForward" to VitralIcons.ChevronForward,
        "ChevronBackDouble" to VitralIcons.ChevronBackDouble, "ChevronForwardDouble" to VitralIcons.ChevronForwardDouble, "Warning" to VitralIcons.Warning, "Error" to VitralIcons.Error,
        "Info" to VitralIcons.Info, "Success" to VitralIcons.Success, "Retry" to VitralIcons.Retry, "Play" to VitralIcons.Play, "Search" to VitralIcons.Search, "Clear" to VitralIcons.Clear,
        "Lock" to VitralIcons.Lock, "AppearanceSystem" to VitralIcons.AppearanceSystem, "AppearanceLight" to VitralIcons.AppearanceLight, "AppearanceDark" to VitralIcons.AppearanceDark,
        "PanelLeading" to VitralIcons.PanelLeading, "PanelTrailing" to VitralIcons.PanelTrailing, "PanelBottom" to VitralIcons.PanelBottom,
    )
    Sample("Icon(painterResource(VitralIcons.Search), …)") {
        PanelList { icons.forEach { (name, icon) -> ListRow(leading = { Icon(painterResource(icon), null, tint = VitralTheme.colors.ink) }) { Text(name) } } }
    }
}

@Composable
fun GalleryScope.ImagesPage() {
    Illustration.entries.forEach { LabelledGroup(it.name) { GlassPanel(Modifier.fillMaxWidth()) { IllustrationImage(it, Modifier.align(Alignment.CenterHorizontally)) } } }
}
