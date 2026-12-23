package lu.ios.vitral

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/** How big a button is: its text and the least height it keeps (it grows with the text size). */
public enum class ButtonSize(internal val height: Dp) {
    Small(Sizes.ControlSmall),
    Medium(Sizes.ControlMedium),
    Large(Sizes.ControlLarge),
}

/** What buttons are drawn with. */
public object ButtonDefaults {
    /** The size of an icon beside a button's text. */
    public val IconSize: Dp = 20.dp

    /** The space between a button's icon and its text. */
    public val IconSpacing: Dp = Spacing.Small

    /**
     * The main action's finish: the theme's control finish, its glass tinted with the accent so it
     * still stands out; the accent itself when the theme has none.
     */
    @Composable
    @ReadOnlyComposable
    public fun primaryFinish(): Finish {
        val accent = VitralTheme.accent
        return VitralTheme.controlFinish?.tintingGlass(accent.base.copy(alpha = 0.6f))
            ?: Finish(glass = Glass.Clear, fill = Finish.Fill.Solid(accent.base), amount = 0.88f)
    }

    /** Any other action's: the theme's control finish (silver gel under an Aqua one), or glass. */
    @Composable
    @ReadOnlyComposable
    public fun secondaryFinish(): Finish = VitralTheme.controlFinish?.let {
        if (it.fill is Finish.Fill.Gel && it.glass == null) Finish.aqua(VitralTheme.colors.fixedSilver) else it
    } ?: Finish.glass(Glass.Regular)

    /** What reads on [finish]: light on a colour, black on silver and chrome, else the ink. */
    @Composable
    @ReadOnlyComposable
    public fun contentColorFor(finish: Finish): Color {
        val colors = VitralTheme.colors
        return when {
            finish.fill == Finish.Fill.Chrome || finish.tone == colors.fixedSilver -> colors.fixedBlack
            finish.isColored -> colors.onAccent
            else -> colors.ink
        }
    }
}

/**
 * The main action on a screen, filled with the accent. One per screen, ideally.
 *
 * ```
 * PrimaryButton(onClick = save) { Text("Save") }
 * ```
 *
 * @param loading shows a spinner before the content and takes no taps.
 * @param finish what it's made of; see [ButtonDefaults.primaryFinish].
 */
@Composable
public fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    size: ButtonSize = ButtonSize.Large,
    finish: Finish = ButtonDefaults.primaryFinish(),
    contentColor: Color = ButtonDefaults.contentColorFor(finish),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
): Unit = FinishedButton(onClick, modifier, enabled, loading, size, finish, contentColor, interactionSource, content)

/**
 * Any other action, on glass.
 *
 * @param destructive writes it in the danger colour, for what can't be undone.
 */
@Composable
public fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    destructive: Boolean = false,
    size: ButtonSize = ButtonSize.Large,
    finish: Finish = ButtonDefaults.secondaryFinish(),
    contentColor: Color = if (destructive) VitralTheme.colors.danger else ButtonDefaults.contentColorFor(finish),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
): Unit = FinishedButton(onClick, modifier, enabled, loading, size, finish, contentColor, interactionSource, content)

@Composable
private fun FinishedButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    loading: Boolean,
    size: ButtonSize,
    finish: Finish,
    contentColor: Color,
    interactionSource: MutableInteractionSource?,
    content: @Composable RowScope.() -> Unit,
) {
    val type = VitralTheme.typography
    val base = if (size == ButtonSize.Small) type.controlSmall else type.control
    // Light text sinks into a gloss; a soft shadow under it keeps it readable.
    val style = if (finish.sheen.gloss > 0 && contentColor == VitralTheme.colors.onAccent) {
        base.copy(shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 2f))
    } else {
        base
    }
    Row(
        modifier
            .touchTarget()
            .alpha(if (enabled) 1f else DISABLED)
            .finish(finish, CircleShape)
            .clip(CircleShape)
            .clickable(interactionSource, ripple(color = contentColor), enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .heightIn(min = size.height)
            .padding(horizontal = if (size == ButtonSize.Small) Spacing.Large else Spacing.ExtraLarge, vertical = Spacing.ExtraSmall),
        Arrangement.Center,
        Alignment.CenterVertically,
    ) {
        ProvideContent(contentColor, style) {
            if (loading) {
                Spinner(Modifier.size(18.dp), contentColor)
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            }
            content()
        }
    }
}

/**
 * A capsule of glass around any content: a toolbar's cluster of icons, a status, a small control.
 *
 * @param active marks it on, with a light wash of the accent.
 */
@Composable
public fun GlassPill(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    glass: Glass = if (active) GlassDefaults.active() else Glass.Regular,
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.Large, vertical = Spacing.Small),
    content: @Composable RowScope.() -> Unit,
): Unit = PillRow(modifier.glass(glass, CircleShape).clip(CircleShape), contentPadding, content)

/** A [GlassPill] to tap. */
@Composable
public fun GlassPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    glass: Glass = if (active) GlassDefaults.active() else Glass.Regular,
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.Large, vertical = Spacing.Small),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
): Unit = PillRow(
    modifier
        .touchTarget()
        .alpha(if (enabled) 1f else DISABLED)
        .glass(glass, CircleShape)
        .clip(CircleShape)
        .clickable(interactionSource, ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics { if (active) selected = true },
    contentPadding,
    content,
)

@Composable
private fun PillRow(modifier: Modifier, contentPadding: PaddingValues, content: @Composable RowScope.() -> Unit) {
    Row(modifier.heightIn(min = Sizes.ControlMedium).padding(contentPadding), Arrangement.spacedBy(Spacing.Small, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        ProvideContent(VitralTheme.colors.ink, VitralTheme.typography.controlSmall) { content() }
    }
}

/**
 * A round glass button holding one icon.
 *
 * @param active marks it on, with a light wash of the accent.
 */
@Composable
public fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    glass: Glass = if (active) GlassDefaults.active() else Glass.Regular,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .touchTarget()
            .alpha(if (enabled) 1f else DISABLED)
            .glass(glass, CircleShape)
            .clip(CircleShape)
            .clickable(interactionSource, ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (active) selected = true }
            .size(Sizes.ControlMedium),
        Alignment.Center,
    ) { ProvideContent(VitralTheme.colors.ink, content = content) }
}

/**
 * A button that stays down while it's on, as a desk's mute and solo do: a short label, lit in
 * [litColor] when on, glass when off.
 */
@Composable
public fun LatchButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    litColor: Color = VitralTheme.colors.danger,
    litContentColor: Color = VitralTheme.colors.fixedWhite,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val shape = VitralTheme.shapes.extraSmall
    Box(
        modifier
            .touchTarget()
            .alpha(if (enabled) 1f else DISABLED)
            .then(
                if (checked) {
                    Modifier
                        .drawBehind { drawCircle(Brush.radialGradient(listOf(litColor.copy(alpha = 0.45f), litColor.copy(alpha = 0f)), radius = size.maxDimension * 0.8f), size.maxDimension * 0.8f) }
                        .background(litColor, shape)
                } else {
                    Modifier.glass(Glass.Clear, shape)
                },
            )
            .clip(shape)
            .toggleable(checked, interactionSource, ripple(), enabled, Role.Switch, onCheckedChange)
            .sizeIn(minWidth = Sizes.ControlSmall, minHeight = Sizes.ControlSmall)
            .padding(horizontal = Spacing.Small),
        Alignment.Center,
    ) {
        ProvideContent(if (checked) litContentColor else VitralTheme.colors.ink, VitralTheme.typography.detail.copy(fontWeight = FontWeight.Bold), content)
    }
}

/**
 * Actions side by side along an edge (a card's foot), an upright hairline between each two. Those
 * with text share the width; icon-only ones keep to a tap target.
 *
 * ```
 * ActionBar {
 *     ActionBarButton(onClick = open, icon = { Icon(…, contentDescription = null) }) { Text("Open") }
 *     ActionBarButton(onClick = delete, icon = { Icon(…, "Delete") }, destructive = true)
 * }
 * ```
 */
@Composable
public fun ActionBar(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val color = VitralTheme.colors.hairline
    var edges by remember { mutableStateOf(emptyList<Int>()) }
    Layout(
        content,
        modifier.fillMaxWidth().drawBehind {
            val inset = (size.height - Spacing.ExtraLarge.toPx()) / 2
            edges.forEach { x -> drawLine(color, Offset(x.toFloat(), inset), Offset(x.toFloat(), size.height - inset), Sizes.Hairline.toPx()) }
        },
    ) { measurables, constraints ->
        val fixed = measurables.filter { it.parentData != Shares }.associateWith { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val sharing = measurables.size - fixed.size
        val share = if (sharing > 0) max(constraints.maxWidth - fixed.values.sumOf { it.width }, 0) / sharing else 0
        val placeables = measurables.map { fixed[it] ?: it.measure(constraints.copy(minWidth = share, maxWidth = share, minHeight = 0)) }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(constraints.maxWidth, height) {
            var x = 0
            val found = mutableListOf<Int>()
            placeables.forEach {
                if (x > 0) found += if (layoutDirection == LayoutDirection.Rtl) constraints.maxWidth - x else x
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width
            }
            if (edges != found) edges = found
        }
    }
}

/** Marks a part of an [ActionBar] that shares the width left over. */
private object Shares : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?) = this@Shares
}

/**
 * One action of an [ActionBar], in the accent, or in the danger colour when [destructive]. Without
 * [text], the icon must say what it does (its `contentDescription`).
 */
@Composable
public fun ActionBarButton(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    destructive: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val color = if (destructive) VitralTheme.colors.danger else VitralTheme.accent.base
    Row(
        (if (text == null) modifier else modifier.then(Shares))
            .alpha(if (enabled) 1f else DISABLED)
            .clickable(interactionSource, ripple(color = color), enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .sizeIn(minWidth = Sizes.HitTarget, minHeight = Sizes.HitTarget)
            .padding(horizontal = Spacing.Small),
        Arrangement.spacedBy(Spacing.Small, Alignment.CenterHorizontally),
        Alignment.CenterVertically,
    ) {
        ProvideContent(color, VitralTheme.typography.controlSmall) {
            Box(Modifier.size(20.dp), Alignment.Center) { if (loading) Spinner(Modifier.size(16.dp), color) else icon() }
            text?.invoke()
        }
    }
}
