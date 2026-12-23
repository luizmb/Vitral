package lu.ios.vitral

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.TintColors

/**
 * A summary on glass: a title, and whichever parts it needs.
 *
 * @param header above the title: a swatch stack, a tag.
 * @param footer along the bottom edge under a hairline: an [ActionBar].
 */
@Composable
public fun GlassCard(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    glass: Glass = VitralTheme.surfaceGlass,
    shape: Shape = VitralTheme.shapes.card,
    header: (@Composable () -> Unit)? = null,
    subtitle: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = VitralTheme.colors
    val type = VitralTheme.typography
    Column(
        modifier.glass(glass, shape).clip(shape).then(
            if (onClick == null) Modifier else Modifier.clickable(interactionSource, ripple(), role = Role.Button, onClick = onClick),
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(Spacing.Large), Arrangement.spacedBy(Spacing.Medium)) {
            header?.invoke()
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
                ProvideContent(colors.ink, type.title, title)
                if (subtitle != null) ProvideContent(colors.inkMuted, type.subtitle, subtitle)
            }
            if (content != null) ProvideContent(colors.ink, type.body) { content() }
        }
        if (footer != null) {
            Hairline()
            footer()
        }
    }
}

/** The card that makes a new one: a dashed outline on clear glass, in the grid among the cards it adds to. */
@Composable
public fun AddCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable () -> Unit = { VitralIcon(VitralIcons.Add, null, size = 26.dp) },
    title: @Composable () -> Unit,
) {
    val outline = VitralTheme.colors.outline
    val shape = VitralTheme.shapes.card
    Column(
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else DISABLED)
            .glass(Glass.Clear, shape)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .dashedBorder(outline, shape)
            .heightIn(min = 132.dp)
            .padding(Spacing.Large),
        Arrangement.spacedBy(Spacing.Medium, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        ProvideContent(VitralTheme.colors.inkMuted, VitralTheme.typography.bodyStrong) {
            Box(Modifier.size(64.dp).dashedBorder(outline, CircleShape, 4.dp, 3.dp), Alignment.Center) { icon() }
            title()
        }
    }
}

/** How a tag is coloured. */
@Immutable
public class TagColors(public val container: Color, public val content: Color)

/** The colours tags come in. */
public object TagDefaults {
    /** Quiet ink on a neutral capsule. */
    @Composable
    @ReadOnlyComposable
    public fun plain(): TagColors = TagColors(VitralTheme.colors.neutralSurface, VitralTheme.colors.inkMuted)

    /** [color] on a faint wash of itself: a category with an identity. */
    public fun tinted(color: Color): TagColors = TagColors(color.copy(alpha = 0.18f), color)

    /** Filled with [color]: something chosen. */
    @Composable
    @ReadOnlyComposable
    public fun filled(color: Color = VitralTheme.accent.base): TagColors = TagColors(color, VitralTheme.colors.onAccent)

    /** One of the theme's tints. */
    public fun tint(tint: TintColors): TagColors = TagColors(tint.surface, tint.ink)
}

/** A short label on a capsule, with an optional icon: a category, a property, a count. */
@Composable
public fun Tag(modifier: Modifier = Modifier, colors: TagColors = TagDefaults.plain(), icon: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Row(
        modifier.background(colors.container, CircleShape).padding(horizontal = Spacing.Medium, vertical = Spacing.ExtraSmall),
        Arrangement.spacedBy(Spacing.ExtraSmall),
        Alignment.CenterVertically,
    ) {
        ProvideContent(colors.content, VitralTheme.typography.detail.copy(fontWeight = FontWeight.SemiBold)) {
            if (icon != null) Box(Modifier.size(16.dp)) { icon() }
            content()
        }
    }
}

/** A tag that turns on and off: filled with the accent when on. */
@Composable
public fun ToggleTag(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Tag(
        modifier.touchTarget().alpha(if (enabled) 1f else DISABLED).clip(CircleShape).toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange).heightIn(min = Sizes.ControlSmall),
        if (checked) TagDefaults.filled() else TagDefaults.plain(),
        icon,
        content,
    )
}

/** Tags on as many lines as they need. */
@Composable
public fun TagCloud(modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(modifier, Arrangement.spacedBy(Spacing.Small), Arrangement.spacedBy(Spacing.Small), content = content)
}

/** A figure with its icon: how many of something. [description] is what TalkBack says ("12 compartments"). */
@Composable
public fun Stat(description: String, modifier: Modifier = Modifier, icon: @Composable () -> Unit, value: @Composable () -> Unit) {
    Row(modifier.clearAndSetSemantics { contentDescription = description }, Arrangement.spacedBy(Spacing.ExtraSmall), Alignment.CenterVertically) {
        ProvideContent(VitralTheme.colors.inkFaint, VitralTheme.typography.detail) {
            Box(Modifier.size(16.dp)) { icon() }
            value()
        }
    }
}
