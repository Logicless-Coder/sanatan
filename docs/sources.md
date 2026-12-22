# Scripture sources for Sanatan

Research notes for the reader app's texts. Checked on 18 Dec 2026. Anything marked **(unverified)** is from memory or a search snippet and still needs checking against the source.

## Licensing in short

- The Sanskrit originals are ancient and in the public domain everywhere.
- Wikisource transcriptions are offered under CC BY-SA 4.0. If the app bundles them, credit "Wikisource contributors" with a link, and keep the data files under CC BY-SA.
- A translation is only free if the translator's work is out of copyright. In India that is 60 years after the year of the translator's death. In the US it is anything published before 1931. Many popular modern translations (Gita Press, Swami Tejomayananda, Swami Ramsukhdas, Prabhupada and others) are still under copyright, even where they show up in free datasets online.

## Bhagavad Gita (done)

| | Source | Licence | State |
|---|---|---|---|
| Sanskrit | [sa.wikisource: भगवद्गीता](https://sa.wikisource.org/wiki/भगवद्गीता), 18 chapter pages | PD text, CC BY-SA transcription | Complete: 700 verses, numbering checked as 1..n in every chapter |
| English | [Annie Besant, *The Bhagavad-Gita*, 4th ed. 1922](https://en.wikisource.org/wiki/Bhagavad-Gita_(Besant_4th)), proofread scans on en.wikisource | Public domain (Besant died 1933) | Complete: all 700 verses matched |
| Hindi | none found yet | | `hi` is null |

Notes:
- The Wikisource chapter pages also carry Sanskrit commentaries (Shankara, Ramanuja, Madhusudana and others). These are not used for now, but could become an optional "commentary" layer later.
- Besant is close to literal but archaic ("thou", "hath") and has diacritics like â, î. Chapter 11, verses 15 to 50, is rendered as blank verse.
- Besant numbers chapter 13 with 35 verses: Arjuna's opening question is 13.1. Wikisource follows the common 700-verse numbering without it, so Besant 13.n+1 is mapped to 13.n and that question is left out.
- Wikisource omits the speaker line before 5.2 and 15.1 (श्रीभगवानुवाच). Added from Besant's Sanskrit text.
- The Sanskrit was collated against two other editions: the Mahabharata's Bhishma Parva 25–42 on sa.wikisource, and the Sanskrit printed in Besant's book. It was also checked against the metre. Misprints in 1.22, 2.6, 5.5, 5.8, 16.19 and 18.51 were corrected; the exact changes are in `tools/gita/corrections.py`. Differences that are real variant readings were left as Wikisource has them.
- Other English options: K. T. Telang 1882 (*Sacred Books of the East* vol. 8, PD, on en.wikisource), Edwin Arnold 1885 (PD, on en.wikisource, but a poem, not literal).
- Hindi options:
  - Jayadayal Goyandka's Gita Press translation. Goyandka died in 1965 **(unverified)**, which would make it public domain in India from 2026 but not in the US. No clean digital text found; scans would need OCR.
  - Gandhi's *Anasakti Yoga*. Gandhi died in 1948, so his text is PD, but the Hindi version is a translation whose translator's rights are unclear, and it is interpretive rather than literal.
  - [vedicscriptures/bhagavad-gita-data](https://github.com/vedicscriptures/bhagavad-gita-data) has Hindi, but it is copied from copyrighted translations (Tejomayananda, Ramsukhdas), so its GPL label doesn't make it safe to use.

## Upanishads (five done)

| Text | Sanskrit | English | Verses |
|---|---|---|---|
| Isha | [ईशोपनिषत्](https://sa.wikisource.org/wiki/ईशोपनिषत्) | Max Müller, *SBE* 1, 1879 | 18 |
| Kena | [केनोपनिषद्](https://sa.wikisource.org/wiki/केनोपनिषद्) | Max Müller, *SBE* 1, 1879 | 35 |
| Katha | [कठोपनिषद्](https://sa.wikisource.org/wiki/कठोपनिषद्) | Max Müller, *SBE* 15, 1884 | 120 |
| Mundaka | [मुण्डकोपनिषद्](https://sa.wikisource.org/wiki/मुण्डकोपनिषद्) | Max Müller, *SBE* 15, 1884 | 64 |
| Mandukya | [माण्डुक्योपनिषत्](https://sa.wikisource.org/wiki/माण्डुक्योपनिषत्) | none; Müller did not translate it | 12 |

- Müller died in 1900, so the translations are in the public domain. They were read from the proofread scans on en.wikisource.
- **Not yet collated.** Obvious misprints in the transcriptions were corrected, and every change is in the `FIXES` table in `tools/upanishads/build.py`, but these texts have not been compared with a second edition the way the Gita has.
- Müller's edition marks some Sanskrit sounds with italics (*k* for ch, *g* for j). They are spelled out as ch and j.

## Other scriptures on Sanskrit Wikisource (first survey)

| Text | Wikisource page | Structure | Notes |
|---|---|---|---|
| Rigveda | [ऋग्वेदः](https://sa.wikisource.org/wiki/ऋग्वेदः) | 10 mandalas, 1,017 suktas + 11 khila | Index complete. English: R. T. H. Griffith 1896, PD **(unverified on en.wikisource)** |
| Samaveda | [सामवेदः](https://sa.wikisource.org/wiki/सामवेदः) | 3 shakhas; Samhita in 5 parts with Sayana's commentary | Several parts are marked अपरिष्कृतम् (unproofread) |
| Yajurveda | [शुक्लयजुर्वेदः](https://sa.wikisource.org/wiki/शुक्लयजुर्वेदः), [कृष्णयजुर्वेदः](https://sa.wikisource.org/wiki/कृष्णयजुर्वेदः) | Shukla page is large; Krishna page is small | Needs a closer look |
| Atharvaveda | [अथर्ववेदः](https://sa.wikisource.org/wiki/अथर्ववेदः) | Shaunaka shakha, 20 kandas | English: Whitney 1905 / Griffith 1895, PD **(unverified)** |
| Other Upanishads | [उपनिषदः](https://sa.wikisource.org/wiki/उपनिषदः) (index), e.g. ईशोपनिषत्, कठोपनिषद्, छान्दोग्योपनिषत् | One page per Upanishad | English for the Chandogya, Aitareya, Kaushitaki, Taittiriya, Brihadaranyaka, Shvetashvatara, Prashna and Maitri is in Max Müller, *SBE* 1 & 15, PD |
| Ramayana (Valmiki) | [वाल्मीकिरामायणम्](https://sa.wikisource.org/wiki/वाल्मीकिरामायणम्) | 7 kandas → sargas | English: Griffith 1870–74 (verse), PD **(unverified)** |
| Mahabharata | [महाभारतम्](https://sa.wikisource.org/wiki/महाभारतम्) | 18 parvas with adhyaya counts (e.g. Adi 260) | Very large. English: K. M. Ganguli 1883–96, PD **(unverified)** |
| Puranas | [पुराणम्](https://sa.wikisource.org/wiki/पुराणम्) lists all 18 | Per-purana pages | Bhagavata: [श्रीमद्भागवतपुराणम्](https://sa.wikisource.org/wiki/श्रीमद्भागवतपुराणम्), 12 skandhas. Vishnu Purana English: H. H. Wilson 1840, PD **(unverified)** |
| Adhyatma Ramayana | [अध्यात्मरामायणम्](https://sa.wikisource.org/wiki/अध्यात्मरामायणम्) | Single large page | |
| Manusmriti | [मनुस्मृतिः](https://sa.wikisource.org/wiki/मनुस्मृतिः) | 12 adhyayas | English: Bühler, *SBE* 25, PD **(unverified)** |

Not found under the obvious titles: Brahma Sutras, Yoga Sutras, Devi Mahatmyam, Harivamsha. They may be there under other names.

Literal Hindi translations that are free to use are the main gap for every text.

## Data format

One JSON file per scripture, bundled in the app (`data/<id>.json`):

```json
{
  "id": "bhagavad-gita",
  "title": "श्रीमद्भगवद्गीता",
  "titleEn": "Bhagavad Gita",
  "source": "<Sanskrit source URL>",
  "license": "<licence note>",
  "translationSource": { "en": "<url or null>", "hi": "<url or null>" },
  "notes": ["<editorial notes>"],
  "chapters": [
    {
      "number": 1,
      "title": "अर्जुनविषादयोगः",
      "titleEn": "Arjuna's Despondency",
      "colophon": "ॐ तत्सदिति ... प्रथमोऽध्यायः ॥ १ ॥",
      "verses": [
        { "id": "1.1", "speaker": "धृतराष्ट्र उवाच",
          "sa": "धर्मक्षेत्रे कुरुक्षेत्रे समवेता युयुत्सवः ।\nमामकाः पाण्डवाश्चैव किमकुर्वत संजय",
          "en": "On the holy plain, ...", "hi": null }
      ]
    }
  ]
}
```

- `sa` keeps the half-verse (or pada) line breaks as `\n`, with no closing ॥ or verse number. The app draws the number.
- `speaker` is set only where the text names a speaker. `speakerLine` (default 0) is the line it stands above, for the two Gita verses where the speaker changes halfway.
- `category` groups texts in the library, `order` sorts them and `cover` is the colour of the cover.
- A chapter may have an `invocation` (the peace prayer before an Upanishad) and a `colophon`.
- For texts with deeper nesting (Rigveda mandala → sukta → rik, Mahabharata parva → adhyaya → shloka), keep `chapters` as the leaf grouping and add an optional `parts` level above it, with `id`s like `"1.32.5"`.

## Rebuilding the files

The scripts are in `tools/gita/`. They download the raw wikitext from sa.wikisource and the Besant proofread pages from en.wikisource, then merge them; `corrections.py` runs last. The Upanishads have their own `fetch.py` and `build.py` in `tools/upanishads/`. Go slowly: the Wikimedia API rate-limits quickly.
