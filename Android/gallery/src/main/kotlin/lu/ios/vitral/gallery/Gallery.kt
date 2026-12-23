package lu.ios.vitral.gallery

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import lu.ios.vitral.AdaptiveSheet
import lu.ios.vitral.Appearance
import lu.ios.vitral.AppearancePicker
import lu.ios.vitral.BackdropStyle
import lu.ios.vitral.CodeBlock
import lu.ios.vitral.EdgeFadeDepth
import lu.ios.vitral.GlassCard
import lu.ios.vitral.GlassIconButton
import lu.ios.vitral.ListRow
import lu.ios.vitral.Page
import lu.ios.vitral.PanelList
import lu.ios.vitral.ProvideGlassScene
import lu.ios.vitral.SwatchStack
import lu.ios.vitral.Tag
import lu.ios.vitral.TagCloud
import lu.ios.vitral.VitralIcons
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.edgeFade
import lu.ios.vitral.gallery.GalleryPage.*
import lu.ios.vitral.gallery.pages.*
import lu.ios.vitral.glassSource
import lu.ios.vitral.rememberGlassSceneState
import lu.ios.vitral.tokens.Spacing

/** The Gallery's shelves: the tokens and resources, then the components by what they're for. */
enum class GallerySection(val title: String, val subtitle: String, val pages: List<GalleryPage>) {
    Tokens("Tokens", "The values everything is built from: colours, spacing, radii, sizes, type and glass.", listOf(Colors, Spacings, Radius, Measures, Type, Materials)),
    Resources("Resources", "Icons and images that ship with Vitral, and wallpapers an app can take.", listOf(Icons, Images, Textures, Wallpapers)),
    Surfaces("Surfaces", "What things are made of and sit on: glass, finishes, tints, backdrops, overlays.", listOf(Finishes, Tints, Appearances, Backdrops, Overlays)),
    Controls("Controls", "What a finger changes: buttons, switches, pickers, fields, knobs, faders.", listOf(Buttons, Selection, Pickers, Fields, Forms, Knobs, Faders, ControlEvents)),
    Collections("Collections", "Many things at once: lists, cards, icon groups, carousels, tags.", listOf(Panels, Lists, Cards, IconGroups, Carousels, Tags, Conversation)),
    Feedback("Feedback", "What the app says back: banners, empty and error states, progress.", listOf(Banners, EmptyStates, Progress)),
    Layout("Layout and content", "How a screen is laid out, and code on it.", listOf(Workspaces, Code)),
}

/** Every page of the Gallery. */
enum class GalleryPage(val title: String, val subtitle: String, val content: @Composable GalleryScope.() -> Unit) {
    Colors("Colours", "VitralTheme.colors, light and dark", { ColorsPage() }),
    Spacings("Spacing", "Spacing: gaps and padding", { SpacingPage() }),
    Radius("Corner radii", "Radii, VitralTheme.shapes", { RadiiPage() }),
    Measures("Sizes", "Sizes: controls, marks and hairlines", { SizesPage() }),
    Type("Type", "VitralTheme.typography", { TypePage() }),
    Materials("Glass", "Modifier.glass: regular, clear, sheer, veiled, tinted", { GlassPage() }),
    Icons("Icons", "VitralIcons, by role", { IconsPage() }),
    Images("Images", "Illustration, for empty and error states", { ImagesPage() }),
    Textures("Textures", "Every repeating pattern", { TexturesPage() }),
    Wallpapers("Wallpapers", "Generated, and photos an app copies in", { WallpapersPage() }),
    Finishes("Finishes", "Finish: glass, a fill, a sheen", { FinishesPage() }),
    Tints("Tints and accents", "VitralTheme.colors.tints, ProvideAccent", { TintsPage() }),
    Appearances("Appearance", "AppearancePicker, a theme inside a theme", { AppearancePage() }),
    Backdrops("Backdrops", "Backdrop, GlassScene", { BackdropsPage() }),
    Overlays("Overlays", "GlassOverlay, AdaptiveSheet, Modifier.edgeFade", { OverlaysPage() }),
    Buttons("Buttons", "PrimaryButton, SecondaryButton, ActionBar", { ButtonsPage() }),
    Selection("Checkboxes and switches", "CheckboxRow, SwitchRow, SelectionMark", { SelectionPage() }),
    Pickers("Pickers", "SegmentedControl, RadioGroup, JumpStepper", { PickersPage() }),
    Fields("Fields", "GlassTextField, PasswordField, SearchField", { FieldsPage() }),
    Forms("Forms", "MenuField, NumberField, StepperField, DateField, TimeField, EntryList", { FormsPage() }),
    Knobs("Knobs", "Knob, GlassKnobStyle, JogDial", { KnobsPage() }),
    Faders("Faders", "Fader, GlassFaderStyle, ConsoleFaderStyle", { FadersPage() }),
    ControlEvents("Control events", "Knob and Fader with onEvent", { ControlEventsPage() }),
    Panels("Panels and rows", "GlassPanel, PanelList, ListRow, SectionLabel", { PanelsPage() }),
    Lists("GlassList", "glassSection, SwipeActions, reorderable", { }),
    Cards("Cards", "GlassCard, with header and footer; AddCard", { CardsPage() }),
    IconGroups("Icon groups", "IconGroup, IconTile, AddIconTile: a launcher's folder", { IconGroupsPage() }),
    Carousels("Carousel", "Carousel, PageIndicator, SegmentedPager", { CarouselPage() }),
    Tags("Tags and swatches", "Tag, ToggleTag, TagCloud, Swatch, Badge, Monogram, Stat", { TagsPage() }),
    Conversation("Conversation", "MessageBubble, MessageComposer", { ConversationPage() }),
    Banners("Banners", "Banner, a preset for each kind of message", { BannersPage() }),
    EmptyStates("Empty and error states", "EmptyState, ErrorState", { EmptyStatesPage() }),
    Progress("Progress", "ProgressPanel, over the content", { ProgressPage() }),
    Workspaces("Workspace", "Panels beside the content, an IDE's way", { }),
    Code("Code", "CodeBlock, SyntaxTheme", { CodePage() }),
}

/** What a page can ask of the Gallery. */
interface GalleryScope {
    val formats: Formats
    fun show(page: GalleryPage)
    fun showCode(title: String)
}

/**
 * The Gallery: its shelves, a shelf's pages, a page. On a wide screen the shelves stay beside the page.
 */
@Composable
fun Gallery(appearance: Appearance, onAppearanceChange: (Appearance) -> Unit, firstPage: GalleryPage?, firstScroll: Int) {
    var section by rememberSaveable { mutableStateOf<GallerySection?>(null) }
    var page by rememberSaveable { mutableStateOf(firstPage) }
    var code by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = remember {
        object : GalleryScope {
            override val formats = Formats(Locale.UK)
            override fun show(page_: GalleryPage) { page = page_ }
            override fun showCode(title: String) { code = title }
        }
    }
    BackHandler(page != null || section != null) { if (page != null) page = null else section = null }
    val bar = Bar(page?.title ?: section?.title ?: "Vitral", (page != null || section != null).let { can -> if (can) ({ if (page != null) page = null else section = null }) else null }, appearance, onAppearanceChange)
    val shown = page
    // Each keeps its scroll and its state apart from the others'.
    key(shown, section) {
        when {
            shown == GalleryPage.Lists -> BarredScreen(bar) { scope.ListsPage(it) }
            shown == GalleryPage.Workspaces -> WorkspacesScreen(bar)
            shown != null -> {
                val scroll = rememberScrollState(if (shown == firstPage) firstScroll else 0)
                BarredScreen(bar) { padding -> Page(backdrop = if (shown == GalleryPage.Finishes) BackdropStyle.Glow() else BackdropStyle.Grid(), scrollState = scroll, contentPadding = padding) { shown.content.invoke(scope) } }
            }
            else -> BarredScreen(bar) { padding ->
                Page(contentPadding = padding) { if (section == null) Home { section = it } else PageList(section!!.pages) { page = it } }
            }
        }
    }
    code?.let { title ->
        AdaptiveSheet({ code = null }, LocalConfiguration.current.screenWidthDp < 600) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.Large), Arrangement.spacedBy(Spacing.Medium)) {
                Text(title, style = VitralTheme.typography.title)
                CodeBlock(sampleCode(LocalContext.current.assets, title))
            }
        }
    }
}

/** What a screen's top bar shows. */
class Bar(val title: String, val onBack: (() -> Unit)?, val appearance: Appearance, val onAppearanceChange: (Appearance) -> Unit, val actions: @Composable () -> Unit = {})

/** A screen under a floating bar: what scrolls under it shows through its glass, and fades at the edge. */
@Composable
fun BarredScreen(bar: Bar, fades: Boolean = true, content: @Composable (PaddingValues) -> Unit) {
    val scene = rememberGlassSceneState()
    val top = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxSize().background(VitralTheme.colors.backdrop)) {
        Box(Modifier.glassSource(scene).then(if (fades) Modifier.edgeFade(top = top + 72.dp, depth = EdgeFadeDepth.Deep) else Modifier)) { content(PaddingValues(start = Spacing.Large, top = 72.dp, end = Spacing.Large, bottom = Spacing.ExtraLarge)) }
        ProvideGlassScene(scene) {
            Row(
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)).fillMaxWidth().padding(horizontal = Spacing.Large, vertical = Spacing.Small),
                Arrangement.spacedBy(Spacing.Small),
                Alignment.CenterVertically,
            ) {
                bar.onBack?.let { GlassIconButton(it) { Icon(painterResource(VitralIcons.ChevronBack), "Back") } }
                Text(bar.title, Modifier.weight(1f).semantics { heading() }, VitralTheme.colors.ink, style = VitralTheme.typography.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                bar.actions()
                AppearancePicker(bar.appearance, bar.onAppearanceChange, "Match system", "Light", "Dark")
            }
        }
    }
}

/** One card per shelf. */
@Composable
private fun Home(onSelect: (GallerySection) -> Unit) {
    val colors = VitralTheme.colors
    Adaptive(300.dp, Spacing.Large) {
        GallerySection.entries.forEach { section ->
            val swatches = when (section) {
                GallerySection.Tokens -> listOf(colors.accent, colors.warning, colors.danger, colors.ink, colors.inkFaint)
                GallerySection.Resources -> listOf(colors.inkMuted, colors.accentTop)
                GallerySection.Surfaces -> listOf(colors.washTeal, colors.washViolet, colors.washPink)
                GallerySection.Controls -> listOf(colors.accent, colors.counterAccent)
                GallerySection.Collections -> listOf(colors.washAmber, colors.washGreen, colors.washTeal, colors.washViolet)
                GallerySection.Feedback -> listOf(colors.info, colors.success, colors.warning, colors.danger)
                GallerySection.Layout -> listOf(colors.neutralSurface, colors.ink)
            }
            GlassCard({ Text(section.title) }, onClick = { onSelect(section) }, header = { SwatchStack(swatches) }, subtitle = { Text(section.subtitle) }) {
                TagCloud { section.pages.forEach { Tag { Text(it.title) } } }
            }
        }
    }
}

@Composable
private fun PageList(pages: List<GalleryPage>, onSelect: (GalleryPage) -> Unit) {
    PanelList { pages.forEach { ListRow(onClick = { onSelect(it) }, subtitle = { Text(it.subtitle) }, showChevron = true) { Text(it.title) } } }
}
