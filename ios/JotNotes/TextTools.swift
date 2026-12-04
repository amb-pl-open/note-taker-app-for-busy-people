import Foundation

enum TimeFmt {
    private static func fmt(_ template: String, _ date: Date) -> String {
        let f = DateFormatter()
        f.locale = Locale.current
        f.setLocalizedDateFormatFromTemplate(template)
        return f.string(from: date)
    }

    /// Respects the phone's 12/24-hour setting.
    static func time(_ d: Date) -> String { fmt("jmm", d) }

    /// "Today, 6:12 PM" / "Yesterday, 9:01 AM" / "Fri 27 Nov, 4:00 PM" / "3 Mar 2025, 4:00 PM"
    static func relative(_ d: Date) -> String {
        let cal = Calendar.current
        if cal.isDateInToday(d) { return "Today, " + time(d) }
        if cal.isDateInYesterday(d) { return "Yesterday, " + time(d) }
        if cal.isDate(d, equalTo: Date(), toGranularity: .year) { return fmt("EEEdMMM", d) + ", " + time(d) }
        return fmt("dMMMyyyy", d) + ", " + time(d)
    }

    /// "Sun 29 Nov 2026 · 6:12 PM"
    static func full(_ d: Date) -> String { fmt("EEEdMMMyyyy", d) + " · " + time(d) }

    /// "29 Nov 2026, 6:12 PM" — for shared text and inserted stamps.
    static func stamp(_ d: Date) -> String { fmt("dMMMyyyy", d) + ", " + time(d) }
}

/// Language-aware tidy-up of dictated phrases (mirrors the Android app).
enum TextJoin {
    static func lang(_ tag: String) -> String {
        String(tag.split(whereSeparator: { $0 == "-" || $0 == "_" }).first ?? "").lowercased()
    }

    static func noSpaces(_ tag: String) -> Bool { ["zh", "ja", "cmn", "yue"].contains(lang(tag)) }

    static func sentenceEnd(_ tag: String) -> String {
        let l = lang(tag)
        if noSpaces(tag) { return "。" }
        if ["th", "lo", "km", "my"].contains(l) { return "" }
        if ["hi", "mr", "ne", "sa", "bn", "as", "pa"].contains(l) { return "।" }
        if l == "ur" { return "۔" }
        return "."
    }

    static func isTerminal(_ c: Character) -> Bool { ".!?।॥。！？۔؟…".contains(c) }

    static func capitalise(_ s: String) -> String {
        let t = s.trimmed
        guard let first = t.first else { return t }
        return first.uppercased() + t.dropFirst()
    }

    /// What goes between existing text and newly dictated text.
    static func glue(_ before: String, _ tag: String, isTitle: Bool = false) -> String {
        guard let last = before.last else { return "" }
        if last.isWhitespace { return "" }
        let sep = noSpaces(tag) ? "" : " "
        if isTitle || isTerminal(last) || !(last.isLetter || last.isNumber) { return sep }
        return sentenceEnd(tag) + sep
    }

    static func join(_ phrases: [String], _ tag: String) -> String {
        var out = ""
        var count = 0
        for raw in phrases {
            let p = raw.trimmed
            if p.isEmpty { continue }
            count += 1
            out += glue(out, tag) + capitalise(p)
        }
        if count > 1, let last = out.last, !isTerminal(last) { out += sentenceEnd(tag) }
        return out
    }
}

/// Text each note type produces when shared.
enum ShareText {
    private static func header(_ n: Note, _ ts: Bool) -> String {
        var s = ""
        if !n.title.trimmed.isEmpty { s += n.title.trimmed + "\n" }
        if ts { s += "🕒 " + TimeFmt.stamp(n.created) + "\n" }
        if !s.isEmpty { s += "\n" }
        return s
    }

    static func plain(_ n: Note, ts: Bool) -> String { (header(n, ts) + n.body.trimmed).trimmed }

    static func checklist(_ n: Note, ts: Bool, onlyOpen: Bool) -> String {
        var s = header(n, ts)
        let items = n.cleanItems
        var shown = 0
        for it in items where !(onlyOpen && it.done) {
            s += (it.done ? "☑ " : "☐ ") + it.text.trimmed + "\n"
            shown += 1
        }
        if onlyOpen, shown == 0, !items.isEmpty { s += "All done ✅\n" }
        if !onlyOpen, !items.isEmpty { s += "\n\(n.doneCount) of \(items.count) done" }
        return s.trimmed
    }

    static func markdown(_ n: Note, ts: Bool) -> String {
        var s = "# \(n.displayTitle)\n\n"
        if ts { s += "_\(TimeFmt.stamp(n.created))_\n\n" }
        for it in n.cleanItems { s += (it.done ? "- [x] " : "- [ ] ") + it.text.trimmed + "\n" }
        return s
    }

    static func link(_ n: Note, ts: Bool) -> String {
        var s = ""
        if !n.title.trimmed.isEmpty { s += n.title.trimmed + "\n" }
        s += Note.normalizedURL(n.url) + "\n"
        if !n.body.trimmed.isEmpty { s += "\n" + n.body.trimmed + "\n" }
        if ts { s += "\n🕒 Saved " + TimeFmt.stamp(n.created) }
        return s.trimmed
    }

    static func code(_ n: Note, ts: Bool) -> String {
        var body = n.body
        while let l = body.last, l.isWhitespace { body.removeLast() }
        return (header(n, ts) + "```\n" + body + "\n```").trimmed
    }

    static func fileName(_ n: Note, ext: String) -> String {
        let allowed = Set("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 _-")
        var base = String(n.displayTitle.filter { allowed.contains($0) }).trimmed
        base = base.split(separator: " ").joined(separator: "_")
        if base.count > 40 { base = String(base.prefix(40)) }
        if base.isEmpty { base = "note" }
        return base + ext
    }
}
