// Generated from Tokens/*.json by Scripts/GenerateTokens.swift. Edit the JSON, not this file.

/// Gaps and padding, in points. Each step roughly doubles, so a layout picks a step rather than
/// a number.
public enum Space {
    public static let hairline = 2.0
    public static let extraSmall = 4.0
    public static let small = 8.0
    public static let medium = 12.0
    public static let large = 16.0
    public static let extraLarge = 24.0
    public static let huge = 32.0
}

/// Corner radii, in points. Nested shapes take the next radius down, so their corners stay
/// concentric.
public enum Radius {
    public static let extraSmall = 6.0
    public static let small = 8.0
    public static let medium = 12.0
    public static let large = 16.0
    public static let card = 22.0
    public static let sheet = 26.0
}

/// Fixed sizes, in points.
public enum Size {
    /// The smallest a tappable area should be (each platform's guideline).
    public static let hitTarget = 44.0
    public static let controlSmall = 32.0
    public static let controlMedium = 40.0
    public static let controlLarge = 52.0
    /// A checkbox's or radio button's mark.
    public static let selectionMark = 21.0
    /// One circle of a swatch stack.
    public static let swatch = 22.0
    /// An icon in an icon group, an app icon's size.
    public static let icon = 62.0
    /// A tile in an icon group: the icon, a title of up to two lines and a line under it.
    public static let iconTile = 116.0
    /// A divider's thickness.
    public static let hairline = 0.5
    /// The widest a small floating panel grows (progress, a short message): it reads as one
    /// thought, not a page.
    public static let floatingPanel = 320.0
    /// The least a workspace leaves its content when panels dock beside it.
    public static let workspaceContent = 400.0
    /// Below this width a workspace shows its panels as sheets.
    public static let workspaceSheets = 600.0
}

public extension PanelSize {
    /// A list to pick from, leading.
    static let sidebar = PanelSize(min: 220.0, ideal: 264.0, max: 380.0)
    /// Properties of what's picked, trailing.
    static let inspector = PanelSize(min: 280.0, ideal: 326.0, max: 520.0)
    /// Output, logs, a console, at the bottom (its height).
    static let console = PanelSize(min: 120.0, ideal: 220.0, max: 520.0)
}
