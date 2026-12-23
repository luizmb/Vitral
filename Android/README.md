# Vitral for Android

The same design system for Jetpack Compose, on Android 9 (API 28) and later. Written in Kotlin for
Compose: it shares its values with the Swift library, and no code or binaries.

- **`vitral-tokens`**: colours, spacing, radii, sizes, type, and the value scales behind knobs and faders.
- **`vitral`**: the theme, glass, finishes, backdrops and components.
- **`gallery`**: an app showing every one of them, each with the code it's made of.

## Install

Until it's published, include the build from a checkout of this repository (a submodule, say):

```kotlin
// settings.gradle.kts
includeBuild("Vitral/Android") {
    dependencySubstitution {
        substitute(module("lu.ios.vitral:vitral")).using(project(":vitral"))
    }
}

// app/build.gradle.kts
implementation("lu.ios.vitral:vitral")
```

## Use

```kotlin
VitralTheme {
    GlassScene(backdrop = { Backdrop(BackdropStyle.Grid()) }) {
        GlassCard(
            title = { Text("U-234 Inhalation") },
            subtitle = { Text("ICRP 137, Type S") },
            footer = {
                ActionBar {
                    ActionBarButton(onClick = edit, icon = { Icon(painterResource(R.drawable.edit), null) }) { Text("Edit") }
                }
            },
        ) {
            TagCloud { Tag { Text("Nuclear") } }
        }
    }
}
```

It works as Compose libraries do: `modifier` is the first optional parameter, content goes in slots,
state is hoisted, and defaults live in objects such as `ButtonDefaults` and `GlassDefaults`. Material 3
components work beside it, coloured from the same theme.

- **Dark mode** follows the system. Pass `VitralTheme(darkTheme = …)` to say otherwise, for a screen or
  any part of one. Nothing but that default reads the device.
- **Colours**: `VitralTheme.colors`. `ProvideAccent` changes the accent for everything inside it.
- **Glass** shows what its `GlassScene` has behind it, never other glass. For content that scrolls under
  a bar, make the content the source: `Modifier.glassSource(state)`, with the bar in `ProvideGlassScene(state)`.
- **Words** are always parameters, TalkBack's too. Vitral formats no numbers or dates.
- **Back** closes overlays, sheets and a narrow `Workspace`'s panels, following the predictive gesture.
  They only ask, through `onDismissRequest` or `onVisibleChange`: your state decides.

### How glass is drawn

| `GlassEffects` | Needs | What it does |
|---|---|---|
| `Refracted` | Android 13 | Blurs what's behind, and bends it at the edge |
| `Blurred` | Android 12 | Blurs what's behind |
| `Frosted` | Android 9 | Shows one blurred copy of a drawn or still backdrop; over live content, a nearly solid surface |
| `Solid` | Android 9 | A plain surface of the same shape, for tests and reduced transparency |

The default, `Best`, takes the first the device can do. The tint, light, rim and shadow are the same in
all of them. Pass a lower one to `VitralTheme(glassEffects = …)` on devices you find too slow for it.

A knob or fader redraws when a parameter changes, so give it the same `valueText` function each time
(`remember` it): a new one on every recomposition redraws every control on the screen for each move.

## From the Swift library

| Swift | Kotlin |
|---|---|
| `Color(.accent)`, `ColorToken` | `VitralTheme.colors.accent` |
| `.appearance(_:)`, `Appearance` | `VitralTheme(darkTheme = …)`, `Appearance` |
| `.accent(_:)`, `.surfaceGlass(_:)`, `.controlFinish(_:)` | `ProvideAccent`, `ProvideSurfaceGlass`, `ProvideControlFinish` |
| `GlassToken`, `.glassSurface`, `.glassCapsule` | `Glass`, `GlassDefaults`, `Modifier.glass` |
| `FinishToken`, `.finish(_:in:)` | `Finish`, `Modifier.finish` |
| `Glyph` | `VitralIcons` (Material Symbols) |
| `Backdrop`, `.edgeFade` | `Backdrop`, `BackdropStyle`, `GlassScene`, `Modifier.edgeFade` |
| `.overlay(isPresented:)`, `.progressOverlay(_:)`, `.adaptiveSheet()` | `GlassOverlay` (with a `ProgressPanel`), `AdaptiveSheet` |
| `ButtonPrimary`, `ButtonSecondary`, `Pill`, `ToggleButtonLatched` | `PrimaryButton`, `SecondaryButton`, `GlassPill`, `GlassIconButton`, `LatchButton` |
| `Checkbox`, `ToggleSwitch`, `RadioList`, `SegmentedControlGlass`, `StepperJump` | `CheckboxRow`, `SwitchRow`, `RadioGroup`, `SegmentedControl`, `JumpStepper` |
| `FieldText`, `FieldSecure`, `FieldSearch`, form fields | `GlassTextField`, `PasswordField`, `SearchField`, `MenuField`, `NumberField`, `StepperField`, `DateField`, `TimeField`, `EntryList`, … |
| `Knob`, `JogDial`, `Fader`, `ValueScale`, `ControlEvent` | the same names |
| `Panel`, `PanelList`, `Row` | `GlassPanel`, `PanelList`, `ListRow` |
| `GlassList`, `GlassSection`, `.rowActions(_:)`, `.onMove` | `GlassList`, `glassSection`, `SwipeActions`, `Modifier.reorderable` |
| `Card`, `CardAdd`, `IconGroup`, `IconTile`, `IconTileAdd` | `GlassCard`, `AddCard`, `IconGroup`, `IconTile`, `AddIconTile` |
| `Carousel`, `PageDots`, `SegmentedPages` | `Carousel`, `PageIndicator`, `SegmentedPager`, all on a `PagerState` |
| `Tag`, `TagToggle`, `TagCloud`, `Swatch`, `Badge`, `Monogram`, `Stat` | `Tag`, `ToggleTag`, `TagCloud`, `Swatch`, `Badge`, `Monogram`, `Stat` |
| `MessageBubble`, `Composer` | `MessageBubble`, `MessageComposer` |
| `Banner`, `EmptyState`, `ErrorScreen`, `ProgressPanel` | `Banner`, `EmptyState`, `ErrorState`, `ProgressPanel` |
| `Page`, `LabelledGroup`, `SectionLabel`, `Hairline`, `Workspace`, `CodeBlock` | the same names |

## Where it differs from iOS, and why

- **Icons** are Material Symbols, and text is the system's font at the user's size.
- **Touch** gives a ripple, controls take at least 48 dp of touch, and knobs and faders tick at their
  detents.
- **Date and time** open Material's pickers, which Android users know.
- **Lists** reorder by holding and dragging a handle, with no edit mode. Swipe actions are also in the
  row's long-press menu and in TalkBack's actions, where they can be found without knowing the gesture.
- **Knobs and faders in a scrolling page** leave a drag across their own direction to the page, and an
  absolute one jumps to a tap when the finger lifts, not when it lands. Otherwise scrolling past one
  would change it.
- **Sides** are start and end: panels, faders and rows mirror in right-to-left languages.
- **`Workspace`** takes its transition and animation as parameters.
- **`edgeFade`'s** deep fade makes content disappear rather than blur, which costs little on any device.
- **`JogDial`** reports degrees turned.

## Work on it

```bash
cd Android
./gradlew testDebugUnitTest          # behaviour, on Android 9 and 16 (Robolectric; no device needed)
./gradlew verifyRoborazziDebug       # every Gallery page against its pictures in gallery/screenshots
./gradlew recordRoborazziDebug       # takes the pictures again, after a change that is meant to be seen
./gradlew lintDebug checkApi
./gradlew :gallery:installRelease    # release: debug builds of Compose are much slower
```

`updateApi` rewrites `api/*.api`, the public API as reviewed. Kotlin values under `generated/` come from
`Tokens/*.json`: run `swift Scripts/GenerateTokens.swift` from the repository's root after changing one.

The Gallery opens on a page, as a script wants it:
`adb shell am start -n lu.ios.vitral.gallery/.MainActivity --es page Knobs --es look dark --es effects Frosted`.
