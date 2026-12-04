# Changelog

All notable changes to Jot Notes. Format based on [Keep a Changelog](https://keepachangelog.com/), versions follow [SemVer](https://semver.org/).

## [1.2.0] — 2026-12-04
### Added
- **International voice-to-text.** Defaults to the phone's language. Any language the phone's speech service supports can be chosen from a searchable list (native and English names, recent picks first).
- Switch voice language mid-dictation from the listening screen.
- Script-aware punctuation when joining spoken phrases (`.` `।` `。` `۔`, no spaces for Chinese/Japanese).
- **iOS app** (SwiftUI, iOS 16+) with the same features as Android.
- CI: Android APK build on Ubuntu, iOS compile and unsigned `.ipa` on macOS.

### Fixed
- Hindi and other Indic text ending in a vowel sign now gets a sentence end (`।`) between phrases.

## [1.1.0] — 2026-12-04
### Added
- **Voice notes**: speak and your words are typed out, with a live transcript and continuous listening through pauses.
- Mic in the note editor: dictate into any field; in checklists each phrase becomes an item.
- New **Voice** note type with its own filter and colour.

## [1.0.0] — 2026-11-29
### Added
- Timestamped notes with four types: Note, Checklist, Link, Code.
- Quick-jot bar, search, type filters, pin to top.
- Type-aware sharing: message, `.txt`, Markdown checklist, code fences, bare link; optional timestamp.
- Atkinson Hyperlegible reading font, four text sizes, light and dark themes.
- "Share → Jot Notes" from other apps creates a note (URLs become Link notes).
