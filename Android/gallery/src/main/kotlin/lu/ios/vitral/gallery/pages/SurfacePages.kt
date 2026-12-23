package lu.ios.vitral.gallery.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import lu.ios.vitral.AdaptiveSheet
import lu.ios.vitral.Appearance
import lu.ios.vitral.AppearancePicker
import lu.ios.vitral.Backdrop
import lu.ios.vitral.BackdropStyle
import lu.ios.vitral.CheckboxRow
import lu.ios.vitral.EdgeFadeDepth
import lu.ios.vitral.Fader
import lu.ios.vitral.FaderLabels
import lu.ios.vitral.FaderThumb
import lu.ios.vitral.Finish
import lu.ios.vitral.Glass
import lu.ios.vitral.GlassCard
import lu.ios.vitral.GlassFaderStyle
import lu.ios.vitral.GlassOverlay
import lu.ios.vitral.GlassPanel
import lu.ios.vitral.GlassPill
import lu.ios.vitral.GlassScene
import lu.ios.vitral.LabelledGroup
import lu.ios.vitral.ListRow
import lu.ios.vitral.Obscuring
import lu.ios.vitral.PanelList
import lu.ios.vitral.PrimaryButton
import lu.ios.vitral.ProgressPanel
import lu.ios.vitral.ProvideAccent
import lu.ios.vitral.ProvideControlFinish
import lu.ios.vitral.SecondaryButton
import lu.ios.vitral.SectionLabel
import lu.ios.vitral.SegmentedControl
import lu.ios.vitral.SwitchRow
import lu.ios.vitral.Tag
import lu.ios.vitral.TagCloud
import lu.ios.vitral.TagDefaults
import lu.ios.vitral.Texture
import lu.ios.vitral.ToggleTag
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.edgeFade
import lu.ios.vitral.finish
import lu.ios.vitral.gallery.Adaptive
import lu.ios.vitral.gallery.GalleryScope
import lu.ios.vitral.gallery.OnBackdrop
import lu.ios.vitral.gallery.R
import lu.ios.vitral.gallery.Sample
import lu.ios.vitral.glass
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.counterAccents

/** A backdrop with its name, and whether it's drawn in code or a picture. */
private class Entry(val name: String, val style: BackdropStyle) {
    val isDrawn get() = style !is BackdropStyle.Textured && style !is BackdropStyle.Picture
}

@Composable
private fun textureShelves(): List<Pair<String, List<Entry>>> = Texture.Family.entries.map { family ->
    val drawn = when (family) {
        Texture.Family.Woods -> listOf(Entry("Wood, drawn", BackdropStyle.Wood))
        Texture.Family.Metals -> listOf(Entry("BusFloor", BackdropStyle.BusFloor()), Entry("BusFloor(45f)", BackdropStyle.BusFloor(45f)), Entry("BrushedMetal", BackdropStyle.BrushedMetal))
        else -> emptyList()
    }
    family.name to drawn + Texture.entries.filter { it.family == family }.map { Entry(it.name, BackdropStyle.Textured(it)) }
} + (
    "Paper" to listOf(
        Entry("Grid", BackdropStyle.Grid()), Entry("Grid(scale = 0.3f)", BackdropStyle.Grid(scale = 0.3f)), Entry("Dots", BackdropStyle.Dots()),
        Entry("Guilloche", BackdropStyle.Guilloche()), Entry("Paper", BackdropStyle.Paper),
    )
)

@Composable
private fun wallpaperShelves(): List<Pair<String, List<Entry>>> {
    val c = VitralTheme.colors
    return listOf(
        "Generated" to listOf(
            Entry("Mesh", BackdropStyle.Mesh(listOf(c.accent, c.warning, c.success, c.danger))),
            Entry("Aurora", BackdropStyle.Aurora()),
            Entry("Aurora, warm", BackdropStyle.Aurora(listOf(c.washPink, c.washAmber, c.washViolet))),
            Entry("Glow", BackdropStyle.Glow()),
            Entry("Glow, sunset", BackdropStyle.Glow(listOf(c.washAmber, c.washPink, c.danger))),
            Entry("Waves", BackdropStyle.Waves()),
            Entry("Waves, violet", BackdropStyle.Waves(c.washViolet)),
            Entry("Laser", BackdropStyle.Laser()),
            Entry("Laser, violet", BackdropStyle.Laser(listOf(c.washViolet, c.washPink))),
            Entry("Contours", BackdropStyle.Contours()),
            Entry("Contours, dusk", BackdropStyle.Contours(listOf(c.washViolet, c.washPink, c.washAmber, c.washViolet))),
            Entry("Fractal", BackdropStyle.Fractal()),
            Entry("Fractal, ember", BackdropStyle.Fractal(listOf(c.fixedBlack, c.counterAccent, c.washAmber, c.fixedCream))),
        ),
        "Photos" to Photos.map { Entry(it.title, BackdropStyle.Picture(ImageBitmap.imageResource(it.image))) },
        "Plain" to listOf(Entry("Plain", BackdropStyle.Plain)),
    )
}

private class Photo(val image: Int, val title: String, val credit: String)

private val Photos = listOf(
    Photo(R.drawable.wallpaper_earthrise, "Earthrise", "NASA, Apollo 8 crew (William Anders), 1968"),
    Photo(R.drawable.wallpaper_blue_marble, "The Blue Marble", "NASA, Apollo 17 crew, 1972"),
    Photo(R.drawable.wallpaper_aurora, "Earth's limb with an aurora", "NASA, Expedition 58 crew, ISS, 2019"),
    Photo(R.drawable.wallpaper_orbital_sunrise, "An orbital sunrise", "NASA, Expedition 71 crew, ISS, 2024"),
)

@Composable
private fun Shelves(shelves: List<Pair<String, List<Entry>>>, tile: Dp) = shelves.forEach { (title, entries) ->
    LabelledGroup(title) {
        Adaptive(tile) {
            entries.forEach { entry ->
                GlassScene({ Backdrop(entry.style) }, Modifier.height(tile).clip(VitralTheme.shapes.medium)) {
                    Row(Modifier.fillMaxSize().padding(Spacing.ExtraSmall), Arrangement.spacedBy(Spacing.ExtraSmall), Alignment.Bottom) {
                        GlassPill(contentPadding = PaddingValues(horizontal = Spacing.Small), modifier = Modifier.weight(1f, fill = false)) { Text(entry.name, style = VitralTheme.typography.captionSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }
    }
}

@Composable
fun GalleryScope.TexturesPage() = Shelves(textureShelves(), 96.dp)

@Composable
fun GalleryScope.WallpapersPage() {
    Shelves(wallpaperShelves(), 150.dp)
    Sample("Credits") { PanelList { Photos.forEach { ListRow(subtitle = { Text(it.credit) }) { Text(it.title) } } } }
}

@Composable
fun GalleryScope.BackdropsPage() {
    (textureShelves() + wallpaperShelves()).flatMap { it.second }.filter { it.isDrawn || it.name in listOf("Linen", "Leather", "Slate", "Earthrise") }.forEach { entry ->
        LabelledGroup(entry.name) { OnBackdrop(entry.style) { GlassSampler() } }
    }
}

/** A handful of components in the theme's glass. */
@Composable
fun GlassSampler() {
    var shows by rememberSaveable { mutableStateOf(true) }
    var span by rememberSaveable { mutableStateOf("Week") }
    PanelList {
        ListRow(subtitle = { Text("Twelve compartments") }, detail = { Text("3.2 Bq") }) { Text("Inhalation") }
        SwitchRow(shows, { shows = it }, Modifier.padding(horizontal = Spacing.Large)) { Text("Show grid") }
    }
    SegmentedControl(listOf("Day", "Week", "Month"), span, { span = it }) { Text(it) }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        PrimaryButton({}) { Text("Save") }
        SecondaryButton({}) { Text("Cancel") }
    }
}

@Composable
fun finishes(): List<Pair<String, Finish>> = VitralTheme.colors.let { c ->
    listOf(
        "glass()" to Finish.glass(), "solid" to Finish.solid(c.accent), "gradient" to Finish.gradient(listOf(c.washViolet, c.washPink)), "texture" to Finish.texture(Texture.Denim),
        "Chrome" to Finish.Chrome, "aqua" to Finish.aqua(c.accent), "aqua, graphite" to Finish.aqua(c.fixedSilver),
    )
}

@Composable
fun layeredFinishes(): List<Pair<String, Finish>> = VitralTheme.colors.let { c ->
    listOf(
        "glass, aqua(0.4f)" to Finish.glass().withSheen(Finish.Sheen.aqua(0.4f)), "solid, aqua()" to Finish.solid(c.washGreen).withSheen(Finish.Sheen.aqua()),
        "gradient, gloss" to Finish.gradient(listOf(c.washAmber, c.counterAccent)).withSheen(gloss = 1f), "texture, gloss and rim" to Finish.texture(Texture.Wood).withSheen(gloss = 1f, rim = 1f),
    )
}

@Composable
private fun levels(): List<Pair<String, Finish>> = VitralTheme.colors.let { c ->
    listOf(
        "Glass.Regular" to Finish.glass(Glass.Regular), "Glass.Clear" to Finish.glass(Glass.Clear), "Glass.Sheer" to Finish.glass(Glass.Sheer),
        "Clear, tinted 0.3" to Finish.glass(Glass.Clear.tinted(c.accent.copy(alpha = 0.3f))),
        "aqua.onGlass(0.15f)" to Finish.aqua(c.accent).onGlass(amount = 0.15f), "aqua.onGlass(0.4f)" to Finish.aqua(c.accent).onGlass(amount = 0.4f),
        "texture.onGlass(0.3f)" to Finish.texture(Texture.Denim).onGlass(amount = 0.3f), "gradient.onGlass(0.5f)" to Finish.gradient(listOf(c.washViolet, c.washPink)).onGlass(amount = 0.5f),
        "glass, aqua(0.2f)" to Finish.glass().withSheen(Finish.Sheen.aqua(0.2f)), "glass, aqua(0.6f)" to Finish.glass().withSheen(Finish.Sheen.aqua(0.6f)),
    )
}

@Composable
private fun FinishGrid(finishes: List<Pair<String, Finish>>) = Adaptive(150.dp, Spacing.Medium) {
    finishes.forEach { (name, finish) ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
            PrimaryButton({}, finish = finish) { Text("Button") }
            Text(name, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail)
        }
    }
}

@Composable
private fun SaveAndCancel() = Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
    PrimaryButton({}) { Text("Save") }
    SecondaryButton({}) { Text("Cancel") }
}

@Composable
fun GalleryScope.FinishesPage() {
    val c = VitralTheme.colors
    var level by rememberSaveable { mutableStateOf(0.6) }
    val text = formats.number(2)
    Sample("PrimaryButton(finish = …)") { FinishGrid(finishes()) }
    Sample("A sheen over anything: Finish.withSheen") { FinishGrid(layeredFinishes()) }
    Sample("Levels: clearance, tint, onGlass, a sheen's strength") { FinishGrid(levels()) }
    Sample("No finish: glass") { GlassPanel { SaveAndCancel() } }
    Sample("VitralTheme(controlFinish = …): clearer, the main action tinted") {
        ProvideControlFinish(Finish.glass().withSheen(Finish.Sheen.aqua(0.25f))) { GlassPanel { SaveAndCancel() } }
    }
    Sample("Fader thumbs and fills") {
        GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                Fader(level, { level = it }, "Glass, the default", text, labels = FaderLabels.Top)
                Fader(level, { level = it }, "Glass with a sheen", text, labels = FaderLabels.Top, style = GlassFaderStyle(thumbFinish = Finish.glass().withSheen(Finish.Sheen.aqua(0.4f))))
                Fader(level, { level = it }, "Aqua, thumb and fill", text, labels = FaderLabels.Top, style = GlassFaderStyle(14.dp, thumbFinish = Finish.aqua(c.fixedSilver), fillFinish = Finish.aqua(c.accent)))
                Fader(
                    level, { level = it }, "Thick, a gradient with a sheen", text, labels = FaderLabels.Inside,
                    style = GlassFaderStyle(48.dp, FaderThumb.None, fillFinish = Finish.gradient(listOf(c.washViolet, c.washPink)).withSheen(Finish.Sheen.aqua())),
                )
            }
        }
    }
    Sample("ProvideControlFinish(Finish.aqua(…)), on a whole group") {
        ProvideControlFinish(Finish.aqua(c.accent)) {
            GlassPanel {
                SaveAndCancel()
                Fader(level, { level = it }, "Volume", text, Modifier.padding(top = Spacing.Large), labels = FaderLabels.Top)
            }
        }
    }
}

@Composable
fun GalleryScope.TintsPage() {
    val tints = TintNames.zip(VitralTheme.colors.tints.all)
    Sample("TagDefaults.tint") { TagCloud { tints.forEach { (name, tint) -> Tag(colors = TagDefaults.tint(tint)) { Text(name) } } } }
    Sample("A flat surface: TintColors.surface and ink") {
        Adaptive(140.dp) { tints.forEach { (name, tint) -> ListRow(Modifier.background(tint.surface, VitralTheme.shapes.medium), subtitle = { Text("Compartment") }) { Text(name, color = tint.ink) } } }
    }
    listOf("graph paper" to BackdropStyle.Grid(), "waves" to BackdropStyle.Waves(), "linen" to BackdropStyle.Textured(Texture.Linen)).forEach { (name, backdrop) ->
        LabelledGroup("Tinted glass over $name") {
            OnBackdrop(backdrop, padding = Spacing.Medium) {
                Adaptive(140.dp) { tints.forEach { (title, tint) -> GlassPanel(glass = Glass.Clear.tinted(tint.surface), contentPadding = PaddingValues(Spacing.Medium)) { Text(title, color = tint.ink, style = VitralTheme.typography.bodyStrong) } } }
            }
        }
    }
    Sample("ProvideAccent(VitralTheme.colors.counterAccents)") {
        Adaptive(150.dp, Spacing.Medium) {
            AccentColumn("The accent")
            ProvideAccent(VitralTheme.colors.counterAccents) { AccentColumn("The counter-accent") }
        }
    }
    Sample("Two series") {
        val (first, second) = VitralTheme.colors.accent to VitralTheme.colors.counterAccent
        GlassPanel {
            Spacer(
                Modifier.fillMaxWidth().height(140.dp).drawBehind {
                    listOf(first to listOf(0.2f, 0.35f, 0.3f, 0.55f, 0.5f, 0.7f, 0.65f, 0.85f), second to listOf(0.6f, 0.5f, 0.55f, 0.4f, 0.45f, 0.3f, 0.35f, 0.2f)).forEach { (color, values) ->
                        values.mapIndexed { at, value -> Offset(size.width * at / 7, size.height * (1 - value)) }.zipWithNext().forEach { (from, to) -> drawLine(color, from, to, 2.5.dp.toPx(), StrokeCap.Round) }
                    }
                },
            )
        }
    }
}

@Composable
private fun AccentColumn(title: String) {
    var on by rememberSaveable { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        SectionLabel(title)
        PrimaryButton({}) { Text("Save") }
        GlassPanel(contentPadding = PaddingValues(Spacing.Medium)) {
            CheckboxRow(on, { on = it }) { Text("Track") }
            SwitchRow(on, { on = it }) { Text("Grid") }
            ToggleTag(on, { on = it }) { Text("#fp") }
        }
    }
}

@Composable
fun GalleryScope.AppearancePage() {
    var chosen by rememberSaveable { mutableStateOf(Appearance.System) }
    Sample("AppearancePicker") { AppearancePicker(chosen, { chosen = it }, "Match system", "Light", "Dark") }
    listOf(false, true).forEach { dark ->
        LabelledGroup("VitralTheme(darkTheme = $dark)") {
            VitralTheme(dark, glassEffects = VitralTheme.glassEffects) {
                listOf(BackdropStyle.Textured(Texture.Wood), BackdropStyle.Glow()).forEach { OnBackdrop(it) { GlassSampler() } }
            }
        }
    }
}

@Composable
fun GalleryScope.OverlaysPage() {
    var sheet by rememberSaveable { mutableStateOf(false) }
    Sample("GlassOverlay") { OverlaySample(Obscuring.None) }
    Sample("Obscuring.Strong, a heavy blur") { OverlaySample(Obscuring.Strong) }
    Sample("Obscuring.Dark, darkened") { OverlaySample(Obscuring.Dark) }
    Sample("alignment = Alignment.BottomCenter") { OverlaySample(Obscuring.Soft, Alignment.BottomCenter) }
    Sample("AdaptiveSheet: a bottom sheet, or a panel where there's room") {
        SecondaryButton({ sheet = true }) { Text("Open") }
        if (sheet) {
            AdaptiveSheet({ sheet = false }, compact = LocalConfiguration.current.screenWidthDp < 600) {
                Column(Modifier.padding(Spacing.ExtraLarge), Arrangement.spacedBy(Spacing.Large)) {
                    Text("Inhalation", style = VitralTheme.typography.title)
                    Text("Twelve compartments, from the lungs to the blood and on.")
                    PrimaryButton({ sheet = false }) { Text("Done") }
                }
            }
        }
    }
    Sample("Modifier.edgeFade: content fades where it runs under a bar") { FadeSample(EdgeFadeDepth.Soft) }
    Sample("EdgeFadeDepth.Deep: gone under a floating button") { FadeSample(EdgeFadeDepth.Deep) }
}

@Composable
private fun OverlaySample(obscuring: Obscuring, alignment: Alignment = Alignment.Center) {
    var open by rememberSaveable { mutableStateOf(true) }
    GlassOverlay(
        visible = open,
        onDismissRequest = { open = false },
        overlay = { ProgressPanel("Solving", detail = "Step 120 of 480", progress = { 0.25f }) },
        modifier = Modifier.height(260.dp).clip(VitralTheme.shapes.card),
        alignment = alignment,
        obscuring = obscuring,
    ) {
        OnBackdrop(BackdropStyle.Waves(), Modifier.fillMaxSize()) {
            GlassCard({ Text("Back in Black") }, subtitle = { Text("AC/DC") })
            SecondaryButton({ open = true }) { Text("Solve again") }
        }
    }
}

@Composable
private fun FadeSample(depth: EdgeFadeDepth) {
    Box(Modifier.height(240.dp)) {
        Column(Modifier.edgeFade(bottom = 96.dp, depth = depth).verticalScroll(rememberScrollState())) {
            PanelList { listOf("Lungs", "Blood", "Liver", "Kidneys", "Bone", "Thyroid", "Bladder").forEach { ListRow { Text(it) } } }
            Spacer(Modifier.height(64.dp))
        }
        PrimaryButton({}, Modifier.align(Alignment.BottomCenter)) { Text("Solve") }
    }
}
