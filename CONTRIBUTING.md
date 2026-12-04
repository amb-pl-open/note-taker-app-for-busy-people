# Contributing to Jot Notes

Thanks for helping! Jot Notes aims to stay **small, readable and dependency-free**.

## Ground rules
- **Readability first.** New UI must keep Atkinson Hyperlegible, generous line spacing and good contrast in both light and dark themes.
- **Feature parity.** A user-facing change should land on Android and iOS, or the PR should say which platform follow-up is needed.
- **No new dependencies** without discussion. Android uses only the platform SDK; iOS uses only Apple frameworks.
- **Privacy.** No analytics, accounts or network calls beyond the phone's own speech service.

## Building

**Android** (Ubuntu/Debian, no Gradle):
```bash
sudo apt install aapt apksigner dalvik-exchange zipalign android-sdk-platform-23 openjdk-17-jdk-headless
./android/build.sh
```
Code targets the API 23 `android.jar`. Use newer APIs only behind `Build.VERSION.SDK_INT` checks, by constant value.

**iOS** (macOS + Xcode 15+):
```bash
brew install xcodegen && cd ios && xcodegen generate && open JotNotes.xcodeproj
```
Don't commit the generated `.xcodeproj`. Edit `ios/project.yml` instead.

## Pull requests
1. Fork, then branch from `main` (`feature/short-name` or `fix/short-name`).
2. Keep PRs focused. Update `CHANGELOG.md` under an *Unreleased* heading.
3. Add screenshots for UI changes (light and dark).
4. CI must be green: Android build and iOS compile.

## Good first issues
- Real-device screenshots to replace the rendered previews in `docs/screenshots/`
- Share extension on iOS ("Share → Jot Notes" like Android)
- Export/import all notes as a Markdown zip
- Home-screen widget for quick jot

## Code of conduct
By taking part you agree to our [Code of Conduct](CODE_OF_CONDUCT.md).
