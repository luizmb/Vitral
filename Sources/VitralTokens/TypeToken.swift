/// A text style: one of the platform's Dynamic Type styles, so text grows and shrinks with the
/// reader's setting, plus a weight and a design.
public struct TypeToken: Hashable, Sendable {
    public enum Style: Hashable, Sendable {
        case largeTitle, title, title2, title3, headline, subheadline, body, callout, footnote, caption, caption2
    }

    public enum Weight: Hashable, Sendable {
        case regular, medium, semibold, bold
    }

    public enum Design: Hashable, Sendable {
        case `default`, rounded, monospaced
    }

    public var style: Style
    public var weight: Weight
    public var design: Design

    public init(_ style: Style, weight: Weight = .regular, design: Design = .default) {
        self.style = style
        self.weight = weight
        self.design = design
    }

    public func weight(_ weight: Weight) -> TypeToken {
        TypeToken(style, weight: weight, design: design)
    }
}
