package lu.ios.vitral

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/** Whose message a bubble holds. */
public enum class MessageSide {
    /** The person using the app: at the end, tinted with the accent. */
    Mine,

    /** Anyone else: at the start, on plain glass. */
    Theirs,
}

/** One message of a conversation on glass, its [author] over it, on its side of the column. */
@Composable
public fun MessageBubble(side: MessageSide, modifier: Modifier = Modifier, author: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    val glass = if (side == MessageSide.Mine) Glass.Clear.tinted(VitralTheme.accent.base.copy(alpha = 0.22f)) else VitralTheme.surfaceGlass
    Column(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        Arrangement.spacedBy(Spacing.ExtraSmall),
        if (side == MessageSide.Mine) Alignment.End else Alignment.Start,
    ) {
        if (author != null) ProvideContent(VitralTheme.colors.inkMuted, VitralTheme.typography.detail, author)
        Box(Modifier.widthIn(max = 520.dp).glass(glass, VitralTheme.shapes.large).padding(horizontal = Spacing.Medium, vertical = Spacing.Small)) {
            ProvideContent(VitralTheme.colors.ink, VitralTheme.typography.body) { SelectionContainer { content() } }
        }
    }
}

/**
 * Where a message is written: a field that grows to a few lines, an optional [accessory] before the
 * send button (a microphone, an attachment), and the send button, a spinner while [busy].
 *
 * @param editable whether the field takes typing (not while dictating, say).
 */
@Composable
public fun MessageComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    placeholder: String,
    sendDescription: String,
    modifier: Modifier = Modifier,
    editable: Boolean = true,
    busy: Boolean = false,
    accessory: (@Composable () -> Unit)? = null,
) {
    val canSend = editable && !busy && value.isNotBlank()
    Row(
        modifier.fillMaxWidth().glass(VitralTheme.surfaceGlass, VitralTheme.shapes.sheet).padding(start = Spacing.Large, end = Spacing.Hairline),
        Arrangement.spacedBy(Spacing.ExtraSmall),
        Alignment.Bottom,
    ) {
        PlainInput(
            value,
            onValueChange,
            placeholder,
            Modifier.weight(1f).align(Alignment.CenterVertically).padding(vertical = Spacing.Medium),
            enabled = editable,
            singleLine = false,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
        )
        if (accessory != null) ProvideContent(VitralTheme.colors.inkMuted) { Box(Modifier.size(Sizes.HitTarget), Alignment.Center) { accessory() } }
        Box(Modifier.size(Sizes.HitTarget).clip(CircleShape).clickable(enabled = canSend, role = Role.Button, onClick = onSend), Alignment.Center) {
            Box(Modifier.size(Sizes.ControlSmall).background(if (canSend) VitralTheme.accent.base else VitralTheme.colors.inkFaint, CircleShape), Alignment.Center) {
                if (busy) Spinner(Modifier.size(18.dp), VitralTheme.colors.onAccent) else VitralIcon(R.drawable.vitral_ic_arrow_upward, sendDescription, tint = VitralTheme.colors.onAccent)
            }
        }
    }
}
