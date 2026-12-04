# Architecture

Both apps share the same design: five note types, the same share formats, the same voice rules and the same colours and fonts. Each is built with only its platform's own frameworks.

## Android (`android/src/com/jot/notes`)

| File | Role |
|---|---|
| `MainActivity` | Note list, search, type filters, quick-jot bar (mic ↔ send), reading settings, "Share → Jot" intake |
| `EditorActivity` | Editors per type, timestamp insert, pin, delete, dictation at the cursor |
| `NoteDb` | SQLite (`notes` table). Checklist items are stored as `[ ] text` / `[x] text` lines |
| `ShareHelper` | Type-aware share options and text builders |
| `NoteFileProvider` | Minimal read-only `ContentProvider` for shared `.txt` / `.md` files |
| `Dictation` | Continuous `SpeechRecognizer`, restarted after each phrase, with error recovery |
| `VoiceUi` | Listening sheet, mic permission flow, phrase joining and punctuation |
| `Languages` | Supported-language query (`ACTION_GET_LANGUAGE_DETAILS`), built-in fallback list, picker |
| `Fonts`, `Ui`, `TimeFmt` | Typefaces and size, drawing helpers, date formats |

The UI is built in code (no XML layouts) and compiled against the API 23 `android.jar` with `aapt` → `javac` → `dx` → `apksigner`, so the build needs no Gradle.
`minSdk 23`, `targetSdk 34`.

## iOS (`ios/JotNotes`)

| File | Role |
|---|---|
| `JotNotesApp` | Entry point; injects `NoteStore` and `AppSettings` |
| `NoteListView` | List, search, filters, quick-jot bar, context menus |
| `NoteEditorView` | Editors per type, timestamp, pin, share, delete, dictation |
| `NoteStore` | Codable JSON file in Application Support (file protection on) |
| `Dictation.swift` | `SFSpeechRecognizer` + `AVAudioEngine`, phrase segmentation after 1.5 s of silence, `VoiceSheet`, `LanguagePicker` |
| `ShareOptions` | Type-aware options → `UIActivityViewController` (with email subject) |
| `TextTools` | Time formats, phrase joining (same rules as Android), share text builders |
| `Theme`, `AppSettings`, `SettingsView` | Colours, fonts and preferences |

The project is generated from `project.yml` with XcodeGen. iOS 16+.

## Voice: phrase → text rules
1. Each finished phrase is trimmed and its first letter capitalised (where the script has case).
2. Phrases are joined with the language's sentence end (`.` `।` `。` `۔`, or none for Thai/Lao/Khmer/Burmese) and a space, except Chinese and Japanese, which take no space.
3. A sentence end is added only when the previous text ends in a letter, digit or combining vowel sign. Existing punctuation is respected.
