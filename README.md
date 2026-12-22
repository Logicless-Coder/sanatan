# Sanatan

An Android app for reading Hindu scriptures in the original Sanskrit.

| Text | Verses | English |
|---|---|---|
| Bhagavad Gita | 700 | Annie Besant, 1922 |
| Isha, Kena, Katha and Mundaka Upanishads | 18, 35, 120, 64 | Max Müller, *Sacred Books of the East* 1 and 15 |
| Mandukya Upanishad | 12 | none (Müller did not translate it) |

The Sanskrit comes from [Sanskrit Wikisource](https://sa.wikisource.org/). All translations are in the public
domain. There is no Hindi yet, because no literal Hindi translation that is free to use has been found. Every source, and every
correction made to it, is recorded in [docs/sources.md](docs/sources.md).

## Features

- Verses set by their metre: a half-verse per line when it fits, otherwise broken at the quarter
- Three ways to read: one long scroll, book pages, and one verse at a time
- English, and Roman letters (IAST) made from the Sanskrit, each turned on from the reader
- In landscape the translation sits beside the Sanskrit
- The place in each text is saved, and stays put when the text size, mode or orientation changes
- Bookmarks, copy and share: press and hold a verse
- Five themes, four Devanagari fonts, size, line height, word spacing, text width and alignment
- Works fully offline and asks for no permissions

## Adding a text

Drop a JSON file into the top-level `data/` folder; the build copies every `data/*.json` into the app. Shape:

```json
{
  "id": "bhagavad-gita", "title": "श्रीमद्भगवद्गीता", "titleEn": "Bhagavad Gita",
  "category": "From the Mahabharata", "cover": "...", "order": 1,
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
