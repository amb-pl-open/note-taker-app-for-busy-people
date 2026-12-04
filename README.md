<p align="center">
  <img src="docs/banner.png" alt="Jot Notes — a readable notepad for Android and iOS" width="100%">
</p>

<p align="center">
  <a href="https://github.com/amb-pl-open/note-taker-app-for-busy-people/actions/workflows/build.yml"><img alt="Build" src="https://github.com/amb-pl-open/note-taker-app-for-busy-people/actions/workflows/build.yml/badge.svg"></a>
  <a href="https://github.com/amb-pl-open/note-taker-app-for-busy-people/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/amb-pl-open/note-taker-app-for-busy-people?color=2F6F5E"></a>
  <img alt="Android 6.0+" src="https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="iOS 16+" src="https://img.shields.io/badge/iOS-16%2B-000000?logo=apple&logoColor=white">
  <a href="LICENSE"><img alt="MIT licence" src="https://img.shields.io/badge/licence-MIT-blue"></a>
  <img alt="No tracking" src="https://img.shields.io/badge/tracking-none-2F6F5E">
</p>

<p align="center">
  <b>Jot down timestamped notes, speak them in almost any language, and share each note in the format that suits it.</b><br>
  Easy to read and dependency-free, with no account and no tracking.
</p>

<p align="center">
  <a href="https://github.com/amb-pl-open/note-taker-app-for-busy-people/releases/latest"><b>⬇ Download for Android</b></a> ·
  <a href="#ios">Build for iOS</a> ·
  <a href="#features">Features</a> ·
  <a href="CHANGELOG.md">What's new</a>
</p>

---

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/01-notes.png" width="220"><br><sub><b>Timestamped notes</b><br>five types, search, filters, pins</sub></td>
    <td align="center"><img src="docs/screenshots/02-voice-to-text.png" width="220"><br><sub><b>Voice → text</b><br>live transcript, keeps listening</sub></td>
    <td align="center"><img src="docs/screenshots/03-languages.png" width="220"><br><sub><b>Any language</b><br>phone default or 100+ others</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/04-checklist.png" width="220"><br><sub><b>Checklists</b><br>Enter adds the next item</sub></td>
    <td align="center"><img src="docs/screenshots/05-share-by-type.png" width="220"><br><sub><b>Share by type</b><br>message, file, Markdown, link</sub></td>
    <td align="center"><img src="docs/screenshots/06-dark-mode.png" width="220"><br><sub><b>Dark mode</b><br>follows your phone</sub></td>
  </tr>
</table>

<sub>These images are rendered from the app's real design (fonts, colours, icons, spacing), not captured on a device. See <a href="docs/screenshots/render">docs/screenshots/render</a>. Real-device screenshots are welcome.</sub>

## Features

### 🕒 Jot it, with the time
- Type in the bottom bar and tap send. The note is saved with the time you wrote it.
- A clock button inserts a timestamp like `[4 Dec 2026, 6:12 PM]`, which is handy for site logs and call notes.
- Cards show *Today, 9:12 AM*, *Yesterday…*. You can sort by when notes were created or last edited.

### 🗂 Five note types
| Type | What it's for | Editor |
|---|---|---|
| **Note** | Ideas, meeting notes | Plain writing |
| **Checklist** | To-dos, shopping, site visits | Tick items, *n of m done*; Enter adds the next item |
| **Link** | Pages to remember | URL + your notes, open in browser |
| **Code** | Commands, snippets | JetBrains Mono, no autocorrect |
| **Voice** | Notes you speak | Dictated text you can edit |

### 🎙 Voice-to-text in your language
- Tap the mic and talk. Words appear as you speak, pauses are fine, and each phrase becomes a sentence.
- **Defaults to your phone's language.** You can pick any language your phone's speech service supports from a searchable list, which shows native names (తెలుగు, हिन्दी, العربية, 日本語…) and keeps recent picks at the top.
- **Switch language mid-dictation**, for example an English sentence followed by a Telugu one.
- Punctuation suits the script: `.` for Latin scripts, `।` for Hindi/Marathi/Bengali, `。` for Chinese/Japanese, and no spaces where the script doesn't use them.
- In a checklist, each spoken phrase becomes its own item.

### 📤 Sharing that fits the note
Uses your phone's normal share sheet (WhatsApp, Mail, Slack, Drive, Telegram…). You choose whether to include the timestamp.

| Note type | Share options |
|---|---|
| Note / Voice | message · `.txt` file · copy |
| Checklist | ☐/☑ list · only unchecked items · Markdown `.md` checklist (Notion, Obsidian, GitHub) · copy |
| Link | bare URL (rich previews) · link + notes · open in browser · copy |
| Code | wrapped in ``` (monospace in WhatsApp/Slack/Telegram/Discord) · `.txt` file keeping indentation · copy |

### 👓 Made to be read
- **[Atkinson Hyperlegible](https://brailleinstitute.org/freefont)**, designed by the Braille Institute so characters like `0/O` and `1/l/I` are easy to tell apart.
- Four text sizes, generous line spacing, and high-contrast light and dark themes.
- Large touch targets and screen-reader labels on every icon.

### 🔒 Private by design
No account, analytics or ads. Notes never leave your phone unless you share them. See [PRIVACY.md](PRIVACY.md).

## Install

### Android
1. Download the APK from **[Releases](https://github.com/amb-pl-open/note-taker-app-for-busy-people/releases/latest)**.
2. Open it on your phone and allow *Install unknown apps* if asked.

Requires Android 6.0 or later. Voice-to-text uses the Google speech service. Download an offline language in the Google app if you want it to work without internet.

### iOS
iOS builds need to be signed with an Apple ID:
- **With a Mac:** `brew install xcodegen && cd ios && xcodegen generate && open JotNotes.xcodeproj`. Set your Team under *Signing & Capabilities*, then run it on your iPhone.
- **Without a Mac:** download `JotNotes-unsigned.ipa` from Releases and sideload it with [AltStore](https://altstore.io) or [Sideloadly](https://sideloadly.io) using your Apple ID.

Requires iOS 16 or later.

## Build from source

```bash
# Android: no Gradle or Android Studio needed (Ubuntu/Debian)
sudo apt install aapt apksigner dalvik-exchange zipalign android-sdk-platform-23 openjdk-17-jdk-headless
./android/build.sh                     # -> android/build/JotNotes.apk

# iOS: macOS + Xcode 15+
brew install xcodegen
cd ios && xcodegen generate && open JotNotes.xcodeproj
```

## Project layout

```
android/   Native Java app (platform SDK only) + build.sh
ios/       SwiftUI app + project.yml (XcodeGen)
docs/      Banner, screenshots and the scripts that render them
.github/   CI (Android + iOS builds), issue and PR templates
```

More detail is in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Roadmap
- [ ] iOS share extension ("Share → Jot Notes")
- [ ] Export / import all notes (Markdown zip)
- [ ] Home-screen widget for quick jot
- [ ] Optional: keep the audio alongside voice notes
- [ ] F-Droid / App Store listings

Ideas are welcome. Please [open an issue](https://github.com/amb-pl-open/note-taker-app-for-busy-people/issues/new/choose).

## Contributing
PRs are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md). Report security issues privately (see [SECURITY.md](SECURITY.md)).

## Credits & licence
- Code: **MIT** © 2026 AMBIATOR Private Limited. See [LICENSE](LICENSE).
- Fonts: [Atkinson Hyperlegible](https://brailleinstitute.org/freefont) (Braille Institute) and [JetBrains Mono](https://www.jetbrains.com/lp/mono/), both under the SIL Open Font License 1.1.
- Icons: Material Icons (Apache 2.0) on Android, SF Symbols on iOS.

<p align="center"><sub>Made by <a href="https://www.linkedin.com/company/ambiator-private-limited">Ambiator</a> in Hyderabad 🇮🇳</sub></p>
