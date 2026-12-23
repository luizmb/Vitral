package lu.ios.vitral

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import lu.ios.vitral.tokens.CodeRole
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.SyntaxTheme
import lu.ios.vitral.tokens.SyntaxThemes

/** A run of code with what it is: the piece a highlighter hands over. */
@Immutable
public data class CodeSpan(val text: String, val role: CodeRole = CodeRole.Plain)

/**
 * Code, already split into spans, in a theme's colours: monospaced, never wrapped (it scrolls sideways),
 * and selectable. Vitral doesn't highlight; the app splits the code.
 */
@Composable
public fun CodeBlock(
    spans: List<CodeSpan>,
    modifier: Modifier = Modifier,
    theme: SyntaxTheme = SyntaxThemes.Neon,
    textStyle: TextStyle = VitralTheme.typography.codeSmall,
    contentPadding: PaddingValues = PaddingValues(Spacing.Large),
) {
    val text = remember(spans, theme) { buildAnnotatedString { spans.forEach { span -> withStyle(SpanStyle(theme[span.role])) { append(span.text) } } } }
    Box(modifier.fillMaxWidth().clip(VitralTheme.shapes.medium).background(theme.background).horizontalScroll(rememberScrollState())) {
        SelectionContainer(Modifier.padding(contentPadding)) { Text(text, style = textStyle, softWrap = false) }
    }
}
