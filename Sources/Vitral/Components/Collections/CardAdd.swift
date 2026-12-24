#if canImport(SwiftUI)
import SwiftUI
import VitralTokens

/// The card that makes a new one: a dashed outline on clear glass, an icon and a title, in the
/// grid among the cards it adds to.
public struct CardAdd: View {
    @Environment(\.vitralScheme) private var scheme
    let title: Text
    let icon: Image
    let action: @MainActor () -> Void

    public init(_ title: LocalizedStringKey, icon: Image = Image(.add), action: @escaping @MainActor () -> Void) {
        self.init(Text(title), icon: icon, action: action)
    }

    /// With a title already made: shown as it is (`Text(verbatim:)`), or styled text.
    public init(_ title: Text, icon: Image = Image(.add), action: @escaping @MainActor () -> Void) {
        self.title = title
        self.icon = icon
        self.action = action
    }

    public var body: some View {
        Button(action: action) {
            VStack(spacing: Space.medium) {
                icon
                    .font(.title2)
                    .frame(width: Size.controlLarge + Space.medium, height: Size.controlLarge + Space.medium)
                    .overlay(Circle().strokeBorder(Color(.outline, scheme: scheme), style: StrokeStyle(lineWidth: 1.5, dash: [4, 3])))
                title.font(.bodyStrong)
            }
            .foregroundStyle(.inkMuted)
            .frame(maxWidth: .infinity, minHeight: 132)
            .glassSurface(.clear, cornerRadius: Radius.card)
            .overlay(
                RoundedRectangle(cornerRadius: Radius.card, style: .continuous)
                    .strokeBorder(Color(.outline, scheme: scheme), style: StrokeStyle(lineWidth: 1.5, dash: [6, 4]))
            )
            .contentShape(RoundedRectangle(cornerRadius: Radius.card, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}
#endif
