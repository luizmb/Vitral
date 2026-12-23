import Foundation
import Testing
@testable import VitralTokens

/// The cases `Tokens/tests/logic.json` holds for both platforms: the Kotlin library's
/// `SharedCasesTest` runs the same ones, so a control moves the same on iOS and Android.
@Suite struct SharedCasesTests {
    struct Cases: Decodable {
        let scales: [String: Scale]
        let scaleCases: [ScaleCase]
        let dialFractions: [DialFraction]
        let dialTurns: [DialTurn]
        let trackFractions: [TrackFraction]
        let detents: [Detent]
        let initials: [Named]
        let stableColours: [Named]
    }

    struct Scale: Decodable {
        let preset: String?
        let lower: Double?
        let upper: Double?
        let step: Double?
        let precision: Int?
        let taper: String?
        let exponent: Double?
        let points: [[Double]]?

        var scale: ValueScale {
            preset == "consoleGain" ? .consoleGain() : ValueScale((lower ?? 0) ... (upper ?? 1), step: step, precision: precision ?? 2, taper: curve)
        }

        var curve: ValueScale.Taper {
            switch taper {
            case "logarithmic": .logarithmic
            case "power": .power(exponent ?? 1)
            case "breakpoints": .breakpoints((points ?? []).map { .init($0[0], $0[1]) })
            default: .linear
            }
        }
    }

    enum Expected: Decodable {
        case one(Double)
        case many([Double])

        init(from decoder: any Decoder) throws {
            let container = try decoder.singleValueContainer()
            self = try (try? container.decode(Double.self)).map(Expected.one) ?? .many(container.decode([Double].self))
        }

        var values: [Double] {
            switch self {
            case let .one(value): [value]
            case let .many(values): values
            }
        }
    }

    struct ScaleCase: Decodable { let scale: String; let function: String; let input: Double; let by: Int?; let expected: Expected }
    struct DialFraction: Decodable { let angle: Double; let start: Double; let end: Double; let expected: Double }
    struct DialTurn: Decodable { let from: Double; let to: Double; let expected: Double }
    struct TrackFraction: Decodable { let position: Double; let length: Double; let thumb: Double; let reversed: Bool; let expected: Double }
    struct Detent: Decodable { let fraction: Double; let detents: [Double]; let expected: Double }
    struct Named: Decodable { let name: String; let expected: String }

    let cases: Cases

    init() throws {
        let root = URL(fileURLWithPath: #filePath).deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
        cases = try JSONDecoder().decode(Cases.self, from: Data(contentsOf: root.appendingPathComponent("Tokens/tests/logic.json")))
    }

    @Test func scales() throws {
        #expect(!cases.scaleCases.isEmpty)
        for item in cases.scaleCases {
            let scale = try #require(cases.scales[item.scale]).scale
            let found: [Double] = switch item.function {
            case "fraction": [scale.fraction(of: item.input)]
            case "value": [scale.value(at: item.input)]
            case "snapped": [scale.snapped(item.input)]
            case "stepped": [scale.stepped(item.input, by: item.by ?? 1)]
            case "marks": scale.marks(limit: Int(item.input))
            case "marksEvery": scale.marks(every: item.input)
            default: []
            }
            #expect(found.count == item.expected.values.count, "\(item)")
            #expect(zip(found, item.expected.values).allSatisfy { abs($0 - $1) < 0.000_1 }, "\(item): \(found)")
        }
    }

    @Test func geometry() {
        for item in cases.dialFractions {
            #expect(abs(DialGeometry.fraction(forAngle: item.angle, start: item.start, end: item.end) - item.expected) < 1e-9, "\(item)")
        }
        for item in cases.dialTurns {
            #expect(DialGeometry.turn(from: item.from, to: item.to) == item.expected, "\(item)")
        }
        for item in cases.trackFractions {
            #expect(TrackGeometry.fraction(at: item.position, length: item.length, thumb: item.thumb, reversed: item.reversed) == item.expected, "\(item)")
        }
        for item in cases.detents {
            #expect(TrackGeometry.snapped(item.fraction, to: item.detents) == item.expected, "\(item)")
        }
    }

    @Test func names() {
        let palette: [String: ColorToken] = [
            "washTeal": .washTeal, "washViolet": .washViolet, "washPink": .washPink, "washAmber": .washAmber,
            "washGreen": .washGreen, "accent": .accent, "counterAccent": .counterAccent
        ]
        for item in cases.initials { #expect(Initials.of(item.name) == item.expected) }
        for item in cases.stableColours { #expect(ColorToken.stable(for: item.name) == palette[item.expected], "\(item)") }
    }
}
