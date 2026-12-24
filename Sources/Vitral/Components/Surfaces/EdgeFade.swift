#if canImport(SwiftUI)
import SwiftUI
import VitralTokens

/// A soft fade where content runs under a bar: frosting strongest at the screen's edge and gone
/// `beyond` points past the safe area, like a scroll view's edge effect for content that isn't a
/// scroll view (a canvas, a chart). Its depth is the safe-area inset on that edge (the bar, the
/// home indicator, a button set in with `safeAreaInset`), never a fixed height. It draws into the
/// safe area and takes no touches.
public struct EdgeFade: View {
    /// How far the content fades.
    public enum Depth: Hashable, Sendable {
        /// A thin frosting: the content stays readable under the bar.
        case soft
        /// Layers of heavier frosting toward the edge: the content blurs more and more until it's
        /// gone, so a floating button reads on its own.
        case deep
    }

    let edge: VerticalEdge
    let beyond: Double
    let depth: Depth

    public init(_ edge: VerticalEdge, beyond: Double = Space.huge, depth: Depth = .soft) {
        self.edge = edge
        self.beyond = beyond
        self.depth = depth
    }

    public var body: some View {
        GeometryReader { proxy in
            ZStack {
                ForEach(Array(layers.enumerated()), id: \.offset) { _, layer in
                    Rectangle()
                        .fill(layer.material)
                        .mask(mask(reach: layer.reach, solid: layer.solid))
                }
            }
            .frame(height: (edge == .top ? proxy.safeAreaInsets.top : proxy.safeAreaInsets.bottom) + beyond)
            .frame(maxHeight: .infinity, alignment: edge == .top ? .top : .bottom)
            .ignoresSafeArea()
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    /// Each layer: its material, how far from the edge it reaches (a fraction of the fade's height)
    /// and how much of that it holds solid before fading. Heavier materials stay nearer the edge.
    var layers: [(material: Material, reach: Double, solid: Double)] {
        switch depth {
        case .soft:
            [(.ultraThinMaterial, 1, 0.45)]
        case .deep:
            [
                (.ultraThinMaterial, 1, 0.5),
                (.thinMaterial, 0.8, 0.5),
                (.regularMaterial, 0.6, 0.55),
                (.thickMaterial, 0.4, 0.6),
            ]
        }
    }

    func mask(reach: Double, solid: Double) -> LinearGradient {
        LinearGradient(
            stops: [
                .init(color: .black, location: 0),
                .init(color: .black.opacity(0.6), location: reach * solid),
                .init(color: .clear, location: reach),
            ],
            startPoint: edge == .top ? .top : .bottom,
            endPoint: edge == .top ? .bottom : .top
        )
    }
}
#endif
