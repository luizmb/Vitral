#if canImport(SwiftUI)
import SwiftUI
import VitralTokens

/// The mark of a choice: filled with the accent and a check when selected, an outline otherwise.
/// Round for one-of-many (radio), square for each-on-its-own (checkbox).
public struct SelectionMark: View {
    @Environment(\.vitralScheme) private var scheme
    public enum Shape: Hashable, Sendable {
        case round, square
    }

    let isSelected: Bool
    let shape: Shape

    @Environment(\.accent) private var accent

    public init(isSelected: Bool, shape: Shape = .round) {
        self.isSelected = isSelected
        self.shape = shape
    }

    private var outline: RoundedRectangle {
        RoundedRectangle(cornerRadius: shape == .round ? Size.selectionMark / 2 : Radius.extraSmall, style: .continuous)
    }

    public var body: some View {
        ZStack {
            if isSelected {
                outline
                    .fill(LinearGradient(colors: [Color(accent.top, scheme: scheme), Color(accent.bottom, scheme: scheme)], startPoint: .top, endPoint: .bottom))
                    .shadow(color: Color(accent.glow, scheme: scheme), radius: 5, y: 2)
                Image(.checkmark)
                    .font(.caption.weight(.bold))
                    .foregroundStyle(.onAccent)
            } else {
                outline.strokeBorder(Color(.outline, scheme: scheme), lineWidth: 1.5)
            }
        }
        .frame(width: Size.selectionMark, height: Size.selectionMark)
        .accessibilityHidden(true)
    }
}

/// An option that's on or off by itself: a square mark and its label. Reads as a toggle to
/// VoiceOver.
public struct Checkbox: View {
    let title: Text
    @Binding var isOn: Bool

    public init(_ title: LocalizedStringKey, isOn: Binding<Bool>) {
        self.init(Text(title), isOn: isOn)
    }

    /// With text already made: shown as it is (`Text(verbatim:)`), or styled text.
    public init(_ title: Text, isOn: Binding<Bool>) {
        self.title = title
        self._isOn = isOn
    }

    public var body: some View {
        Button { isOn.toggle() } label: {
            HStack(spacing: Space.medium) {
                SelectionMark(isSelected: isOn, shape: .square)
                title
                    .font(.body)
                    .foregroundStyle(.ink)
            }
            .padding(.vertical, Space.small)
            .frame(minHeight: Size.hitTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityRepresentation { Toggle(isOn: $isOn) { title } }
    }
}

/// A setting that takes effect at once: the system switch, in the accent, with an optional line
/// under the title saying what it does.
public struct ToggleSwitch: View {
    @Environment(\.vitralScheme) private var scheme
    let title: Text
    let detail: Text?
    @Binding var isOn: Bool

    @Environment(\.accent) private var accent

    public init(_ title: LocalizedStringKey, detail: Text? = nil, isOn: Binding<Bool>) {
        self.init(Text(title), detail: detail, isOn: isOn)
    }

    public init(_ title: Text, detail: Text? = nil, isOn: Binding<Bool>) {
        self.title = title
        self.detail = detail
        self._isOn = isOn
    }

    public var body: some View {
        Toggle(isOn: $isOn) {
            VStack(alignment: .leading, spacing: Space.hairline) {
                title
                    .font(.body)
                    .foregroundStyle(.ink)
                detail.map { detail in
                    detail.font(.detail).foregroundStyle(.inkMuted)
                }
            }
        }
        .toggleStyle(.switch)
        .tint(Color(accent.base, scheme: scheme))
        .padding(.vertical, Space.small)
        .frame(minHeight: Size.hitTarget)
    }
}
#endif
