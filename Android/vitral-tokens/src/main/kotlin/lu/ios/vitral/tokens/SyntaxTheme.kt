package lu.ios.vitral.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** What a piece of code is. */
public enum class CodeRole {
    Plain, Keyword, String, Regex, Number, Comment, DocComment, Mark, Attribute, TypeDeclaration,
    OtherDeclaration, Type, Variable, FunctionCall, Constant, Macro, Preprocessor,
}

/**
 * The colours code is drawn in, by what each piece of it is. Colours only: splitting code into
 * pieces is the app's job.
 *
 * A theme is one appearance on purpose: code reads as an editor's dark island on light pages too.
 */
@Immutable
public class SyntaxTheme(public val background: Color, private val colors: Map<CodeRole, Color>) {
    /** The colour for [role], or the plain one when the theme doesn't set it. */
    public operator fun get(role: CodeRole): Color = colors[role] ?: colors[CodeRole.Plain] ?: Color.White
}
