// Generated from Tokens/*.json by Scripts/GenerateTokens.swift. Edit the JSON, not this file.
package lu.ios.vitral.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Vitral's text styles, in sp and the system's font. Read them from
 * `VitralTheme.typography`; pass your own to the theme to change them.
 */
@Immutable
public class VitralTypography(
    public val title: TextStyle = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default),
    public val body: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Default),
    public val bodyStrong: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Default),
    public val control: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Default),
    public val controlSmall: TextStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Default),
    public val detail: TextStyle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Default),
    public val value: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
    /**
     * Code, in the system's monospaced face (SF Mono): a block of it, and a smaller size for
     * long listings.
     */
    public val code: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Monospace),
    public val codeSmall: TextStyle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Monospace),
    /** Uppercase section headers. */
    public val sectionLabel: TextStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Default),
    /** A line or two under a title. */
    public val subtitle: TextStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Default),
    /** The smallest text under a picture. */
    public val caption: TextStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Default),
    /** Marks beside a control. */
    public val captionSmall: TextStyle = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Default),
)
