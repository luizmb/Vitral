// swift-tools-version: 6.3

import PackageDescription

let package = Package(
    name: "Vitral",
    platforms: [.iOS(.v26), .macOS(.v26)],
    products: [
        .library(name: "VitralTokens", targets: ["VitralTokens"]),
        .library(name: "Vitral", targets: ["Vitral"])
    ],
    targets: [
        // Plain values, no UI framework: builds on Linux, Windows and Android.
        .target(name: "VitralTokens"),
        .testTarget(name: "VitralTokensTests", dependencies: ["VitralTokens"]),
        // SwiftUI components on the tokens. Offered everywhere, so that a package that shares code with other platforms can
        // depend on it, and empty where there is no SwiftUI.
        .target(name: "Vitral", dependencies: ["VitralTokens"], resources: [.process("Resources")])
    ]
)
