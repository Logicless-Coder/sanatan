package org.sanatan.reader.data

// Names of the entries below are saved on the phone. Add entries, but don't rename them.

enum class ReaderTheme(val label: String) { Light("Day"), Sepia("Sepia"), Nila("Indigo"), Dark("Dusk"), Black("Black") }

enum class ReaderFont(val label: String) {
    TiroSanskrit("Tiro Sanskrit"),
    NotoSerif("Noto Serif"),
    NotoSans("Noto Sans"),
    Martel("Martel"),
}

enum class ReadingMode(val label: String) { Scroll("Scroll"), Pages("Pages"), Verse("Verse") }

data class ReaderSettings(
    val theme: ReaderTheme = ReaderTheme.Light,
    val font: ReaderFont = ReaderFont.TiroSanskrit,
    val fontSize: Float = 21f,          // sp, Sanskrit text
    val letterSpacing: Float = 0f,      // em
    val lineHeight: Float = 1.7f,       // multiple of font size
    val textWidth: Float = 1f,       // fraction of screen width
    val centered: Boolean = false,
    val mode: ReadingMode = ReadingMode.Scroll,
    val showRoman: Boolean = false,
    val showEnglish: Boolean = false,
    val showHindi: Boolean = false,
    val showVerseNumbers: Boolean = true,
    val keepScreenOn: Boolean = false,
)

/** Where the reader stopped in one scripture. */
data class Progress(val verseIndex: Int, val totalVerses: Int, val verseId: String, val updatedAt: Long) {
    val fraction: Float get() = if (totalVerses > 1) verseIndex / (totalVerses - 1f) else 0f
}
