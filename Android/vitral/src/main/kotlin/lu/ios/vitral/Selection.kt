package lu.ios.vitral

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/**
 * The mark of a choice: filled with the accent and ticked when [selected], an outline otherwise.
 * Round for one of many, a rounded square for each on its own. Draws only; the row it's in says
 * whether it's chosen.
 */
@Composable
public fun SelectionMark(selected: Boolean, modifier: Modifier = Modifier, shape: Shape = CircleShape) {
    val accent = VitralTheme.accent
    val colors = VitralTheme.colors
    Box(
        modifier
            .size(Sizes.SelectionMark)
            .then(
                if (selected) {
                    Modifier
                        .drawBehind { drawCircle(Brush.radialGradient(listOf(accent.glow, accent.glow.copy(alpha = 0f)), radius = size.width * 0.8f), size.width * 0.8f) }
                        .background(Brush.verticalGradient(listOf(accent.top, accent.bottom)), shape)
                } else {
                    Modifier.border(1.5.dp, colors.outline, shape)
                },
            ),
        Alignment.Center,
    ) { if (selected) VitralIcon(VitralIcons.Checkmark, null, size = 15.dp, tint = colors.onAccent) }
}

/** An option that's on or off by itself: a square mark and its label. The whole row toggles it. */
@Composable
public fun CheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    label: @Composable () -> Unit,
) {
    Row(
        modifier
            .toggleable(checked, interactionSource, ripple(), enabled, Role.Checkbox, onCheckedChange)
            .alpha(if (enabled) 1f else DISABLED)
            .heightIn(min = Sizes.HitTarget)
            .padding(vertical = Spacing.Small),
        Arrangement.spacedBy(Spacing.Medium),
        Alignment.CenterVertically,
    ) {
        SelectionMark(checked, shape = VitralTheme.shapes.extraSmall)
        ProvideContent(VitralTheme.colors.ink, VitralTheme.typography.body, label)
    }
}

/**
 * A setting that takes effect at once: the system's switch in the accent, with an optional line under
 * the label saying what it does. The whole row toggles it.
 */
@Composable
public fun SwitchRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    supporting: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    label: @Composable () -> Unit,
) {
    FormRow(
        modifier.toggleable(checked, interactionSource, ripple(), enabled, Role.Switch, onCheckedChange).alpha(if (enabled) 1f else DISABLED),
        label = {
            Column {
                label()
                if (supporting != null) ProvideContent(VitralTheme.colors.inkMuted, VitralTheme.typography.detail, supporting)
            }
        },
    ) { MaterialParts { Switch(checked, onCheckedChange = null, enabled = enabled) } }
}

/**
 * One of a few options, side by side on a glass capsule; the chosen one lifted on a lighter pill that
 * slides to it.
 *
 * @param label what an option shows: text, an icon, or both. An icon alone needs its
 *   `contentDescription`.
 */
@Composable
public fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (T) -> Unit,
) {
    val colors = VitralTheme.colors
    val index = options.indexOf(selected)
    val place by animateFloatAsState(max(index, 0).toFloat(), spring(stiffness = Spring.StiffnessMediumLow), label = "segment")
    Layout(
        content = {
            options.forEach { option ->
                val isSelected = option == selected
                Row(
                    Modifier
                        .clip(CircleShape)
                        .selectable(isSelected, enabled = enabled, role = Role.RadioButton) { onSelect(option) }
                        .heightIn(min = Sizes.ControlMedium)
                        .padding(horizontal = Spacing.Medium),
                    Arrangement.spacedBy(Spacing.ExtraSmall, Alignment.CenterHorizontally),
                    Alignment.CenterVertically,
                ) {
                    val style = VitralTheme.typography.controlSmall
                    ProvideContent(if (isSelected) colors.ink else colors.inkMuted, if (isSelected) style else style.copy(fontWeight = FontWeight.Medium)) { label(option) }
                }
            }
        },
        modifier = modifier
            .touchTarget()
            .alpha(if (enabled) 1f else DISABLED)
            .glass(Glass.Regular, CircleShape)
            .clip(CircleShape)
            .selectableGroup()
            .padding(3.dp)
            .drawBehind {
                if (index < 0) return@drawBehind
                val width = size.width / options.size
                val x = width * (if (layoutDirection == LayoutDirection.Rtl) options.size - 1 - place else place)
                val round = CornerRadius(size.height / 2)
                drawRoundRect(colors.hairline, Offset(x, 1.dp.toPx()), Size(width, size.height), round)
                drawRoundRect(colors.selectedSurface, Offset(x, 0f), Size(width, size.height), round)
            },
    ) { measurables, constraints ->
        // Every segment as wide as the widest, or an equal share of a width that's been set.
        val count = max(measurables.size, 1)
        val most = if (constraints.hasBoundedWidth) constraints.maxWidth / count else Constraints.Infinity
        val width = max(constraints.minWidth / count, min(measurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0, most))
        val placeables = measurables.map { it.measure(Constraints(minWidth = width, maxWidth = width, maxHeight = constraints.maxHeight)) }
        layout(width * measurables.size, placeables.maxOfOrNull { it.height } ?: 0) { placeables.forEachIndexed { at, it -> it.placeRelative(at * width, 0) } }
    }
}

/**
 * One of several options, each on its own row with a round mark: for choices that need a line, or a
 * [detail], each.
 */
@Composable
public fun <T> RadioGroup(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    detail: (@Composable (T) -> Unit)? = null,
    label: @Composable (T) -> Unit,
) {
    PanelList(modifier.selectableGroup()) {
        options.forEach { option ->
            val isSelected = option == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) VitralTheme.colors.selectedSurface.copy(alpha = 0.3f) else Color.Transparent)
                    .selectable(isSelected, enabled = enabled, role = Role.RadioButton) { onSelect(option) }
                    .alpha(if (enabled) 1f else DISABLED)
                    .heightIn(min = 56.dp)
                    .padding(horizontal = Spacing.Large, vertical = Spacing.Small),
                Arrangement.spacedBy(Spacing.Medium),
                Alignment.CenterVertically,
            ) {
                SelectionMark(isSelected)
                Box(Modifier.weight(1f)) {
                    ProvideContent(VitralTheme.colors.ink, if (isSelected) VitralTheme.typography.bodyStrong else VitralTheme.typography.body) { label(option) }
                }
                if (detail != null) {
                    ProvideContent(VitralTheme.colors.inkFaint, VitralTheme.typography.detail.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)) { detail(option) }
                }
            }
        }
    }
}

/** The appearance an app draws in: the system's, or one it has chosen. */
public enum class Appearance {
    System,
    Light,
    Dark,
    ;

    /** Whether that is dark, given whether the system is. */
    public fun isDark(systemIsDark: Boolean): Boolean = if (this == System) systemIsDark else this == Dark
}

/** The appearance to draw in, as three icons on a glass capsule. The descriptions are what TalkBack says. */
@Composable
public fun AppearancePicker(
    selected: Appearance,
    onSelect: (Appearance) -> Unit,
    systemDescription: String,
    lightDescription: String,
    darkDescription: String,
    modifier: Modifier = Modifier,
) {
    SegmentedControl(Appearance.entries, selected, onSelect, modifier) {
        when (it) {
            Appearance.System -> VitralIcon(VitralIcons.AppearanceSystem, systemDescription)
            Appearance.Light -> VitralIcon(VitralIcons.AppearanceLight, lightDescription)
            Appearance.Dark -> VitralIcon(VitralIcons.AppearanceDark, darkDescription)
        }
    }
}

/**
 * `« ‹ 5,000 › »`: a whole number on one capsule, with a [fine] step and a [coarse] one either side,
 * kept within [range]. A step that would leave the range is disabled.
 *
 * @param stepDescription what TalkBack says for a step of the given amount: negative for one down.
 * @param text how the number reads: the app's, in its locale.
 */
@Composable
public fun JumpStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    stepDescription: (Int) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fine: Int = 1,
    coarse: Int = 10,
    range: IntRange = 1..Int.MAX_VALUE,
    text: (Int) -> String = Int::toString,
) {
    val colors = VitralTheme.colors
    Row(modifier.fillMaxWidth().glass(Glass.Regular, CircleShape).clip(CircleShape).height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        @Composable
        fun Step(by: Int, @DrawableRes icon: Int) {
            val canStep = enabled && if (by < 0) value > range.first else value < range.last
            Box(
                Modifier
                    .size(Sizes.HitTarget)
                    .clickable(enabled = canStep, role = Role.Button) { onValueChange((value.toLong() + by).coerceIn(range.first.toLong(), range.last.toLong()).toInt()) },
                Alignment.Center,
            ) { VitralIcon(icon, stepDescription(by), tint = if (canStep) colors.ink else colors.inkFaint.copy(alpha = 0.5f)) }
        }

        @Composable
        fun Line() = Hairline(Modifier.height(18.dp), Orientation.Vertical)
        Step(-coarse, VitralIcons.ChevronBackDouble)
        Line()
        Step(-fine, VitralIcons.ChevronBack)
        Line()
        Text(
            text(value),
            Modifier.weight(1f).padding(horizontal = Spacing.ExtraSmall).semantics { liveRegion = LiveRegionMode.Polite },
            color = colors.ink,
            style = VitralTheme.typography.value,
            textAlign = TextAlign.Center,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp),
        )
        Line()
        Step(fine, VitralIcons.ChevronForward)
        Line()
        Step(coarse, VitralIcons.ChevronForwardDouble)
    }
}
