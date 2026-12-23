package lu.ios.vitral.gallery

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lu.ios.vitral.Backdrop
import lu.ios.vitral.BackdropStyle
import lu.ios.vitral.Banner
import lu.ios.vitral.BannerStyle
import lu.ios.vitral.GlassPill
import lu.ios.vitral.GlassScene
import lu.ios.vitral.GlassTextField
import lu.ios.vitral.ListRow
import lu.ios.vitral.Page
import lu.ios.vitral.PanelList
import lu.ios.vitral.PanelSide
import lu.ios.vitral.PanelToggle
import lu.ios.vitral.RadioGroup
import lu.ios.vitral.SectionLabel
import lu.ios.vitral.SegmentedPager
import lu.ios.vitral.Swatch
import lu.ios.vitral.SwitchRow
import lu.ios.vitral.Tag
import lu.ios.vitral.TagCloud
import lu.ios.vitral.TagDefaults
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.Workspace
import lu.ios.vitral.WorkspaceMode
import lu.ios.vitral.WorkspacePanel
import lu.ios.vitral.tokens.PanelSizes
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.stableColorFor

private enum class Choice(val title: String, val subtitle: String, val mode: WorkspaceMode?, val exclusive: Boolean = false) {
    Automatic("Automatic, the default", "Docked when wide, floating at middle widths, sheets when narrow", null),
    Docked("Docked", "Columns beside the content", WorkspaceMode.Docked),
    DockedExclusive("Docked, one at a time", "Opening one closes the others", WorkspaceMode.Docked, true),
    Floating("Floating", "Glass panels over the content", WorkspaceMode.Floating),
    FloatingExclusive("Floating, one at a time", "Opening one closes the others", WorkspaceMode.Floating, true),
    Sheets("Sheets", "One at a time, always", WorkspaceMode.Sheet),
}

/** A whole screen in a workspace: a sidebar, an inspector with pages, a console. */
@Composable
fun WorkspacesScreen(bar: Bar) {
    var choice by rememberSaveable { mutableStateOf(Choice.Automatic) }
    var sidebar by rememberSaveable { mutableStateOf(false) }
    var inspector by rememberSaveable { mutableStateOf(false) }
    var console by rememberSaveable { mutableStateOf(false) }
    var sidebarWidth by rememberSaveable { mutableFloatStateOf(PanelSizes.Sidebar.ideal.value) }
    var inspectorWidth by rememberSaveable { mutableFloatStateOf(PanelSizes.Inspector.ideal.value) }
    var consoleHeight by rememberSaveable { mutableFloatStateOf(PanelSizes.Console.ideal.value) }
    GlassScene({ Backdrop(BackdropStyle.Grid()) }) {
        Workspace(
            closeDescription = "Close",
            mode = choice.mode,
            exclusive = choice.exclusive,
            start = WorkspacePanel(sidebar, { sidebar = it }, PanelSizes.Sidebar, sidebarWidth.dp, { sidebarWidth = it.value }) { Sidebar() },
            end = WorkspacePanel(inspector, { inspector = it }, PanelSizes.Inspector, inspectorWidth.dp, { inspectorWidth = it.value }) { Inspector() },
            bottom = WorkspacePanel(console, { console = it }, PanelSizes.Console, consoleHeight.dp, { consoleHeight = it.value }) { Console() },
        ) {
            BarredScreen(bar) { padding ->
                Page(contentPadding = padding) {
                    GlassPill(Modifier.align(Alignment.CenterHorizontally), contentPadding = PaddingValues(horizontal = Spacing.ExtraSmall)) {
                        PanelToggle(PanelSide.Start, sidebar, { sidebar = it }, "Sidebar")
                        PanelToggle(PanelSide.Bottom, console, { console = it }, "Console")
                        PanelToggle(PanelSide.End, inspector, { inspector = it }, "Inspector")
                    }
                    Banner(BannerStyle.Info) { Text("Showing panels: $mode. Drag a docked or floating panel's inner edge to resize it.") }
                    RadioGroup(Choice.entries, choice, { choice = it }) {
                        Column {
                            Text(it.title)
                            Text(it.subtitle, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Sidebar() {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.Medium), Arrangement.spacedBy(Spacing.Medium)) {
        SectionLabel("Compartments")
        PanelList { listOf("Lungs", "Blood", "Liver", "Kidneys", "Bone").forEach { ListRow(onClick = {}, leading = { Swatch(VitralTheme.colors.stableColorFor(it)) }, subtitle = { Text("Compartment") }) { Text(it) } } }
    }
}

@Composable
private fun Inspector() {
    var tracks by rememberSaveable { mutableStateOf(true) }
    var halfLife by rememberSaveable { mutableStateOf("2.45e5") }
    SegmentedPager(listOf("Properties", "Colours"), rememberPagerState { 2 }, Modifier.fillMaxSize().padding(top = Spacing.Small), { Text(it) }) { page ->
        Column(Modifier.fillMaxWidth().padding(Spacing.Medium), Arrangement.spacedBy(Spacing.Medium)) {
            if (page == "Properties") {
                SectionLabel("Lungs")
                GlassTextField(halfLife, { halfLife = it }, "Half-life", suffix = { Text("y") })
                SwitchRow(tracks, { tracks = it }) { Text("Track") }
            } else {
                SectionLabel("Tint")
                TagCloud { VitralTheme.colors.tints.all.forEachIndexed { index, tint -> Tag(colors = TagDefaults.tint(tint)) { Text("Tint ${index + 1}") } } }
            }
        }
    }
}

private val Log = """
    18:42:07  Solving U-234 inhalation, 12 compartments
    18:42:07  Step 1e-3 d, tolerance 1e-9
    18:42:08  Lungs → Blood  2.1e-4 Bq
    18:42:08  Blood → Liver  6.8e-5 Bq
    18:42:09  Done in 1.84 s
""".trimIndent()

@Composable
private fun Console() {
    SelectionContainer(Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(Spacing.Medium)) { Text(Log, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.codeSmall) }
}
