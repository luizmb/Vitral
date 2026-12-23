/// How big a workspace panel may be across: a side panel's width, a bottom panel's height. It
/// opens at `ideal`, and a drag resizes it between `min` and `max`.
public struct PanelSize: Hashable, Sendable {
    public var min: Double
    public var ideal: Double
    public var max: Double

    public init(min: Double, ideal: Double, max: Double) {
        self.min = min
        self.ideal = ideal
        self.max = max
    }

    /// `size` brought within `min ... max`.
    public func clamped(_ size: Double) -> Double {
        Swift.min(Swift.max(size, min), max)
    }
}
