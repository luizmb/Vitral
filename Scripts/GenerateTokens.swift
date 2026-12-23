// Writes the Swift and Kotlin sources that hold Vitral's values, from `Tokens/*.json`.
//
//     swift Scripts/GenerateTokens.swift           # write them
//     swift Scripts/GenerateTokens.swift --check   # fail if the committed ones don't match (CI)
//
// Edit the JSON, never the generated files.
import Foundation

// MARK: - What the JSON holds

struct Colours: Decodable { let groups: [Group]; struct Group: Decodable { let about: String; let colours: [Colour] } }
struct Colour: Decodable { let name: String; let about: String?; let light: String?; let dark: String?; let both: String? }
struct Tints: Decodable {
    let surface: Strength; let tints: [Tint]
    struct Strength: Decodable { let light: Double; let dark: Double }
    struct Tint: Decodable { let name: String; let hue: String; let ink: Pair }
    struct Pair: Decodable { let light: String; let dark: String }
}
struct Measures: Decodable {
    let space: [Measure]; let radius: [Measure]; let size: [Measure]; let panels: [Panel]
    struct Measure: Decodable { let name: String; let about: String?; let value: Double; let android: Double? }
    struct Panel: Decodable { let name: String; let about: String; let min: Double; let ideal: Double; let max: Double }
}
struct TypeScale: Decodable {
    let styles: [Style]; let tokens: [Token]
    struct Style: Decodable { let name: String; let androidSize: Int; let androidLine: Int }
    struct Token: Decodable { let name: String; let about: String?; let style: String; let weight: String; let design: String }
}
struct Syntax: Decodable { let themes: [Theme]; struct Theme: Decodable { let name: String; let about: String; let background: String; let colours: [String: String] } }
struct Icons: Decodable { let glyphs: [Glyph]; struct Glyph: Decodable { let name: String; let about: String?; let sfSymbol: String; let materialSymbol: String } }
struct Textures: Decodable { let textures: [Texture]; struct Texture: Decodable { let name: String; let about: String?; let family: String; let followsAppearance: Bool? } }

/// A colour as the JSON writes it: `#RRGGBB` or `grey 0.97`, then ` @ alpha` when not opaque.
struct Paint {
    let hex: String?
    let grey: Double?
    let alpha: Double?

    init(_ text: String) {
        let parts = text.components(separatedBy: " @ ")
        alpha = parts.count > 1 ? Double(parts[1]) : nil
        hex = parts[0].hasPrefix("#") ? String(parts[0].dropFirst()) : nil
        grey = parts[0].hasPrefix("grey ") ? Double(parts[0].dropFirst(5)) : nil
        guard hex?.count == 6 || grey != nil, parts.count == 1 || alpha != nil else { fail("not a colour: \(text)") }
    }

    var swift: String {
        let alpha = alpha.map { ", alpha: \(number($0))" } ?? ""
        return hex.map { "RGBA(hex: 0x\($0)\(alpha))" } ?? "RGBA(white: \(number(grey ?? 0))\(alpha))"
    }

    var kotlin: String {
        let byte = { (value: Double) in String(format: "%02X", Int((value * 255).rounded())) }
        return "Color(0x\(byte(alpha ?? 1))\(hex ?? String(repeating: byte(grey ?? 0), count: 3)))"
    }
}

// MARK: - Helpers

func fail(_ message: String) -> Never {
    FileHandle.standardError.write(Data("error: \(message)\n".utf8))
    exit(1)
}

let root = URL(fileURLWithPath: #filePath).deletingLastPathComponent().deletingLastPathComponent()

func read<T: Decodable>(_ file: String, as _: T.Type = T.self) -> T {
    do { return try JSONDecoder().decode(T.self, from: Data(contentsOf: root.appendingPathComponent("Tokens/\(file)"))) } catch { fail("Tokens/\(file): \(error)") }
}

func number(_ value: Double) -> String { value == value.rounded() ? String(format: "%.1f", value) : "\(value)" }
func capitalised(_ name: String) -> String { name.prefix(1).uppercased() + name.dropFirst() }
func snake(_ name: String) -> String { name.reduce(into: "") { text, c in text += c.isUppercase ? "_" + c.lowercased() : String(c) } }

/// Lines of source, written one after another.
@resultBuilder
enum Lines {
    static func buildExpression(_ line: String) -> [String] { [line] }
    static func buildExpression(_ lines: [String]) -> [String] { lines }
    static func buildBlock(_ parts: [String]...) -> [String] { parts.flatMap { $0 } }
    static func buildArray(_ parts: [[String]]) -> [String] { parts.flatMap { $0 } }
    static func buildOptional(_ part: [String]?) -> [String] { part ?? [] }
}

func lines(@Lines _ make: () -> [String]) -> [String] { make() }

func wrapped(_ text: String, width: Int) -> [String] {
    var result: [String] = []
    for word in text.components(separatedBy: " ") where !word.isEmpty {
        if let last = result.last, last.count + word.count < width {
            result[result.count - 1] = "\(last) \(word)"
        } else {
            result.append(word)
        }
    }
    return result
}

func swiftDoc(_ about: String?, indent: String = "    ") -> [String] {
    wrapped(about ?? "", width: 92).map { "\(indent)/// \($0)" }
}

func kotlinDoc(_ about: String?, indent: String = "    ") -> [String] {
    let text = wrapped(about ?? "", width: 90)
    if text.count < 2 { return text.map { "\(indent)/** \($0) */" } }
    return lines {
        "\(indent)/**"
        text.map { "\(indent) * \($0)" }
        "\(indent) */"
    }
}

let banner = "// Generated from Tokens/*.json by Scripts/GenerateTokens.swift. Edit the JSON, not this file."

func swiftFile(@Lines _ make: () -> [String]) -> String {
    let body = make().joined(separator: "\n")
    return "\(banner)\n\n\(body)\n"
}

func kotlinFile(_ package: String, imports: [String], @Lines _ make: () -> [String]) -> String {
    let body = make().joined(separator: "\n")
    let imported = imports.sorted().map { "import \($0)" }.joined(separator: "\n")
    return "\(banner)\npackage \(package)\n\n\(imported)\n\n\(body)\n"
}

let colours: Colours = read("colours.json")
let tints: Tints = read("tints.json")
let measures: Measures = read("measures.json")
let type: TypeScale = read("type.json")
let syntax: Syntax = read("syntax.json")
let icons: Icons = read("icons.json")
let textures: Textures = read("textures.json")
let palette = colours.groups.flatMap(\.colours)
let families: [String] = textures.textures.map(\.family).reduce(into: []) { found, family in
    if !found.contains(family) { found.append(family) }
}

// MARK: - Swift

func swiftColour(_ colour: Colour) -> String {
    if let both = colour.both { return "ColorToken(\(Paint(both).swift))" }
    return "ColorToken(light: \(Paint(colour.light ?? "").swift), dark: \(Paint(colour.dark ?? "").swift))"
}

func swiftMeasures(_ name: String, _ about: String, _ values: [Measures.Measure]) -> [String] {
    lines {
        swiftDoc(about, indent: "")
        "public enum \(name) {"
        for value in values {
            swiftDoc(value.about)
            "    public static let \(value.name) = \(number(value.value))"
        }
        "}"
    }
}

let swiftPalette = swiftFile {
    "public extension ColorToken {"
    for (index, group) in colours.groups.enumerated() {
        if index > 0 { "" }
        wrapped(group.about, width: 92).map { "    // \($0)" }
        for colour in group.colours {
            swiftDoc(colour.about)
            "    static let \(colour.name) = \(swiftColour(colour))"
        }
    }
    "}"
}

let swiftMeasureFile = swiftFile {
    swiftMeasures("Space", "Gaps and padding, in points. Each step roughly doubles, so a layout picks a step rather than a number.", measures.space)
    ""
    swiftMeasures("Radius", "Corner radii, in points. Nested shapes take the next radius down, so their corners stay concentric.", measures.radius)
    ""
    swiftMeasures("Size", "Fixed sizes, in points.", measures.size)
    ""
    "public extension PanelSize {"
    for panel in measures.panels {
        swiftDoc(panel.about)
        "    static let \(panel.name) = PanelSize(min: \(number(panel.min)), ideal: \(number(panel.ideal)), max: \(number(panel.max)))"
    }
    "}"
}

let swiftType = swiftFile {
    "public extension TypeToken {"
    for token in type.tokens {
        swiftDoc(token.about)
        "    static let \(token.name) = TypeToken(.\(token.style), weight: .\(token.weight), design: .\(token.design))"
    }
    "}"
}

let swiftTint = swiftFile {
    swiftDoc("A soft hue for telling things apart: compartments, lanes, tags, card headers. Each comes as a pastel `surface` and an `ink` strong enough to read on it, in light and dark. Tints carry no meaning of their own: amber is not a warning (feedback colours are for that).", indent: "")
    "public enum Tint: String, CaseIterable, Hashable, Sendable {"
    "    case \(tints.tints.map(\.name).joined(separator: ", "))"
    ""
    swiftDoc("A pastel fill: the hue over whatever is behind it.")
    "    public var surface: ColorToken {"
    "        ColorToken(light: hue.opacity(\(tints.surface.light)), dark: hue.opacity(\(tints.surface.dark)))"
    "    }"
    ""
    swiftDoc("Text and icons on the surface.")
    "    public var ink: ColorToken {"
    "        switch self {"
    for tint in tints.tints {
        "        case .\(tint.name): ColorToken(light: \(Paint(tint.ink.light).swift), dark: \(Paint(tint.ink.dark).swift))"
    }
    "        }"
    "    }"
    ""
    "    var hue: RGBA {"
    "        switch self {"
    for tint in tints.tints { "        case .\(tint.name): \(Paint(tint.hue).swift)" }
    "        }"
    "    }"
    "}"
}

let swiftSyntax = swiftFile {
    "public extension SyntaxTheme {"
    for theme in syntax.themes {
        swiftDoc(theme.about)
        "    static let \(theme.name) = SyntaxTheme("
        "        background: ColorToken(\(Paint(theme.background).swift)),"
        "        colours: ["
        theme.colours.keys.sorted().map { "            .\($0): ColorToken(\(Paint(theme.colours[$0] ?? "").swift))" }.joined(separator: ",\n")
        "        ]"
        "    )"
    }
    "}"
}

let swiftGlyph = swiftFile {
    swiftDoc("The symbols components draw, by role. The raw value is the SF Symbol name, so the UI layer draws them with the system's symbol images.", indent: "")
    "public enum Glyph: String, CaseIterable, Hashable, Sendable {"
    for glyph in icons.glyphs {
        swiftDoc(glyph.about)
        "    case \(glyph.name) = \"\(glyph.sfSymbol)\""
    }
    "}"
}

func textureNames(_ isIn: (Textures.Texture) -> Bool, _ make: (String) -> String) -> [String] {
    textures.textures.filter(isIn).map { make($0.name) }
}

let swiftTexture = swiftFile {
    swiftDoc("The seamless textures Vitral ships (Poly Haven, CC0; see CREDITS.md): small tiles that repeat to fill any space. The raw value names the asset.", indent: "")
    "public enum Texture: String, CaseIterable, Hashable, Sendable {"
    for texture in textures.textures {
        swiftDoc(texture.about)
        "    case \(texture.name)"
    }
    ""
    swiftDoc("Whether the tile has its own dark-mode version (and so isn't dimmed in dark mode).")
    "    public var followsAppearance: Bool {"
    "        \(textureNames({ $0.followsAppearance == true }, { "self == .\($0)" }).joined(separator: " || "))"
    "    }"
    ""
    "    public enum Family: String, CaseIterable, Sendable {"
    "        case \(families.joined(separator: ", "))"
    "    }"
    ""
    "    public var family: Family {"
    "        switch self {"
    for family in families {
        "        case \(textureNames({ $0.family == family }, { ".\($0)" }).joined(separator: ", ")): .\(family)"
    }
    "        }"
    "    }"
    "}"
}

// MARK: - Kotlin

func kotlinColour(_ colour: Colour, dark: Bool) -> String {
    Paint(colour.both ?? (dark ? colour.dark : colour.light) ?? "").kotlin
}

func kotlinMeasures(_ name: String, _ about: String, _ values: [Measures.Measure]) -> [String] {
    lines {
        kotlinDoc(about, indent: "")
        "public object \(name) {"
        for value in values {
            kotlinDoc(value.about)
            "    public val \(capitalised(value.name)): Dp = \(dp(value.android ?? value.value))"
        }
        "}"
    }
}

func dp(_ value: Double) -> String { value == value.rounded() ? "\(Int(value)).dp" : "\(value).dp" }

func kotlinTint(_ tint: Tints.Tint, dark: Bool) -> String {
    let surface = Paint("\(tint.hue) @ \(dark ? tints.surface.dark : tints.surface.light)").kotlin
    let ink = Paint(dark ? tint.ink.dark : tint.ink.light).kotlin
    return "        \(tint.name) = TintColors(surface = \(surface), ink = \(ink)),"
}

func kotlinScheme(_ name: String, _ about: String, dark: Bool) -> [String] {
    lines {
        kotlinDoc(about, indent: "")
        "public fun \(name)(): VitralColors = VitralColors("
        palette.map { "    \($0.name) = \(kotlinColour($0, dark: dark))," }
        "    tints = TintPalette("
        tints.tints.map { kotlinTint($0, dark: dark) }
        "    ),"
        "    isDark = \(dark),"
        ")"
    }
}

let weights = ["regular": "Normal", "medium": "Medium", "semibold": "SemiBold", "bold": "Bold"]
let designs = ["default": "Default", "rounded": "Default", "monospaced": "Monospace"]

func kotlinStyle(_ token: TypeScale.Token) -> String {
    guard let style = type.styles.first(where: { $0.name == token.style }), let weight = weights[token.weight], let design = designs[token.design] else {
        fail("type.json: \(token.name)")
    }
    return "TextStyle(fontSize = \(style.androidSize).sp, lineHeight = \(style.androidLine).sp, fontWeight = FontWeight.\(weight), fontFamily = FontFamily.\(design))"
}

/// Styles the iOS components take straight from Dynamic Type, and Android needs a name for.
let androidOnlyType = [
    TypeScale.Token(name: "subtitle", about: "A line or two under a title.", style: "subheadline", weight: "regular", design: "default"),
    TypeScale.Token(name: "caption", about: "The smallest text under a picture.", style: "caption", weight: "regular", design: "default"),
    TypeScale.Token(name: "captionSmall", about: "Marks beside a control.", style: "caption2", weight: "medium", design: "default")
]

let tokensPackage = "lu.ios.vitral.tokens"

let kotlinColors = kotlinFile(tokensPackage, imports: ["androidx.compose.runtime.Immutable", "androidx.compose.ui.graphics.Color"]) {
    kotlinDoc("Vitral's colours for one appearance, light or dark. Read them from `VitralTheme.colors`; make your own with [copy].", indent: "")
    "@Immutable"
    "@Suppress(\"LongParameterList\")"
    "public class VitralColors("
    for colour in palette {
        kotlinDoc(colour.about)
        "    public val \(colour.name): Color,"
    }
    kotlinDoc("Soft hues for telling things apart.")
    "    public val tints: TintPalette,"
    kotlinDoc("Whether these are the dark colours.")
    "    public val isDark: Boolean,"
    ") {"
    kotlinDoc("These colours with some of them changed.")
    "    public fun copy("
    palette.map { "        \($0.name): Color = this.\($0.name)," }
    "        tints: TintPalette = this.tints,"
    "        isDark: Boolean = this.isDark,"
    "    ): VitralColors = VitralColors("
    palette.map { "        \($0.name) = \($0.name)," }
    "        tints = tints,"
    "        isDark = isDark,"
    "    )"
    "}"
    ""
    kotlinDoc("A tint: a pastel [surface], and an [ink] strong enough to read on it.", indent: "")
    "@Immutable"
    "public class TintColors(public val surface: Color, public val ink: Color)"
    ""
    kotlinDoc("Soft hues for telling things apart: lanes, tags, card headers. They carry no meaning of their own: amber is not a warning.", indent: "")
    "@Immutable"
    "public class TintPalette("
    tints.tints.map { "    public val \($0.name): TintColors," }
    ") {"
    kotlinDoc("Every tint, in order, to give one to each of a few things.")
    "    public val all: List<TintColors> = listOf(\(tints.tints.map(\.name).joined(separator: ", ")))"
    "}"
    ""
    kotlinScheme("lightVitralColors", "Vitral's light colours.", dark: false)
    ""
    kotlinScheme("darkVitralColors", "Vitral's dark colours.", dark: true)
}

let kotlinMeasureFile = kotlinFile(tokensPackage, imports: ["androidx.compose.ui.unit.Dp", "androidx.compose.ui.unit.dp"]) {
    kotlinMeasures("Spacing", "Gaps and padding. Each step roughly doubles, so a layout picks a step rather than a number.", measures.space)
    ""
    kotlinMeasures("Radii", "Corner radii. Nested shapes take the next radius down, so their corners stay concentric.", measures.radius)
    ""
    kotlinMeasures("Sizes", "Fixed sizes.", measures.size)
    ""
    kotlinDoc("The sizes workspace panels open at, and how far a drag may take them.", indent: "")
    "public object PanelSizes {"
    for panel in measures.panels {
        kotlinDoc(panel.about)
        "    public val \(capitalised(panel.name)): PanelSize = PanelSize(min = \(dp(panel.min)), ideal = \(dp(panel.ideal)), max = \(dp(panel.max)))"
    }
    "}"
}

let kotlinType = kotlinFile(tokensPackage, imports: [
    "androidx.compose.runtime.Immutable", "androidx.compose.ui.text.TextStyle", "androidx.compose.ui.text.font.FontFamily",
    "androidx.compose.ui.text.font.FontWeight", "androidx.compose.ui.unit.sp"
]) {
    kotlinDoc("Vitral's text styles, in sp and the system's font. Read them from `VitralTheme.typography`; pass your own to the theme to change them.", indent: "")
    "@Immutable"
    "public class VitralTypography("
    for token in type.tokens + androidOnlyType {
        kotlinDoc(token.about)
        "    public val \(token.name): TextStyle = \(kotlinStyle(token)),"
    }
    ")"
}

let kotlinSyntax = kotlinFile(tokensPackage, imports: ["androidx.compose.ui.graphics.Color"]) {
    kotlinDoc("The themes Vitral ships for code.", indent: "")
    "public object SyntaxThemes {"
    for theme in syntax.themes {
        kotlinDoc(theme.about)
        "    public val \(capitalised(theme.name)): SyntaxTheme = SyntaxTheme("
        "        background = \(Paint(theme.background).kotlin),"
        "        colors = mapOf("
        theme.colours.keys.sorted().map { "            CodeRole.\(capitalised($0)) to \(Paint(theme.colours[$0] ?? "").kotlin)," }
        "        ),"
        "    )"
    }
    "}"
}

let kotlinIcons = kotlinFile("lu.ios.vitral", imports: ["androidx.annotation.DrawableRes"]) {
    kotlinDoc("The icons Vitral's components draw, by role, each a rounded Material Symbol. Use them with `painterResource`, or any icon of your own wherever a component takes one.", indent: "")
    "public object VitralIcons {"
    for glyph in icons.glyphs {
        kotlinDoc(glyph.about)
        "    @DrawableRes"
        "    public val \(capitalised(glyph.name)): Int = R.drawable.vitral_ic_\(glyph.materialSymbol)"
    }
    "}"
}

func kotlinTextureCase(_ texture: Textures.Texture) -> String {
    let resource = "R.drawable.vitral_texture_\(snake(texture.name))"
    let dark = texture.followsAppearance == true ? ", \(resource)_dark" : ""
    return "    \(capitalised(texture.name))(Family.\(capitalised(texture.family)), \(resource)\(dark)),"
}

let kotlinTexture = kotlinFile("lu.ios.vitral", imports: ["androidx.annotation.DrawableRes"]) {
    kotlinDoc("The seamless textures Vitral ships (Poly Haven, CC0; see CREDITS.md): small tiles that repeat to fill any space.", indent: "")
    "public enum class Texture("
    "    public val family: Family,"
    "    @param:DrawableRes internal val light: Int,"
    "    @param:DrawableRes internal val dark: Int = light,"
    ") {"
    for texture in textures.textures {
        kotlinDoc(texture.about)
        kotlinTextureCase(texture)
    }
    "    ;"
    ""
    kotlinDoc("Whether the tile has its own dark version, and so isn't dimmed in the dark.")
    "    public val followsAppearance: Boolean get() = light != dark"
    ""
    kotlinDoc("What a texture is made of.")
    "    public enum class Family { \(families.map(capitalised).joined(separator: ", ")) }"
    "}"
}

let swiftFolder = "Sources/VitralTokens/Generated"
let tokensFolder = "Android/vitral-tokens/src/main/kotlin/lu/ios/vitral/tokens/generated"
let uiFolder = "Android/vitral/src/main/kotlin/lu/ios/vitral/generated"
let outputs: [(String, String)] = [
    ("\(swiftFolder)/Palette.swift", swiftPalette),
    ("\(swiftFolder)/Measures.swift", swiftMeasureFile),
    ("\(swiftFolder)/TypeScale.swift", swiftType),
    ("\(swiftFolder)/Tint.swift", swiftTint),
    ("\(swiftFolder)/SyntaxThemes.swift", swiftSyntax),
    ("\(swiftFolder)/Glyph.swift", swiftGlyph),
    ("\(swiftFolder)/Texture.swift", swiftTexture),
    ("\(tokensFolder)/VitralColors.kt", kotlinColors),
    ("\(tokensFolder)/Measures.kt", kotlinMeasureFile),
    ("\(tokensFolder)/VitralTypography.kt", kotlinType),
    ("\(tokensFolder)/SyntaxThemes.kt", kotlinSyntax),
    ("\(uiFolder)/VitralIcons.kt", kotlinIcons),
    ("\(uiFolder)/Texture.kt", kotlinTexture)
]

// MARK: - Write, or check

let isCheck = CommandLine.arguments.contains("--check")
let stale = outputs.filter { path, text in (try? String(contentsOf: root.appendingPathComponent(path), encoding: .utf8)) != text }.map(\.0).sorted()
if isCheck {
    if !stale.isEmpty { fail("not what Tokens/*.json says: \(stale.joined(separator: ", ")). Run: swift Scripts/GenerateTokens.swift") }
    print("generated sources match the JSON")
} else {
    for (path, text) in outputs where stale.contains(path) {
        let file = root.appendingPathComponent(path)
        do {
            try FileManager.default.createDirectory(at: file.deletingLastPathComponent(), withIntermediateDirectories: true)
            try text.write(to: file, atomically: true, encoding: .utf8)
        } catch { fail("\(path): \(error)") }
        print("wrote \(path)")
    }
}
