package lu.ios.vitral.gallery.pages

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import lu.ios.vitral.ActionBar
import lu.ios.vitral.ActionBarButton
import lu.ios.vitral.AddCard
import lu.ios.vitral.AddIconTile
import lu.ios.vitral.Backdrop
import lu.ios.vitral.BackdropStyle
import lu.ios.vitral.Badge
import lu.ios.vitral.ButtonSize
import lu.ios.vitral.Carousel
import lu.ios.vitral.CarouselMotion
import lu.ios.vitral.Glass
import lu.ios.vitral.GlassCard
import lu.ios.vitral.GlassList
import lu.ios.vitral.GlassPanel
import lu.ios.vitral.GlassScene
import lu.ios.vitral.GlassTextField
import lu.ios.vitral.Hairline
import lu.ios.vitral.IconGroup
import lu.ios.vitral.IconTile
import lu.ios.vitral.LabelledGroup
import lu.ios.vitral.ListRow
import lu.ios.vitral.MessageBubble
import lu.ios.vitral.MessageComposer
import lu.ios.vitral.MessageSide
import lu.ios.vitral.Monogram
import lu.ios.vitral.MonogramStack
import lu.ios.vitral.PageIndicator
import lu.ios.vitral.PanelList
import lu.ios.vitral.RowAction
import lu.ios.vitral.RowState
import lu.ios.vitral.SecondaryButton
import lu.ios.vitral.SegmentedPager
import lu.ios.vitral.Stat
import lu.ios.vitral.Swatch
import lu.ios.vitral.SwatchPlaceholder
import lu.ios.vitral.SwatchStack
import lu.ios.vitral.SwipeActions
import lu.ios.vitral.SwitchRow
import lu.ios.vitral.Tag
import lu.ios.vitral.TagCloud
import lu.ios.vitral.TagDefaults
import lu.ios.vitral.ToggleTag
import lu.ios.vitral.ValueField
import lu.ios.vitral.VitralIcons
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.gallery.GalleryScope
import lu.ios.vitral.gallery.R
import lu.ios.vitral.gallery.Sample
import lu.ios.vitral.glass
import lu.ios.vitral.glassSection
import lu.ios.vitral.iconPage
import lu.ios.vitral.iconPageCount
import lu.ios.vitral.rememberReorderState
import lu.ios.vitral.reorderable
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.stableColorFor

@Composable
fun GalleryScope.PanelsPage() {
    Sample("GlassPanel") {
        GlassPanel(Modifier.fillMaxWidth()) {
            Text("Glass holding its content, padded.")
            Text("It takes the theme's glass.", color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail)
        }
    }
    Sample("PanelList and ListRow") {
        PanelList {
            ListRow { Text("A title") }
            ListRow(subtitle = { Text("Respiratory tract") }, detail = { Text("2.1e-4") }) { Text("Lungs") }
            ListRow(onClick = {}, leading = { Swatch(VitralTheme.colors.washTeal) }, subtitle = { Text("It leads somewhere") }, showChevron = true) { Text("Blood") }
            ListRow(trailing = { Tag { Text("Intake") } }) { Text("Liver") }
        }
    }
    Sample("RowState") {
        PanelList {
            ListRow { Text("Normal") }
            ListRow(state = RowState.Selected) { Text("Selected") }
            ListRow(state = RowState.Highlighted(), subtitle = { Text("Firing, playing, just changed") }) { Text("Highlighted") }
            ListRow(state = RowState.Dimmed, subtitle = { Text("Missing, unavailable") }) { Text("Dimmed") }
        }
    }
    Sample("Hairline") {
        GlassPanel {
            Hairline()
            Row(Modifier.height(48.dp).padding(top = Spacing.Medium)) { Hairline(orientation = Orientation.Vertical, modifier = Modifier.fillMaxHeight()) }
        }
    }
}

private data class Compartment(val id: Int, val name: String, val kind: String, val activity: String, val isFiring: Boolean = false)

private val Compartments = listOf(
    Compartment(0, "Lungs", "Respiratory tract", "2.1e-4"), Compartment(1, "Blood", "Transfer", "6.8e-5", true), Compartment(2, "Liver", "Systemic", "3.3e-5"),
    Compartment(3, "Kidneys", "Systemic", "1.2e-5"), Compartment(4, "Bone surface", "Systemic", "4.0e-6"),
)

/** The list: every change is reported to it, and it makes them. */
@Composable
fun GalleryScope.ListsPage(padding: PaddingValues) {
    var compartments by remember { mutableStateOf(Compartments) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    var title by rememberSaveable { mutableStateOf("Highway to Hell") }
    var countsIn by rememberSaveable { mutableStateOf(true) }
    val list = rememberLazyListState()
    val reorder = rememberReorderState(list) { from, to ->
        compartments = compartments.toMutableList().apply {
            val target = indexOfFirst { it.id == to }
            add(target, removeAt(indexOfFirst { it.id == from }))
        }
    }
    val system = WindowInsets.safeDrawing.asPaddingValues()
    GlassScene({ Backdrop(BackdropStyle.Glow()) }) {
        GlassList(state = list, contentPadding = PaddingValues(Spacing.Large, padding.calculateTopPadding() + system.calculateTopPadding(), Spacing.Large, system.calculateBottomPadding())) {
            glassSection(compartments, { it.id }, "Swipe a row, or hold its handle to move it", { Text("${compartments.size}") }) { compartment ->
                SwipeActions(
                    listOf(
                        RowAction("Delete", VitralIcons.Close, destructive = true) { compartments = compartments - compartment },
                        RowAction(if (compartment.isFiring) "Quiet" else "Fire", VitralIcons.Play, color = VitralTheme.colors.counterAccent) {
                            compartments = compartments.map { if (it.id == compartment.id) it.copy(isFiring = !it.isFiring) else it }
                        },
                    ),
                ) {
                    ListRow(
                        onClick = { selected = compartment.id },
                        state = if (compartment.isFiring) RowState.Highlighted() else if (selected == compartment.id) RowState.Selected else RowState.Normal,
                        leading = { Swatch(VitralTheme.colors.stableColorFor(compartment.name)) },
                        subtitle = { Text(compartment.kind) },
                        detail = { Text(compartment.activity) },
                        trailing = { Icon(painterResource(R.drawable.drag), "Move", Modifier.reorderable(reorder, compartment.id)) },
                    ) { Text(compartment.name) }
                }
            }
            glassSection("Fields and switches") {
                GlassTextField(title, { title = it }, "Title", Modifier.padding(vertical = Spacing.Small))
                SwitchRow(countsIn, { countsIn = it }) { Text("Count in") }
            }
            glassSection((1..200).toList(), { "step $it" }, "Two hundred rows, drawn as they're reached") { ListRow(detail = { Text(formats.number(1)(it * 0.5)) }) { Text("Step $it") } }
        }
    }
}

@Composable
fun GalleryScope.CardsPage() {
    val c = VitralTheme.colors
    Sample("AddCard") { AddCard({}) { Text("New model") } }
    Sample("A title and a subtitle") { GlassCard({ Text("U-234 Inhalation") }, subtitle = { Text("ICRP 137, Type S") }) }
    Sample("With a header and content, to tap") {
        GlassCard({ Text("U-238 Ingestion") }, onClick = {}, header = { SwatchStack(listOf(c.washTeal, c.washViolet, c.washPink, c.washAmber, c.washGreen, c.info, c.danger)) }, subtitle = { Text("ICRP 137, f1 = 0.02") }) {
            TagCloud { listOf("Uranium", "Ingestion", "53 compartments").forEach { Tag { Text(it) } } }
        }
    }
    Sample("With a footer") {
        GlassCard(
            { Text("Cs-137 Ingestion") },
            subtitle = { Text("Edited yesterday") },
            footer = {
                ActionBar {
                    ActionBarButton({}, { Icon(painterResource(VitralIcons.Play), null) }) { Text("Solve") }
                    ActionBarButton({}, { Icon(painterResource(VitralIcons.Close), "Delete") }, destructive = true)
                }
            },
        )
    }
}

private val Songs = listOf(
    "Highway to Hell", "Hells Bells", "Back in Black", "Crazy Train", "Paranoid", "Iron Man", "Ace of Spades", "Smoke on the Water", "Black Night", "Run to the Hills", "The Trooper",
    "Holy Diver", "Rainbow in the Dark", "Breaking the Law", "Painkiller", "Crazy", "Whole Lotta Love", "Kashmir", "Immigrant Song", "Children of the Grave",
)

@Composable
fun GalleryScope.IconGroupsPage() {
    var picked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    fun pick(song: String) { picked = if (song in picked) picked - song else picked + song }
    Sample("IconGroup with a header, dots and a footer") {
        IconGroup(
            { Songs.iconPage(it) },
            rememberPagerState { iconPageCount(Songs.size) },
            pageDescription = { page, count -> "Page $page of $count" },
            header = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (picked.isEmpty()) "Classics" else "${picked.size} picked", Modifier.weight(1f), style = VitralTheme.typography.title)
                    if (picked.isNotEmpty()) SecondaryButton({ picked = emptyList() }, size = ButtonSize.Small) { Text("Done") }
                }
            },
            footer = { Text("${Songs.size} songs. Hold one to pick.", color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail) },
        ) { song -> IconTile({ if (picked.isNotEmpty()) pick(song) }, song, onLongClick = { pick(song) }, subtitle = "Band", picked = if (picked.isEmpty()) null else song in picked) { Monogram(song) } }
    }
    Sample("AddIconTile first, four across, no dots") {
        IconGroup({ listOf(null) + Songs.take(7) }, rememberPagerState { 1 }, columns = 4, rows = 2) { song ->
            if (song == null) AddIconTile({}, "Add") else IconTile({}, song) { Monogram(song) }
        }
    }
}

@Composable
fun GalleryScope.CarouselPage() {
    val c = VitralTheme.colors
    val pages = listOf("Inhalation" to c.washTeal, "Ingestion" to c.washViolet, "Injection" to c.washPink, "Wound" to c.washAmber)
    CarouselMotion.entries.forEach { motion ->
        LabelledGroup("CarouselMotion.${motion.name}") {
            val state = rememberPagerState { pages.size }
            Carousel(state, motion = motion) { page ->
                GlassPanel(Modifier.fillMaxWidth().height(160.dp), glass = Glass.Clear.tinted(pages[page].second.copy(alpha = 0.4f))) { Text(pages[page].first, style = VitralTheme.typography.title) }
            }
            PageIndicator(state, { page, count -> "Page $page of $count" }, Modifier.align(Alignment.CenterHorizontally))
        }
    }
    Sample("SegmentedPager") {
        GlassPanel(contentPadding = PaddingValues(vertical = Spacing.Small)) {
            SegmentedPager(listOf("Properties", "Colours"), rememberPagerState { 2 }, Modifier.height(200.dp), { Text(it) }) { page ->
                Column(Modifier.fillMaxWidth().padding(Spacing.Large)) {
                    if (page == "Properties") ValueField(label = { Text("Half-life") }) { Text("2.45e5 y") } else SwatchStack(pages.map { it.second })
                }
            }
        }
    }
}

@Composable
fun GalleryScope.TagsPage() {
    val c = VitralTheme.colors
    var on by rememberSaveable { mutableStateOf(listOf("#rock")) }
    Sample("Tag and TagCloud") { TagCloud { listOf("Uranium", "Inhalation", "Type S", "Twelve compartments", "ICRP 137", "Default").forEach { Tag { Text(it) } } } }
    Sample("TagDefaults") {
        TagCloud {
            Tag { Text("plain") }
            Tag(colors = TagDefaults.tinted(c.washViolet)) { Text("tinted") }
            Tag(colors = TagDefaults.filled(), icon = { Icon(painterResource(VitralIcons.Checkmark), null) }) { Text("filled") }
            Tag(colors = TagDefaults.tint(c.tints.pink)) { Text("a tint") }
        }
    }
    Sample("ToggleTag") { TagCloud { listOf("#rock", "#metal", "#live").forEach { tag -> ToggleTag(tag in on, { on = if (it) on + tag else on - tag }) { Text(tag) } } } }
    Sample("Swatch and SwatchStack") {
        val all = listOf(c.washTeal, c.washViolet, c.washPink, c.washAmber, c.washGreen, c.info, c.danger, c.success)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) { all.take(5).forEach { Swatch(it) } }
        SwatchStack(all.take(4))
        SwatchStack(all)
        SwatchStack(all.take(3), diameter = 40.dp) { "${it + 1}" }
    }
    Sample("SwatchPlaceholder") { SwatchPlaceholder(diameter = 40.dp) }
    Sample("Badge") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
            Badge { Text("AC") }
            Badge(color = c.washAmber) { Text("🎸") }
            Badge(color = c.washViolet, gradient = true) { Icon(painterResource(VitralIcons.Play), null, Modifier.size(34.dp)) }
        }
    }
    Sample("Monogram and MonogramStack") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium), verticalAlignment = Alignment.CenterVertically) {
            Monogram("Black Sabbath")
            Monogram("Motörhead", diameter = 40.dp)
            MonogramStack(listOf("Deep Purple", "Rainbow", "Dio", "Whitesnake", "Judas Priest"))
        }
    }
    Sample("Stat") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
            Stat("53 compartments", icon = { Icon(painterResource(VitralIcons.Info), null) }) { Text("53") }
            Stat("128 transfers", icon = { Icon(painterResource(VitralIcons.ChevronForwardDouble), null) }) { Text("128") }
        }
    }
}

@Composable
fun GalleryScope.ConversationPage() {
    var draft by rememberSaveable { mutableStateOf("") }
    var said by rememberSaveable { mutableStateOf(listOf("Which compartment gets the most?")) }
    Sample("MessageBubble") {
        MessageBubble(MessageSide.Theirs, author = { Text("Claude") }) { Text("The lungs, for the first thirty days; then the bone surface overtakes them.") }
        said.forEach { MessageBubble(MessageSide.Mine) { Text(it) } }
    }
    Sample("MessageComposer, with something of the app's before the send button") {
        MessageComposer(
            draft,
            { draft = it },
            {
                said = said + draft
                draft = ""
            },
            "Ask about the model",
            "Send",
            accessory = { Icon(painterResource(VitralIcons.Add), "Attach") },
        )
    }
    Sample("MessageComposer, waiting for a reply") { MessageComposer("And after a year?", {}, {}, "Ask about the model", "Send", busy = true) }
}
