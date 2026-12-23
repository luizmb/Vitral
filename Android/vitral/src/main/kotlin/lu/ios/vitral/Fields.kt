package lu.ios.vitral

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/**
 * What a field says about its input. Anything but [Normal] tints the glass, colours the border, shows
 * its icon at the end, and lists its messages under the field. Several messages fit a validation that
 * collects every failure; none, and the colour and icon alone still say it.
 */
@Immutable
public sealed interface FieldStatus {
    public val messages: List<String>

    public data object Normal : FieldStatus {
        override val messages: List<String> get() = emptyList()
    }

    public data class Success(override val messages: List<String> = emptyList()) : FieldStatus
    public data class Warning(override val messages: List<String> = emptyList()) : FieldStatus
    public data class Error(override val messages: List<String> = emptyList()) : FieldStatus

    /** The banner with the same colours and icon, so both say the same thing alike. */
    public val bannerStyle: BannerStyle?
        get() = when (this) {
            Normal -> null
            is Success -> BannerStyle.Success
            is Warning -> BannerStyle.Warning
            is Error -> BannerStyle.Error
        }
}

/**
 * What every field sits in: glass at a control's height, an optional icon before the input and suffix
 * after it, and its status. Use it round an input of your own.
 */
@Composable
public fun FieldContainer(
    modifier: Modifier = Modifier,
    status: FieldStatus = FieldStatus.Normal,
    leadingIcon: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    input: @Composable () -> Unit,
) {
    val colors = VitralTheme.colors
    val shape = VitralTheme.shapes.medium
    val style = status.bannerStyle
    Column(modifier, Arrangement.spacedBy(Spacing.ExtraSmall)) {
        Row(
            Modifier
                .fillMaxWidth()
                .glass(VitralTheme.surfaceGlass.let { if (style == null) it else it.tinted(style.background()) }, shape)
                .then(if (style == null) Modifier else Modifier.border(1.5.dp, style.foreground(), shape))
                .heightIn(min = Sizes.HitTarget)
                .padding(horizontal = Spacing.Large, vertical = Spacing.Small),
            Arrangement.spacedBy(Spacing.Small),
            Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) ProvideContent(colors.inkMuted) { Box(Modifier.size(20.dp)) { leadingIcon() } }
            Box(Modifier.weight(1f)) { ProvideContent(colors.ink, VitralTheme.typography.body, input) }
            if (suffix != null) ProvideContent(colors.inkFaint, VitralTheme.typography.detail, suffix)
            trailing?.invoke()
            style?.icon?.let { VitralIcon(it, null, tint = style.foreground()) }
        }
        if (style != null) FieldMessages(status.messages, style.foreground())
    }
}

/** A field's messages, one line each. TalkBack reads new ones out. */
@Composable
private fun FieldMessages(messages: List<String>, color: Color) {
    if (messages.isEmpty()) return
    Column(Modifier.padding(horizontal = Spacing.Medium).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(Spacing.Hairline)) {
        messages.forEach { Text(it, color = color, style = VitralTheme.typography.detail.copy(fontWeight = FontWeight.Medium)) }
    }
}

/**
 * Text to type, on glass.
 *
 * ```
 * GlassTextField(name, onValueChange = { name = it }, placeholder = "Name")
 * ```
 *
 * @param placeholder shown while it's empty, and what TalkBack calls the field.
 * @param onEditingEnd called when the field loses focus: the place to format and validate what was
 *   typed, so nothing is rewritten under the cursor.
 */
@Composable
public fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = VitralTheme.typography.body,
    status: FieldStatus = FieldStatus.Normal,
    leadingIcon: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource? = null,
    onEditingEnd: () -> Unit = {},
) {
    FieldContainer(modifier.alpha(if (enabled) 1f else DISABLED), status, leadingIcon, suffix, trailing) {
        PlainInput(
            value, onValueChange, placeholder, Modifier.fillMaxWidth(), enabled, readOnly, textStyle, singleLine, maxLines,
            keyboardOptions, keyboardActions, visualTransformation, interactionSource, onEditingEnd, (status as? FieldStatus.Error)?.messages,
        )
    }
}

/** A bare input with a placeholder, in Vitral's colours. */
@Composable
internal fun PlainInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = VitralTheme.typography.body,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource? = null,
    onEditingEnd: () -> Unit = {},
    errors: List<String>? = null,
) {
    val colors = VitralTheme.colors
    val accent = VitralTheme.accent.base
    var wasFocused by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(accent, accent.copy(alpha = 0.3f))) {
        BasicTextField(
            value,
            onValueChange,
            modifier
                .onFocusChanged {
                    if (wasFocused && !it.isFocused) onEditingEnd()
                    wasFocused = it.isFocused
                }
                .semantics {
                    contentDescription = placeholder
                    if (errors != null) error(errors.joinToString("\n"))
                },
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle.copy(color = colors.ink),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(accent),
            decorationBox = { field ->
                Box(contentAlignment = if (textStyle.textAlign == TextAlign.End) Alignment.CenterEnd else Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, Modifier.clearAndSetSemantics { }, color = colors.inkFaint, style = textStyle, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
                    field()
                }
            },
        )
    }
}

/** A secret to type: the characters are hidden, and a password manager may fill it. */
@Composable
public fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    status: FieldStatus = FieldStatus.Normal,
    leadingIcon: (@Composable () -> Unit)? = { VitralIcon(VitralIcons.Lock, null) },
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    GlassTextField(
        value,
        onValueChange,
        placeholder,
        modifier.semantics { contentType = ContentType.Password },
        enabled,
        status = status,
        leadingIcon = leadingIcon,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        keyboardActions = keyboardActions,
        visualTransformation = PasswordVisualTransformation(),
    )
}

/** A search query: a magnifying glass before it, and a button that clears it once there's something to clear. */
@Composable
public fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSearch: () -> Unit = {},
) {
    GlassTextField(
        value,
        onValueChange,
        placeholder,
        modifier,
        enabled,
        leadingIcon = { VitralIcon(VitralIcons.Search, null) },
        trailing = {
            if (value.isNotEmpty()) {
                Box(Modifier.size(32.dp).clip(CircleShape).clickable(role = Role.Button) { onValueChange("") }, Alignment.Center) {
                    VitralIcon(VitralIcons.Clear, clearDescription, tint = VitralTheme.colors.inkFaint)
                }
            }
        },
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
    )
}
