# Jot Notes — Android notepad

Native Android app (Java, no third-party libraries). Android 6.0+.

## Build
Needs: JDK, `aapt`, `dalvik-exchange` (dx), `zipalign`, `apksigner`, and API-23 `android.jar`
(on Ubuntu: `apt install aapt apksigner dalvik-exchange zipalign android-sdk-platform-23`).

    ./build.sh          # -> build/JotNotes.apk

`jot-release.jks` is the signing key (created on first build if missing; default password `jotnotes`, override with `KS_PASS`). It is git-ignored.
signed with the same key to install as an update without losing notes.

## Structure
- `MainActivity` — note list, search, type filters, quick-jot bar, reading settings
- `EditorActivity` — editors for Note / Checklist / Link / Code, timestamp insert, pin, delete
- `ShareHelper` — share options per note type (text, file, markdown, code fences, link)
- `NoteFileProvider` — serves shared .txt/.md files to other apps
- `Dictation` + `VoiceUi` — continuous speech-to-text (Android SpeechRecognizer) and the listening sheet
- `NoteDb` — SQLite storage
- Fonts: Atkinson Hyperlegible (reading), JetBrains Mono (code) — both SIL Open Font License
