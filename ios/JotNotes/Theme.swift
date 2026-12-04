import SwiftUI
import UIKit

enum Theme {
    static func dyn(_ light: UInt32, _ dark: UInt32) -> Color {
        Color(UIColor { $0.userInterfaceStyle == .dark ? UIColor(hex: dark) : UIColor(hex: light) })
    }

    static let bg = dyn(0xF6F4EF, 0x121314)
    static let surface = dyn(0xFFFFFF, 0x1D1E20)
    static let surfaceAlt = dyn(0xEFECE5, 0x26282B)
    static let border = dyn(0xE3DFD6, 0x303235)
    static let text = dyn(0x1B1B1F, 0xECEBE7)
    static let dim = dyn(0x5E5A66, 0xA9A6AE)
    static let accent = dyn(0x2F6F5E, 0x7CC4AE)
    static let onAccent = dyn(0xFFFFFF, 0x0D1F1A)
    static let danger = dyn(0xB3261E, 0xF2B8B5)

    static func typeColor(_ t: NoteType) -> Color {
        switch t {
        case .text: return dyn(0x3366A8, 0x8DB4EA)
        case .checklist: return dyn(0x2E7D4F, 0x84CF9F)
        case .link: return dyn(0x7B4BB7, 0xC3A3EE)
        case .code: return dyn(0xA85A12, 0xE7AE6E)
        case .voice: return dyn(0xB23A62, 0xF29BB8)
        }
    }
}

extension UIColor {
    convenience init(hex: UInt32) {
        self.init(red: CGFloat((hex >> 16) & 0xFF) / 255, green: CGFloat((hex >> 8) & 0xFF) / 255,
                  blue: CGFloat(hex & 0xFF) / 255, alpha: 1)
    }
}

/// Reading-font + size preference applied everywhere via `.jot(size, bold:)`.
struct JotFont: ViewModifier {
    @EnvironmentObject var settings: AppSettings
    let size: CGFloat
    let bold: Bool
    let mono: Bool

    func body(content: Content) -> some View {
        content
            .font(settings.font(size, bold: bold, mono: mono))
            .lineSpacing(size * settings.scale * (mono ? 0.3 : 0.22))
    }
}

extension View {
    func jot(_ size: CGFloat, bold: Bool = false, mono: Bool = false) -> some View {
        modifier(JotFont(size: size, bold: bold, mono: mono))
    }
}

struct TypeBadge: View {
    let type: NoteType
    var label: String? = nil

    var body: some View {
        Text((label ?? type.name).uppercased())
            .jot(11.5, bold: true)
            .tracking(0.7)
            .foregroundColor(type.color)
            .padding(.horizontal, 9)
            .padding(.vertical, 3)
            .background(type.color.opacity(0.15), in: RoundedRectangle(cornerRadius: 8))
    }
}
