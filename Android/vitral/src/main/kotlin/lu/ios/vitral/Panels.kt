package lu.ios.vitral

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/** Glass holding its content, padded. */
@Composable
public fun GlassPanel(
    modifier: Modifier = Modifier,
    glass: Glass = VitralTheme.surfaceGlass,
    shape: Shape = VitralTheme.shapes.card,
    contentPadding: PaddingValues = PaddingValues(Spacing.Large),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.glass(glass, shape).clip(shape).padding(contentPadding)) {
        ProvideContent(VitralTheme.colors.ink) { content() }
    }
}

/** Rows on one glass panel, a hairline between each two. */
@Composable
public fun PanelList(
    modifier: Modifier = Modifier,
    glass: Glass = VitralTheme.surfaceGlass,
    shape: Shape = VitralTheme.shapes.card,
    content: @Composable () -> Unit,
) {
    val color = VitralTheme.colors.hairline
    var edges by remember { mutableStateOf(emptyList<Int>()) }
    ProvideContent(VitralTheme.colors.ink) {
        Layout(
            content,
            modifier.glass(glass, shape).clip(shape).fillMaxWidth().drawBehind {
                val inset = Spacing.Large.toPx()
                val isRtl = layoutDirection == LayoutDirection.Rtl
                edges.forEach { y -> drawLine(color, Offset(if (isRtl) 0f else inset, y.toFloat()), Offset(if (isRtl) size.width - inset else size.width, y.toFloat()), Sizes.Hairline.toPx()) }
            },
        ) { measurables, constraints ->
            val rows = measurables.map { it.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)) }
            layout(rows.maxOfOrNull { it.width } ?: constraints.minWidth, rows.sumOf { it.height }) {
                var y = 0
                val found = mutableListOf<Int>()
                rows.forEach {
                    if (y > 0) found += y
                    it.placeRelative(0, y)
                    y += it.height
                }
                if (edges != found) edges = found
            }
        }
    }
}

/** A divider a hair thick, across or upright. */
@Composable
public fun Hairline(modifier: Modifier = Modifier, orientation: Orientation = Orientation.Horizontal, color: Color = VitralTheme.colors.hairline) {
    Spacer(modifier.then(if (orientation == Orientation.Horizontal) Modifier.fillMaxWidth().height(Sizes.Hairline) else Modifier.width(Sizes.Hairline)).background(color))
}

/** A small upper-case header over a group. TalkBack reads it as a heading. */
@Composable
public fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    // Upper case to the eye only, so it's still read as words.
    val locale = LocalConfiguration.current.locales[0]
    Text(
        text.uppercase(locale),
        modifier.padding(horizontal = Spacing.ExtraSmall).clearAndSetSemantics {
            heading()
            contentDescription = text
        },
        color = VitralTheme.colors.inkFaint,
        style = VitralTheme.typography.sectionLabel,
        letterSpacing = 0.5.sp,
    )
}

/** A titled group: a [SectionLabel] over its content, and an optional [accessory] at the label's end. */
@Composable
public fun LabelledGroup(
    label: String,
    modifier: Modifier = Modifier,
    accessory: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier, Arrangement.spacedBy(Spacing.Small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(label, Modifier.weight(1f))
            accessory?.invoke()
        }
        content()
    }
}

/**
 * A scrolling column over a backdrop, as wide as reads well, clear of the system bars and the
 * keyboard while its content scrolls under them.
 *
 * @param contentPadding room kept round the content besides the system's own, for a bar over it.
 */
@Composable
public fun Page(
    modifier: Modifier = Modifier,
    backdrop: BackdropStyle = BackdropStyle.Grid(),
    scrollState: ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.Large, vertical = Spacing.ExtraLarge),
    contentWindowInsets: WindowInsets = WindowInsets.safeDrawing,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassScene({ Backdrop(backdrop) }, modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scrollState).windowInsetsPadding(contentWindowInsets).padding(contentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), Arrangement.spacedBy(Spacing.ExtraLarge), content = content) }
    }
}

/** How [Modifier.edgeFade] leaves the content at the edge. */
public enum class EdgeFadeDepth {
    /** Thinned: still there under a bar. */
    Soft,

    /** Gone by the edge, so a floating button reads on its own. */
    Deep,
}

/**
 * Fades the content out where it runs under a bar, over [top] from the top and [bottom] from the
 * bottom (the bar's or the system inset's height, and a little more).
 */
public fun Modifier.edgeFade(top: Dp = 0.dp, bottom: Dp = 0.dp, depth: EdgeFadeDepth = EdgeFadeDepth.Soft): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val least = Color.Black.copy(alpha = if (depth == EdgeFadeDepth.Soft) 0.3f else 0f)
        // Deep keeps the content away for most of the way, where a bar's title or a button sits.
        val (middle, reach) = if (depth == EdgeFadeDepth.Soft) Color.Black.copy(alpha = 0.6f) to 0.5f else Color.Black.copy(alpha = 0.08f) to 0.7f
        if (top > 0.dp) {
            drawRect(Brush.verticalGradient(0f to least, reach to middle, 1f to Color.Black, endY = top.toPx()), size = Size(size.width, top.toPx()), blendMode = BlendMode.DstIn)
        }
        if (bottom > 0.dp) {
            val from = size.height - bottom.toPx()
            drawRect(Brush.verticalGradient(0f to Color.Black, 1f - reach to middle, 1f to least, startY = from, endY = size.height), Offset(0f, from), Size(size.width, bottom.toPx()), blendMode = BlendMode.DstIn)
        }
    }
