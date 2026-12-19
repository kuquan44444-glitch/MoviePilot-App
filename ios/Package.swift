// swift-tools-version: 6.0
import PackageDescription

let package = Package(
  name: "MoviePilotCore",
  defaultLocalization: "zh-Hans",
  platforms: [.iOS(.v16), .macOS(.v14)],
  products: [
    .library(name: "MoviePilotCore", targets: ["MoviePilotCore"]),
    .library(name: "MoviePilotAPI", targets: ["MoviePilotAPI"]),
    .library(name: "MoviePilotSession", targets: ["MoviePilotSession"]),
    .library(name: "MoviePilotPluginUI", targets: ["MoviePilotPluginUI"]),
    .library(name: "MoviePilotPluginForms", targets: ["MoviePilotPluginForms"]),
  ],
  targets: [
    .target(
      name: "MoviePilotCore",
      exclude: [
        "AgentAttachmentContract.swift", "AgentConversationAdapter.swift",
        "AgentConversationCallback.swift", "AgentConversationEventValidation.swift",
        "AgentConversationSessionAliases.swift", "AgentConversationStopResult.swift",
        "AgentHistoryProtocol.swift", "AgentHistoryRecovery.swift",
        "AgentMarkdownParser.swift", "CommunityMedalsModel.swift",
      ],
      resources: [.process("Resources")]),
    .target(name: "MoviePilotAPI", dependencies: ["MoviePilotCore"]),
    .target(name: "MoviePilotSession", dependencies: ["MoviePilotAPI", "MoviePilotCore"]),
    .target(name: "MoviePilotPluginUI"),
    .target(
      name: "MoviePilotPluginForms",
      dependencies: ["MoviePilotAPI", "MoviePilotCore", "MoviePilotSession", "MoviePilotPluginUI"]),
    .testTarget(
      name: "MoviePilotCoreTests", dependencies: ["MoviePilotCore"],
      exclude: [
        "AgentAttachmentContractTests.swift", "AgentConversationAdapterTests.swift",
        "AgentConversationCallbackTests.swift", "AgentConversationEventTests.swift",
        "AgentConversationEventValidationTests.swift",
        "AgentConversationRecoveryContractTests.swift",
        "AgentConversationSessionAliasesTests.swift", "AgentHistoryRecoveryTests.swift",
        "AgentMarkdownParserTests.swift", "CommunityMedalsModelTests.swift",
      ],
      resources: [.copy("Fixtures")]),
    .testTarget(
      name: "MoviePilotAPITests", dependencies: ["MoviePilotAPI", "MoviePilotCore"],
      exclude: ["AgentConversationSequenceTests.swift", "DiscoverSourceTests.swift"]),
    .testTarget(
      name: "MoviePilotSessionTests",
      dependencies: ["MoviePilotSession", "MoviePilotAPI", "MoviePilotCore"]),
    .testTarget(
      name: "MoviePilotPluginUITests", dependencies: ["MoviePilotPluginUI"],
      resources: [.copy("Fixtures")]),
    .testTarget(
      name: "MoviePilotPluginFormsTests",
      dependencies: [
        "MoviePilotPluginForms", "MoviePilotPluginUI", "MoviePilotSession", "MoviePilotAPI",
        "MoviePilotCore",
      ], resources: [.copy("Fixtures")]),
  ],
  swiftLanguageModes: [.v6]
)
