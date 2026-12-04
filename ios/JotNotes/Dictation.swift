import AVFoundation
import Foundation
import Speech
import SwiftUI

enum Languages {
    static var deviceTag: String {
        Locale.preferredLanguages.first ?? Locale.current.identifier.replacingOccurrences(of: "_", with: "-")
    }

    /// Languages Apple's speech recogniser supports on this phone.
    static var supported: [String] {
        SFSpeechRecognizer.supportedLocales()
            .map { $0.identifier.replacingOccurrences(of: "_", with: "-") }
            .sorted { englishName($0).localizedCaseInsensitiveCompare(englishName($1)) == .orderedAscending }
    }

    static func englishName(_ tag: String) -> String {
        if tag.isEmpty { return "Phone default" }
        return Locale(identifier: "en").localizedString(forIdentifier: tag) ?? tag
    }

    static func nativeName(_ tag: String) -> String {
        let n = Locale(identifier: tag).localizedString(forIdentifier: tag) ?? tag
        return n.prefix(1).uppercased() + n.dropFirst()
    }

    static func label(_ settings: AppSettings) -> String {
        settings.voiceLanguage.isEmpty ? "Phone default · " + nativeName(deviceTag) : nativeName(settings.voiceLanguage)
    }
}

/// Holds the current recognition request so the audio thread can feed it.
private final class AudioFeed: @unchecked Sendable {
    private let lock = NSLock()
    private var request: SFSpeechAudioBufferRecognitionRequest?

    func set(_ r: SFSpeechAudioBufferRecognitionRequest?) { lock.lock(); request = r; lock.unlock() }

    func append(_ buffer: AVAudioPCMBuffer) {
        lock.lock(); let r = request; lock.unlock()
        r?.append(buffer)
    }
}

/// Continuous dictation: Apple's recogniser is restarted after each phrase (a pause of ~1.5 s),
/// so you can talk for as long as you like and each phrase becomes a sentence.
final class Dictation: ObservableObject {
    @Published var phrases: [String] = []
    @Published var partial = ""
    @Published var level: CGFloat = 0
    @Published var status = "Starting microphone…"
    @Published var error: String?

    private let engine = AVAudioEngine()
    private let feed = AudioFeed()
    private var recognizer: SFSpeechRecognizer?
    private var request: SFSpeechAudioBufferRecognitionRequest?
    private var task: SFSpeechRecognitionTask?
    private var silenceTimer: Timer?
    private var running = false
    private var finishing = false
    private var failures = 0
    private var onFinished: (([String]) -> Void)?

    /// nil when both speech recognition and the microphone are allowed, otherwise a message for the user.
    static func requestPermissions() async -> String? {
        let speech: SFSpeechRecognizerAuthorizationStatus = await withCheckedContinuation { c in
            SFSpeechRecognizer.requestAuthorization { c.resume(returning: $0) }
        }
        guard speech == .authorized else {
            return "Speech recognition is off for Jot Notes. Turn it on in Settings › Jot Notes › Speech Recognition."
        }
        let mic: Bool = await withCheckedContinuation { c in
            AVAudioSession.sharedInstance().requestRecordPermission { c.resume(returning: $0) }
        }
        guard mic else { return "Microphone access is off for Jot Notes. Turn it on in Settings › Jot Notes › Microphone." }
        return nil
    }

    func start(language: String) {
        recognizer = Dictation.makeRecognizer(language)
        guard let r = recognizer else {
            error = "Speech recognition isn't available for \(Languages.englishName(language.isEmpty ? Languages.deviceTag : language)). Pick another language."
            return
        }
        if !r.isAvailable {
            error = "The speech service isn't reachable right now. Check your internet connection and try again."
            return
        }
        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.record, mode: .measurement, options: .duckOthers)
            try session.setActive(true, options: .notifyOthersOnDeactivation)
            let input = engine.inputNode
            let format = input.outputFormat(forBus: 0)
            input.removeTap(onBus: 0)
            let feed = self.feed
            input.installTap(onBus: 0, bufferSize: 1024, format: format) { [weak self] buffer, _ in
                feed.append(buffer)
                let lvl = Dictation.rms(buffer)
                DispatchQueue.main.async { self?.level = lvl }
            }
            engine.prepare()
            try engine.start()
            running = true
            status = "Listening… speak naturally"
            beginTask()
        } catch {
            self.error = "Couldn't start the microphone: \(error.localizedDescription)"
        }
    }

    private static func makeRecognizer(_ tag: String) -> SFSpeechRecognizer? {
        let r = tag.isEmpty ? SFSpeechRecognizer() : SFSpeechRecognizer(locale: Locale(identifier: tag))
        r?.defaultTaskHint = .dictation
        return r
    }

    private static func rms(_ buffer: AVAudioPCMBuffer) -> CGFloat {
        guard let data = buffer.floatChannelData?[0], buffer.frameLength > 0 else { return 0 }
        var sum: Float = 0
        let n = Int(buffer.frameLength)
        for i in stride(from: 0, to: n, by: 4) { sum += data[i] * data[i] }
        let v = sqrt(sum / Float(max(1, n / 4)))
        return CGFloat(min(1, v * 12))
    }

    private func beginTask() {
        guard running, let recognizer else { return }
        let req = SFSpeechAudioBufferRecognitionRequest()
        req.shouldReportPartialResults = true
        req.addsPunctuation = true
        req.taskHint = .dictation
        request = req
        feed.set(req)
        task = recognizer.recognitionTask(with: req) { [weak self] result, error in
            DispatchQueue.main.async { self?.handle(req, result, error) }
        }
    }

    private func handle(_ req: SFSpeechAudioBufferRecognitionRequest, _ result: SFSpeechRecognitionResult?, _ err: Error?) {
        guard req === request else { return } // stale task after a restart
        if let result {
            failures = 0
            let text = result.bestTranscription.formattedString
            if result.isFinal {
                commit(text)
                return
            }
            partial = text
            if !finishing { status = "Listening…" }
            armSilenceTimer()
            return
        }
        if err != nil {
            if !partial.trimmed.isEmpty {
                commit(partial)
                return
            }
            if finishing { finish(); return }
            failures += 1
            if failures > 6 {
                error = "Speech recognition keeps stopping. Check your connection, or download the language in Settings › General › Keyboard › Dictation."
                stopAudio()
                return
            }
            restart()
        }
    }

    /// After a short pause, close the current phrase so it is finalised.
    private func armSilenceTimer() {
        silenceTimer?.invalidate()
        silenceTimer = Timer.scheduledTimer(withTimeInterval: 1.5, repeats: false) { [weak self] _ in
            self?.request?.endAudio()
        }
    }

    private func commit(_ text: String) {
        silenceTimer?.invalidate()
        let t = text.trimmed
        if !t.isEmpty { phrases.append(t) }
        partial = ""
        if finishing { finish(); return }
        if !finishing { status = "Got it — keep going, or tap Done" }
        restart()
    }

    private func restart() {
        task?.cancel()
        task = nil
        request = nil
        feed.set(nil)
        beginTask()
    }

    func switchLanguage(_ tag: String) {
        if !partial.trimmed.isEmpty { phrases.append(partial.trimmed) }
        partial = ""
        error = nil
        guard let r = Dictation.makeRecognizer(tag) else {
            error = "Speech recognition isn't available for that language."
            return
        }
        recognizer = r
        if running {
            restart()
        } else {
            start(language: tag)
        }
    }

    /// Done: finish the phrase being spoken (up to 1.5 s), then hand back everything.
    func finish(_ completion: @escaping ([String]) -> Void) {
        onFinished = completion
        finishing = true
        status = "Finishing…"
        if partial.trimmed.isEmpty || !running {
            finish()
        } else {
            request?.endAudio()
            DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) { [weak self] in self?.finish() }
        }
    }

    private func finish() {
        guard let done = onFinished else { return }
        onFinished = nil
        if !partial.trimmed.isEmpty { phrases.append(partial.trimmed) }
        partial = ""
        stopAudio()
        done(phrases)
    }

    func cancel() {
        onFinished = nil
        stopAudio()
    }

    private func stopAudio() {
        running = false
        silenceTimer?.invalidate()
        task?.cancel()
        task = nil
        request = nil
        feed.set(nil)
        if engine.isRunning { engine.stop() }
        engine.inputNode.removeTap(onBus: 0)
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
        level = 0
    }
}

// MARK: - Listening sheet

struct VoiceSheet: View {
    let title: String
    let onDone: ([String]) -> Void

    @EnvironmentObject var settings: AppSettings
    @StateObject private var dictation = Dictation()
    @Environment(\.dismiss) private var dismiss
    @State private var showLanguages = false

    var body: some View {
        NavigationStack {
            VStack(spacing: 14) {
                Text(dictation.error ?? dictation.status)
                    .jot(14.5)
                    .foregroundColor(dictation.error == nil ? Theme.dim : Theme.danger)
                    .multilineTextAlignment(.center)
                    .frame(minHeight: 40)

                ZStack {
                    Circle()
                        .fill(NoteType.voice.color.opacity(0.18))
                        .frame(width: 120, height: 120)
                        .scaleEffect(1 + dictation.level * 0.45)
                        .animation(.easeOut(duration: 0.09), value: dictation.level)
                    Circle()
                        .fill(NoteType.voice.color)
                        .frame(width: 76, height: 76)
                    Image(systemName: "mic.fill")
                        .font(.system(size: 32, weight: .semibold))
                        .foregroundColor(.white)
                }
                .frame(height: 140)
                .opacity(dictation.error == nil ? 1 : 0.4)

                Button { showLanguages = true } label: {
                    Label(Languages.label(settings), systemImage: "globe")
                        .jot(14.5, bold: true)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 8)
                        .background(Theme.accent.opacity(0.12), in: Capsule())
                }
                .foregroundColor(Theme.accent)

                ScrollViewReader { proxy in
                    ScrollView {
                        transcript
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(14)
                            .id("end")
                    }
                    .background(Theme.surfaceAlt, in: RoundedRectangle(cornerRadius: 14))
                    .onChange(of: dictation.partial) { _ in proxy.scrollTo("end", anchor: .bottom) }
                }

                Text("Pauses are fine — it keeps listening until you tap Done.")
                    .jot(13.5)
                    .foregroundColor(Theme.dim)
                    .multilineTextAlignment(.center)
            }
            .padding(20)
            .background(Theme.bg)
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dictation.cancel(); dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") {
                        dictation.finish { phrases in
                            dismiss()
                            if !phrases.isEmpty { onDone(phrases) }
                        }
                    }
                    .bold()
                }
            }
        }
        .task {
            if let msg = await Dictation.requestPermissions() {
                dictation.error = msg
            } else {
                dictation.start(language: settings.voiceLanguage)
            }
        }
        .onDisappear { dictation.cancel() }
        .sheet(isPresented: $showLanguages) {
            LanguagePicker { tag in dictation.switchLanguage(tag) }
                .environmentObject(settings)
        }
        .interactiveDismissDisabled()
    }

    private var transcript: some View {
        let done = TextJoin.join(dictation.phrases, settings.effectiveLanguage)
        let sep = done.isEmpty || dictation.partial.isEmpty ? "" : " "
        return Group {
            if done.isEmpty && dictation.partial.isEmpty {
                Text("Your words will appear here…").foregroundColor(Theme.dim.opacity(0.7))
            } else {
                Text(done).foregroundColor(Theme.text) + Text(sep + dictation.partial).foregroundColor(Theme.dim)
            }
        }
        .jot(18)
    }
}

// MARK: - Language picker

struct LanguagePicker: View {
    var onChosen: (String) -> Void = { _ in }
    @EnvironmentObject var settings: AppSettings
    @Environment(\.dismiss) private var dismiss
    @State private var query = ""
    private let all = Languages.supported

    private func matches(_ tag: String) -> Bool {
        query.isEmpty
            || Languages.englishName(tag).localizedCaseInsensitiveContains(query)
            || Languages.nativeName(tag).localizedCaseInsensitiveContains(query)
            || tag.localizedCaseInsensitiveContains(query)
    }

    var body: some View {
        NavigationStack {
            List {
                if query.isEmpty {
                    Section {
                        row("", title: "Phone default",
                            subtitle: "Follows your phone: \(Languages.nativeName(Languages.deviceTag)) · \(Languages.englishName(Languages.deviceTag))")
                    }
                    if !settings.recentLanguages.isEmpty {
                        Section("Recent") {
                            ForEach(settings.recentLanguages, id: \.self) { row($0) }
                        }
                    }
                }
                Section(query.isEmpty ? "All languages (\(all.count) on this phone)" : "Results") {
                    ForEach(all.filter(matches), id: \.self) { row($0) }
                }
            }
            .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search languages")
            .navigationTitle("Voice language")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
            }
        }
    }

    private func row(_ tag: String, title: String? = nil, subtitle: String? = nil) -> some View {
        let en = Languages.englishName(tag)
        let nat = tag.isEmpty ? (title ?? en) : Languages.nativeName(tag)
        let sub = subtitle ?? ((nat.caseInsensitiveCompare(en) == .orderedSame ? "" : en + " · ") + tag)
        let selected = settings.voiceLanguage == tag
        return Button {
            settings.chooseLanguage(tag)
            onChosen(tag)
            dismiss()
        } label: {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(nat).jot(16.5, bold: true).foregroundColor(selected ? Theme.accent : Theme.text)
                    Text(sub).jot(13.5).foregroundColor(Theme.dim)
                }
                Spacer()
                if selected { Image(systemName: "checkmark").foregroundColor(Theme.accent) }
            }
        }
    }
}
