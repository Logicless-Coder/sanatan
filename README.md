# Sanatan

An Android app for reading Hindu scriptures in the original Sanskrit.

The first text is the **Bhagavad Gita** (all 18 chapters, 700 verses). The Sanskrit comes from
[Sanskrit Wikisource](https://sa.wikisource.org/wiki/भगवद्गीता) and the English from Annie Besant's
1922 translation (public domain, via English Wikisource). Hindi is not bundled yet.

## Features

- Library of texts with reading progress and a "Continue reading" card
- Three reading modes: one long scroll, book-style page swiping, and one verse at a time
- English and Hindi translations that can be turned on and off from the reader's top bar
  (a toggle only appears when the text has that translation)
- Chapter list with verse shortcuts
- Reading position saved automatically for each text
- Reader settings: Light, Sepia, Dark and Black themes; four Devanagari fonts (Noto Serif,
  Tiro Devanagari Sanskrit, Noto Sans, Martel); font size, line height, letter spacing and text width
- Works fully offline

## Adding a text

Drop a JSON file into the top-level `data/` folder; the build copies every `data/*.json` into the app. Shape:

```json
{
  "id": "bhagavad-gita", "title": "श्रीमद्भगवद्गीता", "titleEn": "Bhagavad Gita",
  "source": "...", "license": "...", "translationSource": {"en": "...", "hi": null},
  "chapters": [
    {"number": 1, "title": "अर्जुनविषादयोगः", "titleEn": "...", "colophon": "...",
     "verses": [{"id": "1.1", "speaker": "धृतराष्ट्र उवाच", "sa": "line 1\nline 2", "en": "...", "hi": null}]}
  ]
}
```

The app adds the verse mark (॥ १ ॥) itself when `sa` does not end with one.

## Building

Needs JDK 17+ and the Android SDK (platform 36).

```sh
./gradlew testDebugUnitTest   # checks every bundled text parses
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

A shareable release build is signed with a key kept outside the repo. Set `SANATAN_KEYSTORE`,
`SANATAN_KEYSTORE_PASSWORD`, `SANATAN_KEY_ALIAS` and `SANATAN_KEY_PASSWORD`, then run
`./gradlew assembleRelease`. Without them the release build falls back to the debug key.

## Fonts

Noto Serif Devanagari, Noto Sans Devanagari, Tiro Devanagari Sanskrit and Martel are bundled under the
SIL Open Font License 1.1.
