// Generated from Tokens/*.json by Scripts/GenerateTokens.swift. Edit the JSON, not this file.
package lu.ios.vitral.tokens

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Gaps and padding. Each step roughly doubles, so a layout picks a step rather than a
 * number.
 */
public object Spacing {
    public val Hairline: Dp = 2.dp
    public val ExtraSmall: Dp = 4.dp
    public val Small: Dp = 8.dp
    public val Medium: Dp = 12.dp
    public val Large: Dp = 16.dp
    public val ExtraLarge: Dp = 24.dp
    public val Huge: Dp = 32.dp
}

/** Corner radii. Nested shapes take the next radius down, so their corners stay concentric. */
public object Radii {
    public val ExtraSmall: Dp = 6.dp
    public val Small: Dp = 8.dp
    public val Medium: Dp = 12.dp
    public val Large: Dp = 16.dp
    public val Card: Dp = 22.dp
    public val Sheet: Dp = 26.dp
}

/** Fixed sizes. */
public object Sizes {
    /** The smallest a tappable area should be (each platform's guideline). */
    public val HitTarget: Dp = 48.dp
    public val ControlSmall: Dp = 32.dp
    public val ControlMedium: Dp = 40.dp
    public val ControlLarge: Dp = 52.dp
    /** A checkbox's or radio button's mark. */
    public val SelectionMark: Dp = 21.dp
    /** One circle of a swatch stack. */
    public val Swatch: Dp = 22.dp
    /** An icon in an icon group, an app icon's size. */
    public val Icon: Dp = 62.dp
    /** A tile in an icon group: the icon, a title of up to two lines and a line under it. */
    public val IconTile: Dp = 116.dp
    /** A divider's thickness. */
    public val Hairline: Dp = 0.5.dp
    /**
     * The widest a small floating panel grows (progress, a short message): it reads as one
     * thought, not a page.
     */
    public val FloatingPanel: Dp = 320.dp
    /** The least a workspace leaves its content when panels dock beside it. */
    public val WorkspaceContent: Dp = 400.dp
    /** Below this width a workspace shows its panels as sheets. */
    public val WorkspaceSheets: Dp = 600.dp
}

/** The sizes workspace panels open at, and how far a drag may take them. */
public object PanelSizes {
    /** A list to pick from, leading. */
    public val Sidebar: PanelSize = PanelSize(min = 220.dp, ideal = 264.dp, max = 380.dp)
    /** Properties of what's picked, trailing. */
    public val Inspector: PanelSize = PanelSize(min = 280.dp, ideal = 326.dp, max = 520.dp)
    /** Output, logs, a console, at the bottom (its height). */
    public val Console: PanelSize = PanelSize(min = 120.dp, ideal = 220.dp, max = 520.dp)
}
