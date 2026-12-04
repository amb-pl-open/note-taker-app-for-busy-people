import SwiftUI

enum NoteType: Int, Codable, CaseIterable, Identifiable {
    case text = 0, checklist, link, code, voice

    var id: Int { rawValue }
    var name: String { ["Note", "Checklist", "Link", "Code", "Voice"][rawValue] }
    var plural: String { ["Notes", "Checklists", "Links", "Code", "Voice"][rawValue] }
    var hint: String {
        [
            "Free-form writing, ideas, meeting notes",
            "To-dos, shopping, packing — tick items off",
            "Save a web address with your own notes",
            "Snippets & commands in a monospace font",
            "Speak — your words are typed out for you",
        ][rawValue]
    }
    var symbol: String {
        ["doc.text", "checklist", "link", "chevron.left.forwardslash.chevron.right", "mic.fill"][rawValue]
    }
    var color: Color { Theme.typeColor(self) }
}

struct ChecklistItem: Identifiable, Codable, Equatable, Hashable {
    var id = UUID()
    var done = false
    var text = ""
}

struct Note: Identifiable, Codable, Equatable, Hashable {
    var id = UUID()
    var type: NoteType = .text
    var title = ""
    var body = ""
    var url = ""
    var items: [ChecklistItem] = []
    var pinned = false
    var created = Date()
    var updated = Date()

    init(type: NoteType = .text) {
        self.type = type
    }

    var cleanItems: [ChecklistItem] { items.filter { !$0.text.trimmed.isEmpty } }
    var doneCount: Int { cleanItems.filter(\.done).count }

    var isBlank: Bool {
        title.trimmed.isEmpty && body.trimmed.isEmpty && url.trimmed.isEmpty && cleanItems.isEmpty
    }

    private var firstLine: String {
        if type == .checklist { return cleanItems.first?.text.trimmed ?? "" }
        return body.split(separator: "\n").map { String($0).trimmed }.first { !$0.isEmpty } ?? ""
    }

    /// Title for lists and share subjects; falls back to the first line or the link's host.
    var displayTitle: String {
        if !title.trimmed.isEmpty { return title.trimmed }
        if type == .link, !url.trimmed.isEmpty { return Note.host(of: url) }
        let f = firstLine
        if !f.isEmpty { return f.count > 80 ? String(f.prefix(80)).trimmed + "…" : f }
        return "Untitled \(type.name.lowercased())"
    }

    /// Body for previews — skips the first line when it is already being used as the title.
    var previewBody: String {
        let b = body.trimmed
        guard title.trimmed.isEmpty, type != .link else { return b }
        guard let nl = b.firstIndex(of: "\n") else { return "" }
        return String(b[b.index(after: nl)...]).trimmed
    }

    static func host(of url: String) -> String {
        var u = url.trimmed
        if let r = u.range(of: "://") { u = String(u[r.upperBound...]) }
        if let s = u.firstIndex(of: "/") { u = String(u[..<s]) }
        if u.hasPrefix("www.") { u = String(u.dropFirst(4)) }
        return u
    }

    static func normalizedURL(_ url: String) -> String {
        let u = url.trimmed
        if u.isEmpty { return u }
        if u.range(of: "^[A-Za-z][A-Za-z0-9+.-]*:", options: .regularExpression) != nil { return u }
        return "https://" + u
    }
}

extension String {
    var trimmed: String { trimmingCharacters(in: .whitespacesAndNewlines) }
}
