package lu.ios.vitral

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import lu.ios.vitral.tokens.PanelSize
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/** How a workspace shows its panels. */
public enum class WorkspaceMode {
    /** Beside the content, each in its own column: a tablet, a desktop window. */
    Docked,

    /** On glass over the content, which keeps its whole width: a phone on its side, a small window. */
    Floating,

    /** In a sheet the content stays usable behind: a phone upright. */
    Sheet,
    ;

    public companion object {
        /**
         * The mode for a workspace [width] wide whose side panels open [panels] wide, whether open or
         * not, so opening one never moves the other.
         */
        public fun fitting(width: Dp, panels: List<Dp>): WorkspaceMode = when {
            width < Sizes.WorkspaceSheets -> Sheet
            width >= panels.fold(Sizes.WorkspaceContent) { sum, panel -> sum + panel } -> Docked
            else -> Floating
        }
    }
}

/** The side of a workspace a panel is on. */
public enum class PanelSide { Start, End, Bottom }

/** How a panel comes and goes. */
public enum class PanelTransition {
    /** In from its edge. */
    Slide,

    /** In from its edge, fading in. */
    SlideAndFade,

    /** Fading in where it stands. */
    Fade,
}

/** What a workspace's content and panels know about it. */
@Stable
public interface WorkspaceScope {
    /** How it shows its panels now. */
    public val mode: WorkspaceMode
}

private class Scope(override val mode: WorkspaceMode) : WorkspaceScope

/**
 * One of a [Workspace]'s panels.
 *
 * @property visible whether it's open: the app's to say.
 * @property onVisibleChange asks for it to close (its close button, Back, a swipe down, another panel
 *   taking its place).
 * @property size its size across: a side panel's width, the bottom one's height. [limits] keep it.
 * @property onSizeChange called as its inner edge is dragged; `null` for a panel that can't be resized.
 */
@Immutable
public class WorkspacePanel(
    public val visible: Boolean,
    public val onVisibleChange: (Boolean) -> Unit,
    public val limits: PanelSize,
    public val size: Dp = limits.ideal,
    public val onSizeChange: ((Dp) -> Unit)? = null,
    public val content: @Composable WorkspaceScope.() -> Unit,
)

/**
 * Content with panels around it, like an IDE's: a sidebar at the [start], an inspector at the [end], a
 * console at the [bottom]. Docked where there's room, floating over the content at middle widths, in a
 * sheet on a phone held upright. What's in them keeps its state as the width changes.
 *
 * ```
 * Workspace(
 *     closeDescription = "Close",
 *     start = WorkspacePanel(sidebar, { sidebar = it }, PanelSizes.Sidebar) { Files() },
 * ) { Editor() }
 * ```
 *
 * Back closes a sheet, following the gesture. Docked and floating panels leave Back to the screen.
 *
 * @param closeDescription what TalkBack says for a sheet's close button.
 * @param mode how to show the panels; by default what fits the width.
 * @param exclusive one panel at a time, whatever the mode. Sheets always are.
 * @param windowInsets the system's: panels keep clear of it, and the content's are used up on the sides
 *   a docked panel covers.
 */
@Composable
public fun Workspace(
    closeDescription: String,
    modifier: Modifier = Modifier,
    mode: WorkspaceMode? = null,
    exclusive: Boolean = false,
    start: WorkspacePanel? = null,
    end: WorkspacePanel? = null,
    bottom: WorkspacePanel? = null,
    transition: PanelTransition = PanelTransition.SlideAndFade,
    animationSpec: AnimationSpec<Float> = spring(0.88f, 500f),
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    content: @Composable WorkspaceScope.() -> Unit,
) {
    BoxWithConstraints(modifier) {
        val resolved = mode ?: WorkspaceMode.fitting(maxWidth, listOfNotNull(start, end).map { it.limits.ideal })
        val scope = remember(resolved) { Scope(resolved) }
        val panels = listOfNotNull(end?.let { PanelSide.End to it }, start?.let { PanelSide.Start to it }, bottom?.let { PanelSide.Bottom to it })
        OneAtATime(exclusive || resolved == WorkspaceMode.Sheet, panels)
        val shown = PanelSide.entries.associateWith { side ->
            animateFloatAsState(if (panels.any { it.first == side && it.second.visible }) 1f else 0f, animationSpec, label = "panel")
        }
        // A docked panel reaches the screen's edge, so what the system keeps there is on top of the panel's own size.
        val edges = if (resolved == WorkspaceMode.Docked) edgesOf(windowInsets) else emptyMap()
        val beside = listOf(PanelSide.Start to start, PanelSide.End to end).filter { it.second?.visible == true }
        val sizes = sizesFor(resolved, start, end, bottom, beside.fold(maxWidth) { width, (side, _) -> width - (edges[side] ?: 0.dp) }, maxHeight)
        val taken = sizes.mapValues { (side, size) -> size + (edges[side] ?: 0.dp) }
        val behind = rememberGlassSceneState()
        val covered = WindowInsetsSides.Horizontal.let {
            var sides: WindowInsetsSides? = null
            fun cover(side: WindowInsetsSides) { sides = sides?.plus(side) ?: side }
            if (resolved == WorkspaceMode.Docked) {
                if (start?.visible == true) cover(WindowInsetsSides.Start)
                if (end?.visible == true) cover(WindowInsetsSides.End)
                if (bottom?.visible == true) cover(WindowInsetsSides.Bottom)
            }
            sides
        }
        Box(
            Modifier
                .fillMaxSize()
                .besidePanels(resolved, shown, taken)
                .then(if (covered == null) Modifier else Modifier.consumeWindowInsets(windowInsets.only(covered)))
                .then(if (resolved == WorkspaceMode.Docked) Modifier else Modifier.glassSource(behind)),
        ) { scope.content() }
        panels.asReversed().forEach { (side, panel) ->
            key(side) {
                val progress = shown.getValue(side)
                val present by remember(progress) { derivedStateOf { progress.value > 0.001f } }
                if (present || panel.visible) {
                    val body: @Composable () -> Unit = { ProvideContent(VitralTheme.colors.ink, VitralTheme.typography.body) { scope.PanelContent(panel) } }
                    if (resolved == WorkspaceMode.Docked) {
                        Docked(side, panel, sizes.getValue(side), progress, transition, windowInsets, shown, taken, body)
                    } else {
                        ProvideGlassScene(behind) {
                            if (resolved == WorkspaceMode.Floating) {
                                Floating(side, panel, sizes.getValue(side), progress, transition, windowInsets, shown, sizes, body)
                            } else {
                                Sheet(panel, progress, closeDescription, maxHeight, windowInsets, body)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceScope.PanelContent(panel: WorkspacePanel) = panel.content(this)

/** Closes the other panels as one opens, or all but one when that starts to be the rule. */
@Composable
private fun OneAtATime(applies: Boolean, panels: List<Pair<PanelSide, WorkspacePanel>>) {
    val open = panels.filter { it.second.visible }.map { it.first }
    var before by remember { mutableStateOf(emptyList<PanelSide>()) }
    val latest by rememberUpdatedState(panels)
    LaunchedEffect(applies, open) {
        // The one just opened; else the inspector first, usually what was last reached for.
        val kept = (open - before.toSet()).singleOrNull() ?: open.firstOrNull()
        if (applies) latest.filter { it.second.visible && it.first != kept }.forEach { it.second.onVisibleChange(false) }
        before = open
    }
}

/** Each panel's size, never more than there's room for. */
private fun sizesFor(mode: WorkspaceMode, start: WorkspacePanel?, end: WorkspacePanel?, bottom: WorkspacePanel?, width: Dp, height: Dp): Map<PanelSide, Dp> {
    val sides = listOf(start, end).count { it?.visible == true }
    val room = if (mode == WorkspaceMode.Docked) {
        // What's left after the content's share or, when that's too little, an equal one.
        maxOf((width - Sizes.WorkspaceContent) / max(sides, 1), width / (sides + 1))
    } else {
        minOf(width * 0.8f, (width - Spacing.Medium * (sides + 1)) / max(sides, 1))
    }
    fun WorkspacePanel?.within(most: Dp) = if (this == null) 0.dp else minOf(limits.clamp(size), most)
    return mapOf(PanelSide.Start to start.within(room), PanelSide.End to end.within(room), PanelSide.Bottom to bottom.within(height * 0.75f))
}

/** What the system keeps at each side. */
@Composable
private fun edgesOf(insets: WindowInsets): Map<PanelSide, Dp> {
    val system = insets.asPaddingValues()
    val direction = LocalLayoutDirection.current
    return mapOf(
        PanelSide.Start to system.calculateStartPadding(direction),
        PanelSide.End to system.calculateEndPadding(direction),
        PanelSide.Bottom to system.calculateBottomPadding(),
    )
}

/** The content's place: all of it, less the docked panels as far as they've come in. */
private fun Modifier.besidePanels(mode: WorkspaceMode, shown: Map<PanelSide, State<Float>>, sizes: Map<PanelSide, Dp>): Modifier = layout { measurable, constraints ->
    fun taken(side: PanelSide) = if (mode == WorkspaceMode.Docked) (sizes.getValue(side).toPx() * shown.getValue(side).value).roundToInt() else 0
    val start = taken(PanelSide.Start)
    val width = max(constraints.maxWidth - start - taken(PanelSide.End), 0)
    val height = max(constraints.maxHeight - taken(PanelSide.Bottom), 0)
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.placeRelative(start, 0) }
}

/** A panel's place along its side, slid out by as much as it isn't [shown] yet. */
private fun Modifier.atSide(
    side: PanelSide,
    size: Dp,
    progress: State<Float>,
    transition: PanelTransition,
    margin: PaddingValues,
    shown: Map<PanelSide, State<Float>>,
    sizes: Map<PanelSide, Dp>,
    gap: Dp,
): Modifier = graphicsLayer {
    if (transition != PanelTransition.Slide) alpha = progress.value.coerceIn(0f, 1f)
}.layout { measurable, constraints ->
    val left = margin.calculateStartPadding(layoutDirection).roundToPx()
    val right = margin.calculateEndPadding(layoutDirection).roundToPx()
    val top = margin.calculateTopPadding().roundToPx()
    val foot = margin.calculateBottomPadding().roundToPx()
    val away = if (transition == PanelTransition.Fade) 0f else 1 - progress.value
    val across = size.roundToPx()
    fun beside(other: PanelSide) = ((sizes.getValue(other) + gap).toPx() * shown.getValue(other).value).roundToInt()
    val placeable: Placeable
    val x: Int
    val y: Int
    if (side == PanelSide.Bottom) {
        val from = left + beside(PanelSide.Start)
        placeable = measurable.measure(Constraints.fixed(max(constraints.maxWidth - from - right - beside(PanelSide.End), 0), min(across, constraints.maxHeight)))
        x = from
        y = constraints.maxHeight - foot - placeable.height + ((placeable.height + foot) * away).roundToInt()
    } else {
        placeable = measurable.measure(Constraints.fixed(min(across, constraints.maxWidth), max(constraints.maxHeight - top - foot, 0)))
        val out = ((placeable.width + if (side == PanelSide.Start) left else right) * away).roundToInt()
        x = if (side == PanelSide.Start) left - out else constraints.maxWidth - right - placeable.width + out
        y = top
    }
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.placeRelative(x, y) }
}

private fun sidesOf(side: PanelSide) = when (side) {
    PanelSide.Start -> WindowInsetsSides.Start + WindowInsetsSides.Vertical
    PanelSide.End -> WindowInsetsSides.End + WindowInsetsSides.Vertical
    PanelSide.Bottom -> WindowInsetsSides.Bottom
}

@Composable
private fun Docked(
    side: PanelSide,
    panel: WorkspacePanel,
    size: Dp,
    progress: State<Float>,
    transition: PanelTransition,
    insets: WindowInsets,
    shown: Map<PanelSide, State<Float>>,
    sizes: Map<PanelSide, Dp>,
    content: @Composable () -> Unit,
) {
    Box(Modifier.zIndex(1f).atSide(side, sizes.getValue(side), progress, transition, PaddingValues(), shown, sizes, 0.dp)) {
        Box(Modifier.fillMaxSize().then(SurfaceElement(Finish(glass = VitralTheme.surfaceGlass), RectangleShape, SurfaceKind.Plain, elevated = false)).clipToBounds().windowInsetsPadding(insets.only(sidesOf(side)))) { content() }
        Hairline(Modifier.align(innerEdge(side)), if (side == PanelSide.Bottom) Orientation.Horizontal else Orientation.Vertical)
        ResizeHandle(side, panel, size, Modifier.align(innerEdge(side)))
    }
}

@Composable
private fun Floating(
    side: PanelSide,
    panel: WorkspacePanel,
    size: Dp,
    progress: State<Float>,
    transition: PanelTransition,
    insets: WindowInsets,
    shown: Map<PanelSide, State<Float>>,
    sizes: Map<PanelSide, Dp>,
    content: @Composable () -> Unit,
) {
    val direction = LocalLayoutDirection.current
    val system = insets.asPaddingValues()
    val margin = PaddingValues(
        system.calculateStartPadding(direction) + Spacing.Medium,
        system.calculateTopPadding() + Spacing.Medium,
        system.calculateEndPadding(direction) + Spacing.Medium,
        system.calculateBottomPadding() + Spacing.Medium,
    )
    Box(Modifier.zIndex(1f).atSide(side, size, progress, transition, margin, shown, sizes, Spacing.Medium)) {
        val shape = VitralTheme.shapes.sheet
        Box(Modifier.fillMaxSize().glass(Glass.Regular, shape, elevated = true).clip(shape).consumeWindowInsets(insets)) { content() }
        ResizeHandle(side, panel, size, Modifier.align(innerEdge(side)))
    }
}

private fun innerEdge(side: PanelSide) = when (side) {
    PanelSide.Start -> Alignment.CenterEnd
    PanelSide.End -> Alignment.CenterStart
    PanelSide.Bottom -> Alignment.TopCenter
}

/** A strip on a panel's inner edge that resizes it. */
@Composable
private fun ResizeHandle(side: PanelSide, panel: WorkspacePanel, size: Dp, modifier: Modifier) {
    val resize by rememberUpdatedState(panel.onSizeChange ?: return)
    val current by rememberUpdatedState(size)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val context = LocalContext.current
    val icon = remember(side) { PointerIcon(android.view.PointerIcon.getSystemIcon(context, if (side == PanelSide.Bottom) android.view.PointerIcon.TYPE_VERTICAL_DOUBLE_ARROW else android.view.PointerIcon.TYPE_HORIZONTAL_DOUBLE_ARROW)) }
    Spacer(
        modifier
            .then(if (side == PanelSide.Bottom) Modifier.fillMaxWidth().height(Spacing.ExtraLarge) else Modifier.fillMaxHeight().width(Spacing.ExtraLarge))
            .pointerHoverIcon(icon)
            .pointerInput(side, isRtl) {
                var dragged = 0.dp
                detectDragGestures(onDragStart = { dragged = current }) { change, by ->
                    change.consume()
                    dragged += when (side) {
                        PanelSide.Bottom -> -by.y
                        PanelSide.Start -> if (isRtl) -by.x else by.x
                        PanelSide.End -> if (isRtl) by.x else -by.x
                    }.toDp()
                    resize(panel.limits.clamp(dragged))
                }
            },
    )
}

/** The heights a sheet rests at, as shares of the workspace's. */
private val Rests = listOf(1 / 3f, 2 / 3f, 1f)

@Composable
private fun Sheet(panel: WorkspacePanel, progress: State<Float>, closeDescription: String, height: Dp, insets: WindowInsets, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    var rest by rememberSaveable { mutableFloatStateOf(Rests.first()) }
    val share = remember { Animatable(rest) }
    val back = remember { Animatable(0f) }
    val full = with(LocalDensity.current) { height.toPx() }
    val close by rememberUpdatedState(panel.onVisibleChange)
    BackProgress(panel.visible, back) { close(false) }
    val drag = rememberDraggableState { scope.launch { share.snapTo((share.value - it / full).coerceIn(0f, 1f)) } }
    val shape = VitralTheme.shapes.sheet.let { it.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)) }
    Column(
        Modifier
            .zIndex(2f)
            .fillMaxSize()
            .layout { measurable, constraints ->
                val tall = (full * share.value).roundToInt()
                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, max(tall, 0)))
                // Down by what isn't shown yet, and a little as the back gesture goes.
                val down = tall * (1 - progress.value) + tall * back.value * 0.25f
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, constraints.maxHeight - tall + down.roundToInt()) }
            }
            .glass(Glass.Regular, shape, elevated = true)
            .clip(shape)
            .pointerInput(Unit) { detectTapGestures { } }
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom).let { if (share.targetValue < 1f) it else it.union(insets.only(WindowInsetsSides.Top)) })
            .semantics { isTraversalGroup = true },
    ) {
        Box(
            Modifier.fillMaxWidth().draggable(
                drag,
                Orientation.Vertical,
                onDragStopped = { speed ->
                    // Where a flick would carry it, then the nearest rest; well under the lowest closes it.
                    val aim = share.value - speed / full * 0.15f
                    if (aim < Rests.first() * 0.6f) {
                        close(false)
                    } else {
                        rest = Rests.minBy { abs(it - aim) }
                    }
                    scope.launch { share.animateTo(rest, spring(0.88f, 500f)) }
                },
            ),
        ) {
            Spacer(Modifier.align(Alignment.TopCenter).padding(top = Spacing.Small).size(32.dp, 4.dp).background(VitralTheme.colors.inkFaint, CircleShape))
            GlassIconButton({ close(false) }, Modifier.align(Alignment.CenterEnd).padding(end = Spacing.Small, top = Spacing.ExtraSmall)) { VitralIcon(VitralIcons.Close, closeDescription) }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

/** Shows or hides a workspace's panel: its side's symbol, filled in the accent while it's open. */
@Composable
public fun PanelToggle(side: PanelSide, checked: Boolean, onCheckedChange: (Boolean) -> Unit, contentDescription: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val icon = when (side) {
        PanelSide.Start -> if (checked) R.drawable.vitral_ic_left_panel_open_fill1 else VitralIcons.PanelLeading
        PanelSide.End -> if (checked) R.drawable.vitral_ic_right_panel_open_fill1 else VitralIcons.PanelTrailing
        PanelSide.Bottom -> if (checked) R.drawable.vitral_ic_bottom_panel_open_fill1 else VitralIcons.PanelBottom
    }
    Box(modifier.size(Sizes.HitTarget).clip(CircleShape).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange).alpha(if (enabled) 1f else DISABLED), Alignment.Center) {
        VitralIcon(icon, contentDescription, size = 24.dp, tint = if (checked) VitralTheme.accent.base else VitralTheme.colors.ink)
    }
}
