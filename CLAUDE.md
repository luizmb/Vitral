# CLAUDE.md

Guidance for working in this repository.

## Layout

- `Sources/VitralTokens`: plain values (colours, spacing, radii, sizes, type, glass and finishes,
  glyphs, value scales). No SwiftUI, UIKit or AppKit: this target must build on Linux, Windows and
  Android.
- `Sources/Vitral`: SwiftUI components. `Bridging/` is the only place tokens become SwiftUI values
  (`Color(_:)`, `Font(_:)`, `Glass.token(_:)`, `Image(_:)`, `FinishedShape`) and the token-taking
  view modifiers.
- `Tokens/`: the values both platforms use, in JSON. `swift Scripts/GenerateTokens.swift` writes the
  Swift and Kotlin from them; never edit a file under `Generated/` or `generated/`.
- `Android/`: the Jetpack Compose library and its Gallery, on their own Gradle build. See
  `Android/README.md`, which lists the names on both sides and where they differ.
- `Gallery/`: an XcodeGen app showing every token, resource and component. It hosts the snapshot
  tests (`GallerySnapshotTests`), since glass renders only in a real window.

## Build and test

```bash
swift build 2>&1 | xcsift
swift test 2>&1 | xcsift                     # token tests
cd Gallery && xcodegen generate
xcodebuild test -project VitralGallery.xcodeproj -scheme Gallery \
  -destination 'id=33823492-2843-40CB-B4C6-6D013B5EFB2D' -skipMacroValidation   # snapshots
```

xcsift has reported success on an Xcode build whose compiler crashed. For Gallery builds, grep
for `BUILD SUCCEEDED` / `TEST SUCCEEDED` instead.

Recording snapshots: run the tests once, then record on a second run with
`TEST_RUNNER_SNAPSHOT_TESTING_RECORD=all xcodebuild test …`, then run again to check. A reference
taken on the first run in a process can catch glass or images before they settle. Don't
pre-render by swapping the window's root controller: it leaks appearance into later captures.

## Component rules

- **Stateless, pure SwiftUI.** No `@State`, `@GestureState`, `@StateObject` or any view-owned
  state. Inputs are `let` properties, `@Binding`s, and closures that report events.
- **No app frameworks.** Never reference SwiftRex or any architecture library.
- **Readable names**, thing first and variant second: `ButtonPrimary`, `ButtonSecondary`,
  `SegmentedControlGlass`, `StepperJump`. No prefixes like `GButton`.
- **Compose small into big.** A component is built from smaller Vitral components (`Card` uses
  `Hairline`, `PanelList` uses `Panel`). Shared look goes in view extensions. Optional parts are
  added builder-style (`Card(...).header { }.footer { }`), not through many optional init
  parameters.
- **UI logic only.** No business logic, and no heavy math in `body`; layout math belongs in a
  `Layout` and stays cheap.
- **Tokens only.** No literal colours, sizes or fonts in components. Colours come from
  `ColorToken`, which resolves light and dark by itself.
- **Localisable.** User-facing strings and accessibility labels are parameters
  (`LocalizedStringKey` or `Text`). Accessibility identifiers that a component sets itself are
  hardcoded, but kept in an enum.
- **Colours: defaults, then the environment, then the content.** A control marked with the accent
  reads `@Environment(\.accent)`; a surface reads `@Environment(\.surfaceGlass)`. Never hard-code
  `.accent` in a control. A colour that belongs to the content (a tag's tint, a banner's style, a
  palette) is an init parameter with a default.
- **SF Symbols are first-class.** Icons a component draws itself are `Glyph`s (SF Symbols by role).
  Any parameter that takes an icon or artwork takes an `Image`, so callers can pass any SF Symbol.
  Draw a new `Illustration` only where a symbol can't carry the message.
- **Gallery dogfoods.** Everything the Gallery shows is built from Vitral components. Every new
  component gets a Gallery page (or a section on one) showing each state, and with it a snapshot.

## Code style

- Implicit returns, no `return` keyword. No `!`, `as!`, `fatalError`.
- No column alignment with extra spaces.
- Swift Testing (`@Suite`, `@Test`, `#expect`).
- Everything `Sendable`; closures in components are `@MainActor`.

## Android

- **Native, not translated.** The Swift library says how things look and behave, never what the Kotlin
  API is. Follow Compose's API guidelines: `modifier` first of the optional parameters, content in slots,
  `XxxDefaults` objects, hoisted state, `enabled` and `interactionSource` where Material has them.
- **The same look.** Colours, spacing, shapes, glass and finishes match iOS. What belongs to the platform
  (ripples, haptics, pickers, Back, TalkBack, 48 dp of touch, right to left) is Android's.
- **Both or a reason.** A component added on one side is added on the other, with a page in both
  Galleries, or the reason goes in `Android/README.md`.
- **Nothing reads the device** except `VitralTheme`'s default for dark mode. Words are parameters.
- Before a commit: `./gradlew testDebugUnitTest verifyRoborazziDebug lintDebug checkApi`. A page that is meant to look
  different is `recordRoborazziDebug`: look at every picture that changed before committing it. A changed API is `updateApi`, in the
  same commit.
