#if canImport(SwiftUI)
import SwiftUI
import VitralTokens
#if canImport(UIKit)
import UIKit
#endif

/// How a carousel's pages move.
public enum CarouselStyle: Hashable, Sendable {
    /// Side by side, sliding.
    case slide
    /// Each page turns in depth as it leaves, like a card flipped over.
    case flip

    /// How far a page turns (degrees) as it moves one page away.
    var turn: Double {
        switch self {
        case .slide: 0
        case .flip: -70
        }
    }

    /// How much a page fades as it moves one page away.
    var fade: Double {
        switch self {
        case .slide: 0.3
        case .flip: 0.5
        }
    }
}

/// Pages through `items` one width at a time, like a page view controller: swipe, or set
/// `selection` (the shown item's id) to move. Stateless: the page is the binding's.
public struct Carousel<Item: Identifiable, Content: View>: View where Item.ID: Sendable {
    @Binding var selection: Item.ID?
    let items: [Item]
    let style: CarouselStyle
    let inset: Double
    let content: (Item) -> Content

    /// - Parameter inset: the space kept on each side of a page.
    public init(
        _ items: [Item],
        selection: Binding<Item.ID?>,
        style: CarouselStyle = .slide,
        inset: Double = Space.large,
        @ViewBuilder content: @escaping (Item) -> Content
    ) {
        self.items = items
        self._selection = selection
        self.style = style
        self.inset = inset
        self.content = content
    }

    public var body: some View {
        ScrollView(.horizontal) {
            LazyHStack(spacing: 0) {
                ForEach(items) { item in
                    content(item)
                        .padding(.horizontal, inset)
                        .containerRelativeFrame(.horizontal)
                        .scrollTransition(axis: .horizontal) { page, phase in
                            page
                                .rotation3DEffect(.degrees(phase.value * style.turn), axis: (x: 0, y: 1, z: 0))
                                .opacity(1 - abs(phase.value) * style.fade)
                        }
                }
            }
            .scrollTargetLayout()
        }
        // Aligned to the pages themselves, not the view's width, so a swipe always rests on one.
        .scrollTargetBehavior(.viewAligned(limitBehavior: .always))
        .scrollPosition(id: $selection)
        .scrollIndicators(.hidden)
        .scrollClipDisabled()
    }
}

/// Where you are in a carousel, and a way to move: the platform's page control. On iOS it is
/// UIKit's own (`UIPageControl`): dots that grow under the finger, a drag across them scrubs
/// through the pages, a tap steps one, and VoiceOver reads it as an adjustable control. Elsewhere,
/// dots on a glass capsule. Stateless: the page is the binding's, set with animation so the
/// carousel follows.
public struct PageDots<ID: Hashable & Sendable>: View {
    @Environment(\.vitralScheme) private var scheme
    @Binding var selection: ID?
    let ids: [ID]
    let pageLabel: (Int, Int) -> Text

    @Environment(\.accent) private var accent

    /// - Parameter pageLabel: what VoiceOver says for a page's dot, given its number and the count
    ///   ("Page 2 of 5"), where the dots are Vitral's own (on iOS the system's control reads itself).
    public init(_ ids: [ID], selection: Binding<ID?>, pageLabel: @escaping (Int, Int) -> Text) {
        self.ids = ids
        self._selection = selection
        self.pageLabel = pageLabel
    }

    var index: Int {
        ids.firstIndex { $0 == selection } ?? 0
    }

    func select(_ page: Int) {
        withAnimation { selection = ids[min(max(page, 0), ids.count - 1)] }
    }

    public var body: some View {
        #if canImport(UIKit)
        NativePageControl(count: ids.count, current: index, current: accent.base, other: .inkFaint, onChange: select)
            .fixedSize()
        #else
        HStack(spacing: Space.small) {
            ForEach(Array(ids.enumerated()), id: \.offset) { page, id in
                Button { select(page) } label: {
                    Circle()
                        .fill(id == selection ? Color(accent.base, scheme: scheme) : Color(.inkFaint, scheme: scheme))
                        .frame(width: Space.small, height: Space.small)
                        .padding(Space.extraSmall)
                        .contentShape(Circle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(pageLabel(page + 1, ids.count))
                .accessibilityAddTraits(id == selection ? .isSelected : [])
            }
        }
        .padding(.horizontal, Space.small)
        .padding(.vertical, Space.extraSmall)
        .glassCapsule()
        #endif
    }
}

#if canImport(UIKit)
/// UIKit's page control, showing `current` of `count` and reporting the page the user moves to.
struct NativePageControl: UIViewRepresentable {
    let count: Int
    let current: Int
    let currentColour: ColorToken
    let otherColour: ColorToken
    let onChange: @MainActor (Int) -> Void

    init(count: Int, current: Int, current currentColour: ColorToken, other otherColour: ColorToken, onChange: @escaping @MainActor (Int) -> Void) {
        self.count = count
        self.current = current
        self.currentColour = currentColour
        self.otherColour = otherColour
        self.onChange = onChange
    }

    func makeCoordinator() -> Relay {
        Relay(onChange: onChange)
    }

    func makeUIView(context: Context) -> UIPageControl {
        let control = UIPageControl()
        // The platform's capsule behind the dots, so they read over any backdrop.
        control.backgroundStyle = .prominent
        control.addTarget(context.coordinator, action: #selector(Relay.changed(_:)), for: .valueChanged)
        return control
    }

    func updateUIView(_ control: UIPageControl, context: Context) {
        context.coordinator.onChange = onChange
        // Only what changed: SwiftUI updates the control on every environment change, and each
        // assignment re-lays it out (and the colours are new objects every time).
        if control.numberOfPages != count { control.numberOfPages = count }
        if control.currentPage != current { control.currentPage = current }
        // In the scheme the app set (`.scheme(_:)`), resolved here: UIKit is given plain colours.
        let isDark = context.environment.vitralScheme == .dark
        let colours = [currentColour.resolved(isDark: isDark), otherColour.resolved(isDark: isDark)]
        if context.coordinator.colours != colours {
            context.coordinator.colours = colours
            control.currentPageIndicatorTintColor = UIColor(colours[0])
            control.pageIndicatorTintColor = UIColor(colours[1])
        }
    }

    /// Passes UIKit's value-changed event on to the latest `onChange`, and remembers the colours it
    /// last gave the control; it holds no page of its own.
    @MainActor
    final class Relay: NSObject {
        var onChange: @MainActor (Int) -> Void
        var colours: [RGBA] = []

        init(onChange: @escaping @MainActor (Int) -> Void) {
            self.onChange = onChange
        }

        @objc func changed(_ control: UIPageControl) {
            onChange(control.currentPage)
        }
    }
}
#endif
#endif
