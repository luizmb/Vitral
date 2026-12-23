// Generated from Tokens/*.json by Scripts/GenerateTokens.swift. Edit the JSON, not this file.
package lu.ios.vitral.tokens

import androidx.compose.ui.graphics.Color

/** The themes Vitral ships for code. */
public object SyntaxThemes {
    /** Bright colours on a dark slate: the theme used across the editors and the blog. */
    public val Neon: SyntaxTheme = SyntaxTheme(
        background = Color(0xFF1E2028),
        colors = mapOf(
            CodeRole.Attribute to Color(0xFF22FEF0),
            CodeRole.Comment to Color(0xFF16FF00),
            CodeRole.Constant to Color(0xFF00FFC1),
            CodeRole.DocComment to Color(0xFF17BF06),
            CodeRole.FunctionCall to Color(0xFF3F90CF),
            CodeRole.Keyword to Color(0xFFFFE400),
            CodeRole.Macro to Color(0xFFE58800),
            CodeRole.Mark to Color(0xFF92A1B1),
            CodeRole.Number to Color(0xFFFF00E3),
            CodeRole.OtherDeclaration to Color(0xFF41A1C0),
            CodeRole.Plain to Color(0xFFFFFFFF),
            CodeRole.Preprocessor to Color(0xFFFF8F04),
            CodeRole.Regex to Color(0xFFFF2700),
            CodeRole.String to Color(0xFFFF2700),
            CodeRole.Type to Color(0xFF3EA58F),
            CodeRole.TypeDeclaration to Color(0xFF5DD8FF),
            CodeRole.Variable to Color(0xFF65DCF3),
        ),
    )
}
