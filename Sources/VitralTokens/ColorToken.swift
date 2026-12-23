/// A colour as sRGB components, each 0 ... 1.
public struct RGBA: Hashable, Sendable {
    public var red: Double
    public var green: Double
    public var blue: Double
    public var alpha: Double

    public init(red: Double, green: Double, blue: Double, alpha: Double = 1) {
        self.red = red
        self.green = green
        self.blue = blue
        self.alpha = alpha
    }

    /// `0xRRGGBB`, as design tools write it.
    public init(hex: UInt32, alpha: Double = 1) {
        self.init(
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            alpha: alpha
        )
    }

    public func opacity(_ alpha: Double) -> RGBA {
        RGBA(red: red, green: green, blue: blue, alpha: alpha)
    }

    public static let white = RGBA(hex: 0xFFFFFF)
    public static let black = RGBA(hex: 0x000000)
}

/// A colour for each appearance. The UI layer picks one from the current colour scheme, so a view
/// written once with a token follows light and dark mode by itself.
public struct ColorToken: Hashable, Sendable {
    public var light: RGBA
    public var dark: RGBA

    public init(light: RGBA, dark: RGBA) {
        self.light = light
        self.dark = dark
    }

    /// The same colour in both appearances.
    public init(_ both: RGBA) {
        self.init(light: both, dark: both)
    }

    public func resolved(isDark: Bool) -> RGBA {
        isDark ? dark : light
    }

    public func opacity(_ alpha: Double) -> ColorToken {
        ColorToken(light: light.opacity(alpha), dark: dark.opacity(alpha))
    }
}

public extension RGBA {
    /// A grey: `white` 0 is black, 1 is white.
    init(white: Double, alpha: Double = 1) {
        self.init(red: white, green: white, blue: white, alpha: alpha)
    }
}
