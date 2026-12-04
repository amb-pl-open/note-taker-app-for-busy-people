import SwiftUI

@main
struct JotNotesApp: App {
    @StateObject private var store = NoteStore()
    @StateObject private var settings = AppSettings()

    var body: some Scene {
        WindowGroup {
            NoteListView()
                .environmentObject(store)
                .environmentObject(settings)
        }
    }
}
