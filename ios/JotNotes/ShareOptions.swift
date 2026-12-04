import SwiftUI
import UIKit

/// Adds an email subject when shared to Mail.
final class SubjectItem: NSObject, UIActivityItemSource {
    let item: Any
    let subject: String
    init(_ item: Any, subject: String) { self.item = item; self.subject = subject }
    func activityViewControllerPlaceholderItem(_ c: UIActivityViewController) -> Any { item }
    func activityViewController(_ c: UIActivityViewController, itemForActivityType t: UIActivity.ActivityType?) -> Any? { item }
    func activityViewController(_ c: UIActivityViewController, subjectForActivityType t: UIActivity.ActivityType?) -> String { subject }
}

enum Sharer {
    /// Presents the system share sheet over whatever is on screen.
    static func present(_ item: Any, subject: String, completion: (() -> Void)? = nil) {
        let vc = UIActivityViewController(activityItems: [SubjectItem(item, subject: subject)], applicationActivities: nil)
        vc.completionWithItemsHandler = { _, _, _, _ in completion?() }
        guard let top = topController() else { return }
        if let pop = vc.popoverPresentationController {
            pop.sourceView = top.view
            pop.sourceRect = CGRect(x: top.view.bounds.midX, y: top.view.bounds.maxY - 80, width: 1, height: 1)
        }
        top.present(vc, animated: true)
    }

    static func file(named name: String, contents: String) -> URL? {
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("shared", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let url = dir.appendingPathComponent(name)
        do { try contents.write(to: url, atomically: true, encoding: .utf8) } catch { return nil }
        return url
    }

    static func topController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive } ?? UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        var top = scene?.windows.first { $0.isKeyWindow }?.rootViewController ?? scene?.windows.first?.rootViewController
        while let p = top?.presentedViewController { top = p }
        return top
    }
}

/// Share sheet whose choices depend on the note type (mirrors Android).
struct ShareOptionsView: View {
    let note: Note
    @EnvironmentObject var settings: AppSettings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @State private var copied = false

    private struct Option: Identifiable {
        let id = UUID()
        let title: String
        let hint: String
        let icon: String
        let run: (Bool) -> Void
    }

    private func shareText(_ s: String) { Sharer.present(s, subject: note.displayTitle) { dismiss() } }

    private func shareFile(_ name: String, _ s: String) {
        if let url = Sharer.file(named: name, contents: s) { Sharer.present(url, subject: note.displayTitle) { dismiss() } }
    }

    private func copy(_ s: String) {
        UIPasteboard.general.string = s
        copied = true
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.7) { dismiss() }
    }

    private var options: [Option] {
        let n = note
        switch n.type {
        case .checklist:
            return [
                Option(title: "Share checklist", hint: "☐ / ☑ list — reads well in WhatsApp, Messages, email", icon: "checklist") { shareText(ShareText.checklist(n, ts: $0, onlyOpen: false)) },
                Option(title: "Share only what's left", hint: "Just the unchecked items — handy for errands", icon: "circle") { shareText(ShareText.checklist(n, ts: $0, onlyOpen: true)) },
                Option(title: "Share as Markdown file (.md)", hint: "Opens as a real checklist in Notion, Obsidian, GitHub", icon: "doc.richtext") { shareFile(ShareText.fileName(n, ext: ".md"), ShareText.markdown(n, ts: $0)) },
                Option(title: "Copy to clipboard", hint: "Paste anywhere", icon: "doc.on.doc") { copy(ShareText.checklist(n, ts: $0, onlyOpen: false)) },
            ]
        case .link:
            let url = Note.normalizedURL(n.url)
            return [
                Option(title: "Share link", hint: "Only the URL — chat apps show a rich preview", icon: "link") { _ in
                    if let u = URL(string: url) { Sharer.present(u, subject: n.displayTitle) { dismiss() } } else { shareText(url) }
                },
                Option(title: "Share link with notes", hint: "Title, URL and your notes together", icon: "text.alignleft") { shareText(ShareText.link(n, ts: $0)) },
                Option(title: "Open in browser", hint: Note.host(of: n.url), icon: "safari") { _ in
                    if let u = URL(string: url) { openURL(u) }
                    dismiss()
                },
                Option(title: "Copy link", hint: "Paste anywhere", icon: "doc.on.doc") { _ in copy(url) },
            ]
        case .code:
            return [
                Option(title: "Share as formatted message", hint: "Wrapped in ``` — monospace in WhatsApp, Slack, Telegram, Discord", icon: "chevron.left.forwardslash.chevron.right") { shareText(ShareText.code(n, ts: $0)) },
                Option(title: "Share as text file", hint: "Keeps indentation exact — for email, Files, chat attachments", icon: "doc.plaintext") { _ in shareFile(ShareText.fileName(n, ext: ".txt"), n.body) },
                Option(title: "Copy code", hint: "Raw code only, no title or timestamp", icon: "doc.on.doc") { _ in copy(n.body) },
            ]
        case .text, .voice:
            return [
                Option(title: "Share as message", hint: "Plain text — WhatsApp, Messages, Telegram, email", icon: "bubble.left") { shareText(ShareText.plain(n, ts: $0)) },
                Option(title: "Share as text file (.txt)", hint: "An attachment — for email, Files, Slack", icon: "doc.plaintext") { shareFile(ShareText.fileName(n, ext: ".txt"), ShareText.plain(n, ts: $0)) },
                Option(title: "Copy to clipboard", hint: "Paste anywhere", icon: "doc.on.doc") { copy(ShareText.plain(n, ts: $0)) },
            ]
        }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 10) {
                    Text(note.displayTitle).jot(15).foregroundColor(Theme.dim).lineLimit(2)
                    Toggle("Include timestamp", isOn: $settings.shareTimestamp)
                        .jot(15.5)
                        .tint(Theme.accent)
                        .padding(.vertical, 4)
                    ForEach(options) { o in
                        Button { o.run(settings.shareTimestamp) } label: {
                            HStack(alignment: .top, spacing: 14) {
                                Image(systemName: o.icon).frame(width: 24).foregroundColor(note.type.color).padding(.top, 2)
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(o.title).jot(16.5, bold: true).foregroundColor(Theme.text)
                                    Text(o.hint).jot(14).foregroundColor(Theme.dim)
                                }
                                Spacer(minLength: 0)
                            }
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(Theme.surfaceAlt, in: RoundedRectangle(cornerRadius: 14))
                        }
                    }
                }
                .padding(20)
            }
            .background(Theme.bg)
            .navigationTitle("Share \(note.type.name.lowercased())")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Close") { dismiss() } } }
            .overlay(alignment: .bottom) {
                if copied {
                    Text("Copied").jot(15, bold: true).padding(.horizontal, 18).padding(.vertical, 10)
                        .background(.thinMaterial, in: Capsule()).padding(.bottom, 30)
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}
