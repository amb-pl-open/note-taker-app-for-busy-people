import SwiftUI

/// User preferences, stored in UserDefaults.
final class AppSettings: ObservableObject {
    static let scales: [CGFloat] = [0.9, 1.0, 1.15, 1.3]
    static let sizeNames = ["Small", "Medium", "Large", "X-Large"]

    private let d = UserDefaults.standard

    @Published var sizeIndex: Int { didSet { d.set(sizeIndex, forKey: "size") } }
    @Published var hyperlegible: Bool { didSet { d.set(hyperlegible, forKey: "hyper") } }
    @Published var sortByUpdated: Bool { didSet { d.set(sortByUpdated, forKey: "sortUpdated") } }
    @Published var shareTimestamp: Bool { didSet { d.set(shareTimestamp, forKey: "shareTs") } }
    /// "" = phone default.
    @Published var voiceLanguage: String { didSet { d.set(voiceLanguage, forKey: "voiceLang") } }
    @Published var recentLanguages: [String] { didSet { d.set(recentLanguages, forKey: "voiceRecent") } }

    init() {
        sizeIndex = d.object(forKey: "size") as? Int ?? 1
        hyperlegible = d.object(forKey: "hyper") as? Bool ?? true
        sortByUpdated = d.bool(forKey: "sortUpdated")
        shareTimestamp = d.object(forKey: "shareTs") as? Bool ?? true
        voiceLanguage = d.string(forKey: "voiceLang") ?? ""
        recentLanguages = d.stringArray(forKey: "voiceRecent") ?? []
    }

    var scale: CGFloat { AppSettings.scales[max(0, min(AppSettings.scales.count - 1, sizeIndex))] }

    func font(_ size: CGFloat, bold: Bool = false, mono: Bool = false) -> Font {
        let s = size * scale
        if mono { return .custom("JetBrainsMono-Regular", size: s, relativeTo: .body) }
        if hyperlegible {
            return .custom(bold ? "AtkinsonHyperlegible-Bold" : "AtkinsonHyperlegible-Regular", size: s, relativeTo: .body)
        }
        return .system(size: s, weight: bold ? .bold : .regular)
    }

    func chooseLanguage(_ tag: String) {
        voiceLanguage = tag
        guard !tag.isEmpty else { return }
        recentLanguages = Array(([tag] + recentLanguages.filter { $0 != tag }).prefix(4))
    }

    /// The language actually spoken: the chosen one, or the phone's own.
    var effectiveLanguage: String { voiceLanguage.isEmpty ? Languages.deviceTag : voiceLanguage }
}
