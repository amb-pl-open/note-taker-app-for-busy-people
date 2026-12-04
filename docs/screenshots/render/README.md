# Regenerating the UI previews

The images in `docs/screenshots/` are rendered from the app's real design values: colours, Atkinson Hyperlegible and JetBrains Mono fonts, the same vector icons, and the same spacing. They are not device captures. Real phone screenshots are welcome in a PR.

```bash
# needs Google Chrome/Chromium, plus fonts/ next to the script:
#   reading_regular.ttf, reading_bold.ttf, mono_regular.ttf (from android/assets/fonts)
#   telugu.woff2, telugu-b.woff2, deva.woff2, deva-b.woff2 (Noto Sans Telugu / Devanagari)
python3 render_screens.py          # -> out/*.png (1030×2230)
google-chrome --headless=new --window-size=1280,640 --screenshot=social-preview.png banner.html
```
