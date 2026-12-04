import Foundation

/// Notes are kept in one JSON file in Application Support (protected while the phone is locked).
final class NoteStore: ObservableObject {
    @Published private(set) var notes: [Note] = []
    private let fileURL: URL

    init() {
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        fileURL = dir.appendingPathComponent("notes.json")
        load()
    }

    private func load() {
        guard let data = try? Data(contentsOf: fileURL) else { return }
        notes = (try? JSONDecoder().decode([Note].self, from: data)) ?? []
    }

    private func persist() {
        guard let data = try? JSONEncoder().encode(notes) else { return }
        try? data.write(to: fileURL, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
    }

    func note(_ id: UUID) -> Note? { notes.first { $0.id == id } }

    func upsert(_ note: Note) {
        if let i = notes.firstIndex(where: { $0.id == note.id }) {
            if notes[i] == note { return }
            notes[i] = note
        } else {
            notes.append(note)
        }
        persist()
    }

    func delete(_ id: UUID) {
        notes.removeAll { $0.id == id }
        persist()
    }

    func setPinned(_ id: UUID, _ pinned: Bool) {
        guard let i = notes.firstIndex(where: { $0.id == id }) else { return }
        notes[i].pinned = pinned
        persist()
    }

    func filtered(type: NoteType?, query: String, sortByUpdated: Bool) -> [Note] {
        let q = query.trimmed.lowercased()
        return notes
            .filter { type == nil || $0.type == type }
            .filter { n in
                q.isEmpty
                    || n.title.lowercased().contains(q)
                    || n.body.lowercased().contains(q)
                    || n.url.lowercased().contains(q)
                    || n.items.contains { $0.text.lowercased().contains(q) }
            }
            .sorted { a, b in
                if a.pinned != b.pinned { return a.pinned }
                return sortByUpdated ? a.updated > b.updated : a.created > b.created
            }
    }
}
