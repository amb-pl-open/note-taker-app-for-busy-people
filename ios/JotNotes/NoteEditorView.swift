import SwiftUI

struct NoteEditorView: View {
    let noteID: UUID?
    let newType: NoteType?
    let prefill: String

    @EnvironmentObject var store: NoteStore
    @EnvironmentObject var settings: AppSettings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL

    @State private var note = Note()
    @State private var loaded = false
    @State private var deleted = false
    @State private var showVoice = false
    @State private var showShare = false
    @State private var confirmDelete = false
    @FocusState private var focus: Field?

    enum Field: Hashable { case title, body, url, item(UUID) }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                HStack(alignment: .center, spacing: 10) {
                    TypeBadge(type: note.type)
                    Text(meta).jot(13.5).foregroundColor(Theme.dim)
                }
                TextField(note.type == .checklist ? "List name" : "Title", text: $note.title, axis: .vertical)
                    .jot(25, bold: true)
                    .foregroundColor(Theme.text)
                    .focused($focus, equals: .title)
                    .padding(.top, 16).padding(.bottom, 6)
                content
            }
            .padding(.horizontal, 22).padding(.top, 6).padding(.bottom, 60)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(Theme.bg.ignoresSafeArea())
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItemGroup(placement: .primaryAction) {
                Button { showVoice = true } label: { Image(systemName: "mic.fill").foregroundColor(NoteType.voice.color) }
                    .accessibilityLabel("Dictate (speech to text)")
                Button(action: insertTimestamp) { Image(systemName: "clock") }
                    .accessibilityLabel("Insert timestamp")
                Button(action: togglePin) { Image(systemName: note.pinned ? "pin.fill" : "pin") }
                    .accessibilityLabel(note.pinned ? "Unpin" : "Pin")
                Button {
                    save()
                    if !note.isBlank { showShare = true }
                } label: { Image(systemName: "square.and.arrow.up") }
                    .accessibilityLabel("Share")
                Button { confirmDelete = true } label: { Image(systemName: "trash") }
                    .accessibilityLabel("Delete")
            }
        }
        .onAppear(perform: load)
        .onDisappear(perform: save)
        .onChange(of: note) { _ in save() }
        .sheet(isPresented: $showVoice) {
            VoiceSheet(title: note.type == .checklist ? "Speak your items" : "Dictate") { insertDictation($0) }
                .environmentObject(settings)
        }
        .sheet(isPresented: $showShare) { ShareOptionsView(note: note).environmentObject(settings) }
        .confirmationDialog("Delete note?", isPresented: $confirmDelete, titleVisibility: .visible) {
            Button("Delete", role: .destructive) {
                deleted = true
                store.delete(note.id)
                dismiss()
            }
        } message: { Text("This can't be undone.") }
    }

    private var meta: String {
        var s = "Created " + TimeFmt.full(note.created)
        if note.updated.timeIntervalSince(note.created) > 60 { s += "\nEdited " + TimeFmt.relative(note.updated) }
        return s
    }

    // MARK: per-type editors

    @ViewBuilder private var content: some View {
        switch note.type {
        case .checklist: checklist
        case .link: linkEditor
        case .code: codeEditor
        case .text, .voice: textEditor(note.type == .voice ? "Tap the mic above to dictate more…" : "Start writing… or tap the mic to speak", minHeight: 320)
        }
    }

    private func textEditor(_ hint: String, minHeight: CGFloat) -> some View {
        ZStack(alignment: .topLeading) {
            if note.body.isEmpty {
                Text(hint).jot(18).foregroundColor(Theme.dim.opacity(0.7)).padding(.top, 8).padding(.leading, 5)
                    .allowsHitTesting(false)
            }
            TextEditor(text: $note.body)
                .jot(18)
                .foregroundColor(Theme.text)
                .scrollContentBackground(.hidden)
                .scrollDisabled(true)
                .focused($focus, equals: .body)
                .frame(minHeight: minHeight)
        }
        .padding(.horizontal, -5)
    }

    private var codeEditor: some View {
        ZStack(alignment: .topLeading) {
            if note.body.isEmpty {
                Text("Paste or type code…").jot(15, mono: true).foregroundColor(Theme.dim.opacity(0.7)).padding(14).padding(.top, 2)
                    .allowsHitTesting(false)
            }
            TextEditor(text: $note.body)
                .jot(15, mono: true)
                .foregroundColor(Theme.text)
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .scrollContentBackground(.hidden)
                .scrollDisabled(true)
                .focused($focus, equals: .body)
                .frame(minHeight: 260)
                .padding(9)
        }
        .background(Theme.surfaceAlt, in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Theme.border))
        .padding(.top, 8)
    }

    private var linkEditor: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("WEB ADDRESS").jot(13.5, bold: true).foregroundColor(Theme.dim).padding(.top, 10)
            HStack {
                TextField("https://…", text: $note.url, axis: .vertical)
                    .jot(16.5)
                    .foregroundColor(NoteType.link.color)
                    .keyboardType(.URL)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .focused($focus, equals: .url)
                Button {
                    if let u = URL(string: Note.normalizedURL(note.url)), !note.url.trimmed.isEmpty { openURL(u) }
                } label: { Image(systemName: "arrow.up.right.square").font(.system(size: 20)).foregroundColor(NoteType.link.color) }
                    .accessibilityLabel("Open link")
            }
            .padding(.horizontal, 14).padding(.vertical, 12)
            .background(Theme.surface, in: RoundedRectangle(cornerRadius: 14))
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(Theme.border))
            Text("NOTES").jot(13.5, bold: true).foregroundColor(Theme.dim).padding(.top, 14)
            textEditor("Why you saved this, what to remember…", minHeight: 200)
        }
    }

    private var checklist: some View {
        VStack(alignment: .leading, spacing: 0) {
            let total = note.cleanItems.count
            Text(total == 0 ? "Press Return after each item to add the next"
                 : "\(note.doneCount) of \(total) done" + (note.doneCount == total ? "  ✓" : ""))
                .jot(14).foregroundColor(Theme.dim).padding(.top, 4).padding(.bottom, 6)
            ForEach($note.items) { $item in
                HStack(alignment: .top, spacing: 10) {
                    Button { item.done.toggle() } label: {
                        Image(systemName: item.done ? "checkmark.square.fill" : "square")
                            .font(.system(size: 22))
                            .foregroundColor(item.done ? Theme.accent : Theme.dim)
                    }
                    .padding(.top, 9)
                    TextField("Item", text: $item.text, axis: .vertical)
                        .jot(17.5)
                        .foregroundColor(Theme.text)
                        .strikethrough(item.done)
                        .opacity(item.done ? 0.5 : 1)
                        .focused($focus, equals: .item(item.id))
                        .padding(.vertical, 10)
                        .onChange(of: item.text) { text in
                            // Return in an item = start the next item.
                            guard let nl = text.firstIndex(of: "\n") else { return }
                            let before = String(text[..<nl])
                            let after = String(text[text.index(after: nl)...]).replacingOccurrences(of: "\n", with: " ")
                            item.text = before
                            addItem(after: item.id, text: after)
                        }
                    Button { removeItem(item.id) } label: {
                        Image(systemName: "xmark").font(.system(size: 14, weight: .semibold)).foregroundColor(Theme.dim.opacity(0.7))
                    }
                    .padding(.top, 12)
                }
            }
            Button { addItem(after: nil, text: "") } label: {
                Label("Add item", systemImage: "plus").jot(17, bold: true).foregroundColor(Theme.accent)
            }
            .padding(.vertical, 12)
        }
    }

    // MARK: actions

    private func addItem(after id: UUID?, text: String) {
        let new = ChecklistItem(text: text)
        if let id, let i = note.items.firstIndex(where: { $0.id == id }) {
            note.items.insert(new, at: i + 1)
        } else {
            note.items.append(new)
        }
        DispatchQueue.main.async { focus = .item(new.id) }
    }

    private func removeItem(_ id: UUID) {
        note.items.removeAll { $0.id == id }
        if note.items.isEmpty { note.items = [ChecklistItem()] }
    }

    private func load() {
        guard !loaded else { return }
        loaded = true
        if let id = noteID, let n = store.note(id) {
            note = n
        } else {
            var n = Note(type: newType ?? .text)
            if !prefill.isEmpty {
                switch n.type {
                case .link: n.url = prefill
                case .checklist: n.items = prefill.split(separator: "\n").map { ChecklistItem(text: String($0).trimmed) }
                default: n.body = prefill
                }
            }
            note = n
        }
        if note.type == .checklist && note.items.isEmpty { note.items = [ChecklistItem()] }
        if noteID == nil {
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) {
                switch note.type {
                case .checklist: focus = note.items.first.map { Field.item($0.id) }
                case .link: focus = .url
                default: focus = .body
                }
            }
        }
    }

    private func save() {
        guard loaded, !deleted else { return }
        if note.isBlank {
            if store.note(note.id) != nil { store.delete(note.id) }
            return
        }
        var n = note
        if let old = store.note(n.id) {
            var cmp = old
            cmp.pinned = n.pinned
            if cmp.title == n.title && cmp.body == n.body && cmp.url == n.url && cmp.items == n.items {
                if old.pinned != n.pinned { store.setPinned(n.id, n.pinned) }
                return
            }
        }
        n.updated = Date()
        store.upsert(n)
    }

    private func togglePin() { note.pinned.toggle() }

    private func insertTimestamp() {
        let stamp = "[" + TimeFmt.stamp(Date()) + "] "
        switch note.type {
        case .checklist:
            note.items.removeAll { $0.text.trimmed.isEmpty }
            let item = ChecklistItem(text: stamp)
            note.items.append(item)
            DispatchQueue.main.async { focus = .item(item.id) }
        default:
            if focus == .title {
                note.title += (note.title.isEmpty || note.title.hasSuffix(" ") ? "" : " ") + stamp
            } else {
                note.body += (note.body.isEmpty || note.body.hasSuffix("\n") ? "" : "\n") + stamp
                focus = .body
            }
        }
    }

    /// Dictated text goes into the focused field (end of text on iOS) — one item per phrase in checklists.
    private func insertDictation(_ phrases: [String]) {
        let lang = settings.effectiveLanguage
        if note.type == .checklist {
            note.items.removeAll { $0.text.trimmed.isEmpty }
            var insertAt = note.items.count
            if case .item(let id)? = focus, let i = note.items.firstIndex(where: { $0.id == id }) { insertAt = i + 1 }
            for p in phrases.reversed() { note.items.insert(ChecklistItem(text: TextJoin.capitalise(p)), at: min(insertAt, note.items.count)) }
            return
        }
        let text = TextJoin.join(phrases, lang)
        if focus == .title {
            note.title += TextJoin.glue(note.title, lang, isTitle: true) + text
        } else {
            note.body += TextJoin.glue(note.body, lang) + text
        }
    }
}
