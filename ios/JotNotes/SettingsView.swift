import SwiftUI

struct SettingsView: View {
    @EnvironmentObject var settings: AppSettings
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text("Clear, comfortable text.\nBe sure: 0O · 1lI · rn m · 6:12 PM")
                        .jot(17)
                        .foregroundColor(Theme.text)
                        .padding(.vertical, 6)
                }
                Section("Text size") {
                    Picker("Text size", selection: $settings.sizeIndex) {
                        ForEach(0..<AppSettings.sizeNames.count, id: \.self) { Text(AppSettings.sizeNames[$0]).tag($0) }
                    }
                    .pickerStyle(.segmented)
                }
                Section {
                    Picker("Font", selection: $settings.hyperlegible) {
                        Text("Hyperlegible").tag(true)
                        Text("System").tag(false)
                    }
                    .pickerStyle(.segmented)
                } header: { Text("Font") } footer: {
                    Text("Atkinson Hyperlegible was designed by the Braille Institute so every letter is easy to tell apart.")
                }
                Section {
                    NavigationLink {
                        LanguagePicker().environmentObject(settings)
                    } label: {
                        Label(Languages.label(settings), systemImage: "globe")
                    }
                } header: { Text("Voice language") } footer: {
                    Text("Phone default follows your phone's language. You can also switch language while dictating.")
                }
                Section("Sort notes by") {
                    Picker("Sort", selection: $settings.sortByUpdated) {
                        Text("Time created").tag(false)
                        Text("Last edited").tag(true)
                    }
                    .pickerStyle(.segmented)
                }
            }
            .navigationTitle("Reading settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
        }
    }
}
