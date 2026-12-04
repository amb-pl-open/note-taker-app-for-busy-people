import SwiftUI

enum Route: Hashable {
    case edit(UUID)
    case new(NoteType, String)
}

struct NoteListView: View {
    @EnvironmentObject var store: NoteStore
    @EnvironmentObject var settings: AppSettings
    @State private var path = NavigationPath()
    @State private var query = ""
    @State private var filter: NoteType? = nil
    @State private var jot = ""
    @State private var showVoice = false
    @State private var showSettings = false
    @State private var shareNote: Note?
    @State private var deleteNote: Note?
    @State private var toast: String?
    @FocusState private var jotFocused: Bool

    private var notes: [Note] { store.filtered(type: filter, query: query, sortByUpdated: settings.sortByUpdated) }

    var body: some View {
        NavigationStack(path: $path) {
            VStack(spacing: 0) {
                header
                searchBar
                chips
                list
            }
            .background(Theme.bg.ignoresSafeArea())
            .safeAreaInset(edge: .bottom) { jotBar }
            .toolbar(.hidden, for: .navigationBar)
            .navigationDestination(for: Route.self) { route in
                switch route {
                case .edit(let id): NoteEditorView(noteID: id, newType: nil, prefill: "")
                case .new(let type, let text): NoteEditorView(noteID: nil, newType: type, prefill: text)
                }
            }
        }
        .tint(Theme.accent)
        .sheet(isPresented: $showVoice) {
            VoiceSheet(title: "Voice note") { phrases in
                var n = Note(type: .voice)
                n.body = TextJoin.join(phrases, settings.effectiveLanguage)
                store.upsert(n)
                if filter != nil && filter != .voice { filter = nil }
                flash("Voice note saved · " + TimeFmt.time(n.created))
            }
            .environmentObject(settings)
        }
        .sheet(isPresented: $showSettings) { SettingsView().environmentObject(settings) }
        .sheet(item: $shareNote) { n in ShareOptionsView(note: n).environmentObject(settings) }
        .confirmationDialog("Delete note?", isPresented: Binding(get: { deleteNote != nil }, set: { if !$0 { deleteNote = nil } }),
                            titleVisibility: .visible, presenting: deleteNote) { n in
            Button("Delete “\(n.displayTitle)”", role: .destructive) { store.delete(n.id) }
        } message: { _ in Text("This can't be undone.") }
        .overlay(alignment: .top) {
            if let t = toast {
                Text(t).jot(15, bold: true).foregroundColor(Theme.onAccent)
                    .padding(.horizontal, 18).padding(.vertical, 10)
                    .background(Theme.accent, in: Capsule())
                    .padding(.top, 8)
                    .transition(.move(edge: .top).combined(with: .opacity))
            }
        }
    }

    private func flash(_ text: String) {
        withAnimation { toast = text }
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.8) { withAnimation { if toast == text { toast = nil } } }
    }

    // MARK: header / search / chips

    private var header: some View {
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 0) {
                Text("Notes").jot(31, bold: true).foregroundColor(Theme.text)
                Text(store.notes.isEmpty ? "No notes yet" : "\(store.notes.count) \(store.notes.count == 1 ? "note" : "notes")")
                    .jot(14.5).foregroundColor(Theme.dim)
            }
            Spacer()
            Button { showSettings = true } label: {
                Image(systemName: "textformat.size").font(.system(size: 20, weight: .semibold))
                    .foregroundColor(Theme.text).frame(width: 46, height: 46)
            }
            .accessibilityLabel("Reading settings")
        }
        .padding(.leading, 22).padding(.trailing, 10).padding(.top, 8)
    }

    private var searchBar: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass").foregroundColor(Theme.dim)
            TextField("Search notes", text: $query).jot(16.5).foregroundColor(Theme.text)
                .textInputAutocapitalization(.never)
            if !query.isEmpty {
                Button { query = "" } label: { Image(systemName: "xmark.circle.fill").foregroundColor(Theme.dim) }
            }
        }
        .padding(.horizontal, 14).padding(.vertical, 12)
        .background(Theme.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(Theme.border))
        .padding(.horizontal, 16).padding(.top, 10)
    }

    private var chips: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                chip("All", nil)
                ForEach(NoteType.allCases) { chip($0.plural, $0) }
            }
            .padding(.horizontal, 16).padding(.vertical, 10)
        }
    }

    private func chip(_ label: String, _ type: NoteType?) -> some View {
        let sel = filter == type
        let col = type?.color ?? Theme.accent
        return Button { filter = type } label: {
            Text(label).jot(15, bold: sel)
                .foregroundColor(sel ? (type == nil ? Theme.onAccent : Theme.bg) : Theme.text)
                .padding(.horizontal, 16).padding(.vertical, 8)
                .background(sel ? col : Theme.surface, in: Capsule())
                .overlay(Capsule().stroke(sel ? Color.clear : Theme.border))
        }
    }

    // MARK: list

    @ViewBuilder private var list: some View {
        if notes.isEmpty {
            VStack {
                Spacer()
                Text(emptyText).jot(16.5).foregroundColor(Theme.dim).multilineTextAlignment(.center).padding(.horizontal, 40)
                Spacer(); Spacer()
            }
            .frame(maxWidth: .infinity)
            .contentShape(Rectangle())
            .onTapGesture { jotFocused = false }
        } else {
            ScrollView {
                LazyVStack(spacing: 10) {
                    ForEach(notes) { n in
                        NavigationLink(value: Route.edit(n.id)) { NoteCard(note: n) }
                            .buttonStyle(.plain)
                            .contextMenu {
                                Button { path.append(Route.edit(n.id)) } label: { Label("Open", systemImage: "square.and.pencil") }
                                Button { shareNote = n } label: { Label("Share…", systemImage: "square.and.arrow.up") }
                                Button { store.setPinned(n.id, !n.pinned) } label: {
                                    Label(n.pinned ? "Unpin" : "Pin to top", systemImage: n.pinned ? "pin.slash" : "pin")
                                }
                                Button(role: .destructive) { deleteNote = n } label: { Label("Delete", systemImage: "trash") }
                            }
                    }
                }
                .padding(.horizontal, 14).padding(.vertical, 4)
            }
            .scrollDismissesKeyboard(.interactively)
        }
    }

    private var emptyText: String {
        if !query.trimmed.isEmpty { return "No notes match “\(query.trimmed)”" }
        if let f = filter { return "No \(f.plural.lowercased()) yet.\nTap + to create one." }
        return "Nothing here yet.\n\nType in the box below to jot a quick timestamped note, tap the mic to speak one, or tap + to pick a note type."
    }

    // MARK: quick jot bar

    private var jotBar: some View {
        HStack(alignment: .bottom, spacing: 8) {
            Menu {
                ForEach(NoteType.allCases) { t in
                    Button { newNote(t) } label: { Label("\(t.name) — \(t.hint)", systemImage: t.symbol) }
                }
            } label: {
                Image(systemName: "plus").font(.system(size: 22, weight: .semibold)).foregroundColor(Theme.onAccent)
                    .frame(width: 50, height: 50).background(Theme.accent, in: RoundedRectangle(cornerRadius: 16))
            }
            .accessibilityLabel("New note")

            TextField("Jot something down…", text: $jot, axis: .vertical)
                .jot(16.5).foregroundColor(Theme.text)
                .lineLimit(1...5)
                .focused($jotFocused)
                .padding(.horizontal, 14).padding(.vertical, 13)
                .frame(minHeight: 50)
                .background(Theme.surface, in: RoundedRectangle(cornerRadius: 16))
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(Theme.border))

            if jot.trimmed.isEmpty {
                Button { showVoice = true } label: {
                    Image(systemName: "mic.fill").font(.system(size: 22)).foregroundColor(NoteType.voice.color).frame(width: 50, height: 50)
                }
                .accessibilityLabel("Voice note (speech to text)")
            } else {
                Button(action: quickJot) {
                    Image(systemName: "paperplane.fill").font(.system(size: 22)).foregroundColor(Theme.accent).frame(width: 50, height: 50)
                }
                .accessibilityLabel("Save jot")
            }
        }
        .padding(.horizontal, 12).padding(.vertical, 10)
        .background(Theme.bg.overlay(Rectangle().fill(Theme.border).frame(height: 0.5), alignment: .top))
    }

    private func newNote(_ t: NoteType) {
        if t == .voice { showVoice = true; return }
        let pre = jot.trimmed
        jot = ""
        path.append(Route.new(t, pre))
    }

    private func quickJot() {
        let t = jot.trimmed
        guard !t.isEmpty else { return }
        var n: Note
        if !t.contains(" "), !t.contains("\n"), t.contains("."), URL(string: Note.normalizedURL(t))?.host != nil {
            n = Note(type: .link)
            n.url = t
        } else {
            n = Note(type: .text)
            n.body = t
        }
        store.upsert(n)
        jot = ""
        flash("Jotted at " + TimeFmt.time(n.created))
    }
}

struct NoteCard: View {
    let note: Note
    @EnvironmentObject var settings: AppSettings

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 8) {
                TypeBadge(type: note.type, label: badgeLabel)
                if note.pinned { Image(systemName: "pin.fill").font(.system(size: 12)).foregroundColor(Theme.accent) }
                Spacer()
                Text(TimeFmt.relative(settings.sortByUpdated ? note.updated : note.created)).jot(13.5).foregroundColor(Theme.dim)
            }
            Text(note.displayTitle).jot(19, bold: true).foregroundColor(Theme.text).lineLimit(2).padding(.top, 10)
            if note.type == .link, !note.url.trimmed.isEmpty {
                Text(note.url.trimmed).jot(14.5).foregroundColor(NoteType.link.color).lineLimit(1).truncationMode(.middle).padding(.top, 3)
            }
            if !preview.isEmpty {
                Text(preview).jot(note.type == .code ? 13.5 : 15.5, mono: note.type == .code)
                    .foregroundColor(Theme.dim).lineLimit(note.type == .checklist || note.type == .code ? 4 : 3).padding(.top, 5)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Theme.surface, in: RoundedRectangle(cornerRadius: 18))
        .overlay(RoundedRectangle(cornerRadius: 18).stroke(Theme.border))
        .contentShape(RoundedRectangle(cornerRadius: 18))
    }

    private var badgeLabel: String {
        let total = note.cleanItems.count
        return note.type == .checklist && total > 0 ? "Checklist · \(note.doneCount)/\(total)" : note.type.name
    }

    private var preview: String {
        switch note.type {
        case .checklist:
            var items = note.cleanItems
            if note.title.trimmed.isEmpty, !items.isEmpty { items.removeFirst() }
            var lines = items.prefix(3).map { ($0.done ? "☑  " : "☐  ") + $0.text.trimmed }
            if items.count > 3 { lines.append("+ \(items.count - 3) more") }
            return lines.joined(separator: "\n")
        case .link: return note.body.trimmed
        default: return note.previewBody
        }
    }
}
