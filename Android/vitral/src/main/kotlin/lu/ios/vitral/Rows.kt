package lu.ios.vitral

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import lu.ios.vitral.tokens.Spacing

/** How a row looks for its state, which the app decides. */
@Immutable
public sealed interface RowState {
    public data object Normal : RowState

    /** The chosen one: a wash of the accent behind it. */
    public data object Selected : RowState

    /** Not available now: faded. */
    public data object Dimmed : RowState

    /** Calling for attention (playing, just changed): a wash of [color], or of the counter accent. */
    public data class Highlighted(val color: Color = Color.Unspecified) : RowState
}

/**
 * One line of a list: a title, and as much round it as it needs. TalkBack reads it as one.
 *
 * ```
 * ListRow(onClick = open, subtitle = { Text("Respiratory tract") }, showChevron = true) { Text("Lungs") }
 * ```
 *
 * @param detail a short value before the trailing part, its digits lined up.
 * @param showChevron says the row leads somewhere.
 */
@Composable
public fun ListRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    state: RowState = RowState.Normal,
    subtitle: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    detail: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    title: @Composable () -> Unit,
) {
    val colors = VitralTheme.colors
    val type = VitralTheme.typography
    val wash by animateColorAsState(
        when (state) {
            RowState.Normal, RowState.Dimmed -> VitralTheme.accent.base.copy(alpha = 0f)
            RowState.Selected -> VitralTheme.accent.base.copy(alpha = 0.14f)
            is RowState.Highlighted -> state.color.takeOrElse { colors.counterAccent }.copy(alpha = 0.18f)
        },
        label = "wash",
    )
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind { drawRect(wash) }
            .then(
                if (onClick == null && onLongClick == null) {
                    Modifier.semantics(mergeDescendants = true) { }
                } else {
                    Modifier.combinedClickable(interactionSource, ripple(), enabled, onLongClick = onLongClick, onClick = onClick ?: {})
                },
            )
            .semantics { if (state == RowState.Selected) selected = true }
            .alpha(if (enabled && state != RowState.Dimmed) 1f else DISABLED)
            .heightIn(min = 56.dp)
            .padding(horizontal = Spacing.Large, vertical = Spacing.Small),
        Arrangement.spacedBy(Spacing.Medium),
        Alignment.CenterVertically,
    ) {
        if (leading != null) ProvideContent(colors.inkMuted, content = leading)
        Column(Modifier.weight(1f), Arrangement.spacedBy(Spacing.Hairline)) {
            ProvideContent(colors.ink, if (state == RowState.Selected) type.bodyStrong else type.body, title)
            if (subtitle != null) ProvideContent(colors.inkMuted, type.detail, subtitle)
        }
        if (detail != null) ProvideContent(colors.inkMuted, type.detail.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"), detail)
        if (trailing != null) ProvideContent(colors.inkMuted, type.detail, trailing)
        if (showChevron) VitralIcon(VitralIcons.ChevronForward, null, tint = colors.inkFaint)
    }
}

/**
 * A list of glass rows: a `LazyColumn` with room round it, to fill with [glassSection]s. Everything a
 * `LazyColumn` takes, this does.
 */
@Composable
public fun GlassList(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(Spacing.Large),
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(modifier, state, contentPadding, content = content)
}

/**
 * A section of a lazy list: an optional header over [items] on one piece of glass, its ends rounded,
 * a hairline between each two rows. Only the rows on screen are drawn.
 *
 * @param key what each item is known by, unique in the whole list. Needed for rows to move smoothly,
 *   and for [ReorderState].
 * @param trailing something at the header's end: a count, a button.
 * @param rowPadding for rows that don't pad themselves (plain fields and switches).
 */
public fun <T> LazyListScope.glassSection(
    items: List<T>,
    key: (T) -> Any,
    header: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    rowPadding: PaddingValues = PaddingValues(),
    itemContent: @Composable LazyItemScope.(T) -> Unit,
) {
    if (header != null || trailing != null) {
        item(contentType = "header") {
            Row(Modifier.fillMaxWidth().padding(top = Spacing.Small, bottom = Spacing.Small), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { if (header != null) SectionLabel(header) }
                if (trailing != null) ProvideContent(VitralTheme.colors.inkMuted, VitralTheme.typography.detail, trailing)
            }
        }
    }
    itemsIndexed(items, { _, item -> key(item) }, { _, _ -> "row" }) { index, item ->
        val isFirst = index == 0
        val isLast = index == items.lastIndex
        val none = CornerSize(0.dp)
        val card = VitralTheme.shapes.large
        val shape = card.copy(
            topStart = if (isFirst) card.topStart else none,
            topEnd = if (isFirst) card.topEnd else none,
            bottomStart = if (isLast) card.bottomStart else none,
            bottomEnd = if (isLast) card.bottomEnd else none,
        )
        Column(
            Modifier
                .animateItem()
                .then(SurfaceElement(Finish(glass = VitralTheme.surfaceGlass), shape, SurfaceKind.Plain, elevated = false))
                .clip(shape),
        ) {
            if (!isFirst) Hairline(Modifier.padding(start = Spacing.Large))
            ProvideContent(VitralTheme.colors.ink) { Box(Modifier.padding(rowPadding)) { itemContent(item) } }
        }
    }
    item(contentType = "gap") { Spacer(Modifier.height(Spacing.Large)) }
}

/** A section of a lazy list holding one piece of content, such as a form's fields. */
public fun LazyListScope.glassSection(
    header: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    rowPadding: PaddingValues = PaddingValues(horizontal = Spacing.Large),
    content: @Composable () -> Unit,
) {
    item {
        Column(Modifier.padding(bottom = Spacing.Large), Arrangement.spacedBy(Spacing.Small)) {
            if (header != null || trailing != null) {
                Row(Modifier.fillMaxWidth().padding(top = Spacing.Small), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { if (header != null) SectionLabel(header) }
                    if (trailing != null) ProvideContent(VitralTheme.colors.inkMuted, VitralTheme.typography.detail, trailing)
                }
            }
            GlassPanel(shape = VitralTheme.shapes.large, contentPadding = rowPadding) { content() }
        }
    }
}

/** Something to do to a row, offered by swiping it, by holding it, and to TalkBack. */
@Immutable
public class RowAction(
    public val text: String,
    @param:DrawableRes public val icon: Int? = null,
    public val destructive: Boolean = false,
    public val color: Color = Color.Unspecified,
    public val onClick: () -> Unit,
)

/**
 * A row with [actions] behind its end: swiped in, and past halfway the first one runs. Holding the row
 * offers the same in a menu, and TalkBack lists them.
 */
@Composable
public fun SwipeActions(actions: List<RowAction>, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var width by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    val button = 76.dp
    val open = with(LocalDensity.current) { (button * actions.size).toPx() }
    fun settle(to: Float) = scope.launch { offset.animateTo(to, spring(stiffness = Spring.StiffnessMediumLow)) }
    fun run(action: RowAction) {
        settle(0f)
        action.onClick()
    }
    val drag = rememberDraggableState { delta ->
        val before = offset.value
        val after = (before + if (isRtl) delta else -delta).coerceIn(0f, width.toFloat())
        if (width > 0 && (before > width / 2f) != (after > width / 2f)) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        scope.launch { offset.snapTo(after) }
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clipToBounds()
            .onSizeChanged { width = it.width }
            .semantics { customActions = if (enabled) actions.map { CustomAccessibilityAction(it.text) { it.onClick(); true } } else emptyList() },
    ) {
        Row(Modifier.matchParentSize().clearAndSetSemantics { }, Arrangement.End) {
            actions.asReversed().forEach { action ->
                val color = if (action.destructive) VitralTheme.colors.danger else action.color.takeOrElse { VitralTheme.accent.base }
                Column(
                    Modifier
                        .fillMaxHeight()
                        // The first takes the room a long swipe opens, to say it's the one that runs.
                        .then(if (action === actions.first()) Modifier.layout { measurable, constraints ->
                            val least = button.roundToPx()
                            val wide = max(least, (offset.value - least * (actions.size - 1)).roundToInt())
                            val placeable = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
                            layout(wide, placeable.height) { placeable.place(0, 0) }
                        } else Modifier.width(button))
                        .graphicsLayer { alpha = if (offset.value > 1f) 1f else 0f }
                        .background(color)
                        .clickable(enabled = enabled) { run(action) },
                    Arrangement.Center,
                    Alignment.CenterHorizontally,
                ) {
                    ProvideContent(Color.White, VitralTheme.typography.captionSmall) {
                        action.icon?.let { VitralIcon(it, null) }
                        Text(action.text, maxLines = 1)
                    }
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(-offset.value.roundToInt(), 0) }
                .draggable(
                    drag,
                    Orientation.Horizontal,
                    enabled && actions.isNotEmpty(),
                    onDragStopped = { speed ->
                        val outward = if (isRtl) speed else -speed
                        when {
                            offset.value > width / 2f -> run(actions.first())
                            offset.value > open / 2 && outward > -500 || outward > 800 -> settle(open)
                            else -> settle(0f)
                        }
                    },
                )
                .pointerInput(enabled, actions.isEmpty()) {
                    if (enabled && actions.isNotEmpty()) awaitEachGesture {
                        // Watches for a hold without taking the touch from the row.
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                            }
                        }
                        if (ended == null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            menu = true
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                },
        ) { content() }
        Box(Modifier.align(Alignment.BottomEnd)) {
            VitralMenu(menu, { menu = false }) {
                actions.forEach { action ->
                    MenuItem(
                        action.text,
                        onClick = {
                            menu = false
                            run(action)
                        },
                        destructive = action.destructive,
                        leadingIcon = action.icon?.let { { VitralIcon(it, null) } },
                    )
                }
            }
        }
    }
}

/**
 * Lets a lazy list's rows be dragged into another order. Compose has nothing built in for it.
 *
 * ```
 * val reorder = rememberReorderState(listState) { from, to -> items = items.moved(from, to) }
 * …
 * ListRow(Modifier.reorderable(reorder, item.id)) { … }
 * ```
 */
@Stable
public class ReorderState internal constructor(internal val list: LazyListState, internal val onMove: State<(Any, Any) -> Unit>) {
    /** The key of the row being dragged, or `null`. */
    public var draggedKey: Any? by mutableStateOf(null)
        internal set
    internal var moved by mutableFloatStateOf(0f)

    internal fun drag(by: Float) {
        moved += by
        val key = draggedKey ?: return
        val rows = list.layoutInfo.visibleItemsInfo
        val dragged = rows.firstOrNull { it.key == key } ?: return
        val middle = dragged.offset + moved + dragged.size / 2
        val target = rows.firstOrNull { it.contentType == dragged.contentType && it.key != key && middle.toInt() in it.offset..(it.offset + it.size) } ?: return
        // Only once past its middle, or two rows of different heights would swap for ever.
        val past = if (target.offset > dragged.offset) middle > target.offset + target.size / 2f else middle < target.offset + target.size / 2f
        if (past) {
            moved += if (target.offset > dragged.offset) -target.size else target.size
            onMove.value(key, target.key)
        }
    }

    internal fun end() {
        draggedKey = null
        moved = 0f
    }
}

/** @param onMove called with the keys of the row moved and of the one whose place it takes. */
@Composable
public fun rememberReorderState(listState: LazyListState, onMove: (from: Any, to: Any) -> Unit): ReorderState {
    val move = rememberUpdatedState(onMove)
    return remember(listState) { ReorderState(listState, move) }
}

/** Lets this row, whose item has [key], be held and dragged to another place. */
public fun Modifier.reorderable(state: ReorderState, key: Any): Modifier = this
    .graphicsLayer {
        if (state.draggedKey == key) {
            translationY = state.moved
            shadowElevation = 8.dp.toPx()
        }
    }
    .pointerInput(state, key) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                state.moved = 0f
                state.draggedKey = key
            },
            onDragEnd = state::end,
            onDragCancel = state::end,
        ) { change, by ->
            change.consume()
            state.drag(by.y)
        }
    }
