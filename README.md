# Jot Notes

A fast, readable notepad for **Android** and **iOS**: jot timestamped notes, dictate them by voice in almost any language, and share each kind of note in the format that suits it.

Built by [Ambiator](https://www.linkedin.com/company/ambiator-private-limited) as an open productivity tool.

## Features

- **Timestamped jotting.** Type in the bottom bar and tap send. The note is saved with the time you wrote it. A clock button inserts `[29 Nov 2026, 6:12 PM]` stamps for running logs.
- **Five note types:** Note, Checklist, Link, Code (monospace) and Voice. Each has its own editor and colour, and you can filter by type.
- **Voice-to-text.** Tap the mic and speak. Text appears live, pauses are fine, and each phrase becomes a sentence.
  - Defaults to the **phone's language**. Any language the phone's speech service supports can be picked (100+ on most phones), searchable by native or English name.
  - You can switch language mid-dictation.
  - Punctuation suits the script: `.` for Latin scripts, `।` for Hindi/Marathi/Bengali, `。` for Chinese/Japanese, no spaces where the script doesn't use them.
  - In checklists, each spoken phrase becomes its own item.
- **Type-aware sharing** through the normal share sheet (WhatsApp, Mail, Slack, Drive…):
  - Note / Voice: as a message, a `.txt` file, or copied
  - Checklist: as a ☐/☑ list, only the unchecked items, or a Markdown `.md` checklist
  - Link: the bare URL (for rich previews), the link with your notes, or open in browser
  - Code: wrapped in ``` so it shows in monospace in chat apps, or as a `.txt` file that keeps indentation
  - You choose whether to include the timestamp.
- **Easy to read.** Uses [Atkinson Hyperlegible](https://brailleinstitute.org/freefont) (designed by the Braille Institute), four text sizes, generous line spacing, and light/dark themes.
- **Private.** Notes stay on the device. There's no account and no tracking. Speech is handled by the phone's own speech service.

## Android (`android/`)

Native Java, no third-party libraries, Android 6.0+. Builds **without Gradle or Android Studio**:

```bash
sudo apt install aapt apksigner dalvik-exchange zipalign android-sdk-platform-23 openjdk-17-jdk-headless
./android/build.sh        # -> android/build/JotNotes.apk
```

`build.sh` creates a signing key (`android/jot-release.jks`) if none exists. Keep that key safe: updates must be signed with the same key to install over an existing copy.

Download a ready APK from [Releases](../../releases).

## iOS (`ios/`)

SwiftUI, iOS 16+, iPhone and iPad. Uses Apple's Speech framework for dictation.

```bash
brew install xcodegen
cd ios && xcodegen generate && open JotNotes.xcodeproj
```

Set your Team under *Signing & Capabilities*, change the bundle ID if needed (`com.ambiator.jotnotes`), and run it on your iPhone.
CI also builds an **unsigned `.ipa`** (Actions → artifacts) that can be sideloaded with AltStore or Sideloadly.

On iOS, dictated text and timestamps are added at the end of the field you're in. Android inserts them at the cursor.

## CI

`.github/workflows/build.yml` builds the Android APK on Ubuntu and compiles the iOS app on macOS for every push.
Optional secrets `ANDROID_KEYSTORE_B64` / `ANDROID_KEYSTORE_PASS` let CI sign with the release key.

## Licence

MIT. See [LICENSE](LICENSE). Fonts are under the SIL Open Font License 1.1.
