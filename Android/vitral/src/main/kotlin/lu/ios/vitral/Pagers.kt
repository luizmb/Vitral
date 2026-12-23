package lu.ios.vitral

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/** How a carousel's pages move. */
public enum class CarouselMotion(internal val turn: Float, internal val fade: Float) {
    /** Side by side, sliding. */
    Slide(0f, 0.3f),

    /** Each page turns in depth as it leaves, like a card flipped over. */
    Flip(70f, 0.5f),
}

/**
 * Pages through content one width at a time: a `HorizontalPager` with Vitral's motion. The page is the
 * [state]'s; see [rememberPagerState][androidx.compose.foundation.pager.rememberPagerState].
 */
@Composable
public fun Carousel(state: PagerState, modifier: Modifier = Modifier, motion: CarouselMotion = CarouselMotion.Slide, inset: Dp = Spacing.Large, page: @Composable (Int) -> Unit) {
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    HorizontalPager(state, modifier) { index ->
        Box(
            Modifier.padding(horizontal = inset).graphicsLayer {
                val away = ((state.currentPage - index) + state.currentPageOffsetFraction).coerceIn(-1f, 1f)
                rotationY = away * motion.turn * direction
                cameraDistance = 12f
                alpha = 1 - abs(away) * motion.fade
            },
        ) { page(index) }
    }
}

/**
 * Where you are among pages, and a way to move: dots that take a tap, or a finger slid along them.
 *
 * @param description what TalkBack says ("Page 2 of 5"), which it can also step through.
 */
@Composable
public fun PageIndicator(state: PagerState, description: (page: Int, count: Int) -> String, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    PageIndicator(state.currentPage, state.pageCount, { scope.launch { state.animateScrollToPage(it) } }, description, modifier)
}

/** A [PageIndicator] for pages counted some other way. */
@Composable
public fun PageIndicator(page: Int, pageCount: Int, onPageChange: (Int) -> Unit, description: (page: Int, count: Int) -> String, modifier: Modifier = Modifier) {
    if (pageCount < 1) return
    val accent = VitralTheme.accent.base
    val other = VitralTheme.colors.inkFaint
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(page)
    val change by rememberUpdatedState(onPageChange)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val place by animateFloatAsState(page.toFloat(), label = "page")
    Box(
        modifier
            .touchTarget()
            .clearAndSetSemantics {
                contentDescription = description(page + 1, pageCount)
                progressBarRangeInfo = ProgressBarRangeInfo(page.toFloat(), 0f..max(pageCount - 1, 1).toFloat(), max(pageCount - 2, 0))
                setProgress {
                    val target = it.roundToInt().coerceIn(0, pageCount - 1)
                    if (target == page) false else { onPageChange(target); true }
                }
            }
            .pointerInput(pageCount, isRtl) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var last = current
                    fun go(x: Float) {
                        val along = ((x / size.width).coerceIn(0f, 0.999f) * pageCount).toInt()
                        val target = if (isRtl) pageCount - 1 - along else along
                        if (target != last) {
                            last = target
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            change(target)
                        }
                    }
                    go(down.position.x)
                    drag(down.id) {
                        it.consume()
                        go(it.position.x)
                    }
                }
            }
            .glass(Glass.Regular, CircleShape)
            .size(16.dp * pageCount + Spacing.Large, 24.dp)
            .drawBehind {
                val pitch = 16.dp.toPx()
                val start = (size.width - pitch * (pageCount - 1)) / 2
                for (dot in 0 until pageCount) {
                    val near = (1 - abs(place - dot)).coerceIn(0f, 1f)
                    val x = start + pitch * (if (isRtl) pageCount - 1 - dot else dot)
                    drawCircle(lerp(other, accent, near), (3.5f + near).dp.toPx(), Offset(x, center.y))
                }
            },
    )
}

/**
 * Pages with their segments on top: tap a segment or swipe the pages, and the two follow each other.
 *
 * @param label what a page's segment shows; see [SegmentedControl].
 */
@Composable
public fun <T> SegmentedPager(pages: List<T>, state: PagerState, modifier: Modifier = Modifier, label: @Composable (T) -> Unit, page: @Composable (T) -> Unit) {
    val scope = rememberCoroutineScope()
    Column(modifier) {
        SegmentedControl(pages, pages[state.targetPage.coerceIn(pages.indices)], { scope.launch { state.animateScrollToPage(pages.indexOf(it)) } }, Modifier.fillMaxWidth().padding(horizontal = Spacing.Medium), label = label)
        Hairline()
        HorizontalPager(state, Modifier.weight(1f, fill = false), verticalAlignment = Alignment.Top) { page(pages[it]) }
    }
}

/**
 * Icons on glass a page at a time, the way a launcher opens a folder: a grid of tiles, dots under it
 * when there's more than one page, and an optional header and footer. Every page is the same height, and
 * only asked for its items as it's shown.
 *
 * @param pageDescription what TalkBack says for the dots ("Page 2 of 5"); `null` for no dots.
 * @param tileHeight every tile's height, so a row lines up.
 */
@Composable
public fun <T> IconGroup(
    items: (page: Int) -> List<T>,
    state: PagerState,
    modifier: Modifier = Modifier,
    columns: Int = 3,
    rows: Int = 3,
    tileHeight: Dp = Sizes.IconTile,
    glass: Glass = VitralTheme.surfaceGlass,
    pageDescription: ((page: Int, count: Int) -> String)? = null,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    tile: @Composable (T) -> Unit,
) {
    GlassPanel(modifier, glass, VitralTheme.shapes.sheet, PaddingValues()) {
        if (header != null) {
            Box(Modifier.padding(Spacing.Large)) { header() }
            Hairline()
        }
        HorizontalPager(state, Modifier.fillMaxWidth(), userScrollEnabled = state.pageCount > 1, verticalAlignment = Alignment.Top) { index ->
            Column(Modifier.padding(Spacing.Large).height(tileHeight * rows + Spacing.Medium * (rows - 1)), Arrangement.spacedBy(Spacing.Medium)) {
                items(index).take(columns * rows).chunked(columns).forEach { row ->
                    Row(Modifier.height(tileHeight), Arrangement.spacedBy(Spacing.Medium)) {
                        row.forEach { Box(Modifier.weight(1f)) { tile(it) } }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (pageDescription != null && state.pageCount > 1) PageIndicator(state, pageDescription, Modifier.align(Alignment.CenterHorizontally))
        if (footer != null) Box(Modifier.padding(horizontal = Spacing.Large).padding(bottom = Spacing.Medium)) { footer() }
    }
}

/** An [IconGroup]'s pages when every item is at hand. */
public fun <T> List<T>.iconPage(page: Int, columns: Int = 3, rows: Int = 3): List<T> = drop(page * columns * rows).take(columns * rows)

/** How many pages an [IconGroup] of [count] items takes: at least one. */
public fun iconPageCount(count: Int, columns: Int = 3, rows: Int = 3): Int = max((count + columns * rows - 1) / max(columns * rows, 1), 1)

/**
 * One icon of an [IconGroup]: the icon, a title of up to two lines and a subtitle, hanging from the same
 * line as its neighbours'.
 *
 * @param picked whether it's picked, while picking; `null` when not. Unpicked ones fade.
 */
@Composable
public fun IconTile(
    onClick: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    subtitle: String? = null,
    picked: Boolean? = null,
    icon: @Composable () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, tween(120), label = "press")
    Column(
        modifier
            .fillMaxWidth()
            .clip(VitralTheme.shapes.medium)
            .combinedClickable(interactions, ripple(), role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .semantics { if (picked != null) selected = picked }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (picked == false) 0.6f else 1f
            },
        Arrangement.spacedBy(Spacing.ExtraSmall),
        Alignment.CenterHorizontally,
    ) {
        Box {
            Box(Modifier.size(Sizes.Icon), Alignment.Center) { icon() }
            if (picked != null) SelectionMark(picked, Modifier.align(Alignment.TopEnd).offset(4.dp, (-2).dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = VitralTheme.colors.ink, style = VitralTheme.typography.caption, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.captionSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The tile where the next icon would go: a dashed circle with a plus. */
@Composable
public fun AddIconTile(onClick: () -> Unit, title: String, modifier: Modifier = Modifier, icon: @Composable () -> Unit = { VitralIcon(VitralIcons.Add, null) }) {
    IconTile(onClick, title, modifier) {
        Box(Modifier.size(Sizes.Icon).dashedBorder(VitralTheme.colors.outline, CircleShape, 5.dp, 4.dp), Alignment.Center) { ProvideContent(VitralTheme.colors.inkMuted, content = icon) }
    }
}
