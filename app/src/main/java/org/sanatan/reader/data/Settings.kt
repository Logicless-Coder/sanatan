package org.sanatan.reader.data

enum class ReaderTheme(val label: String) { Light("Light"), Sepia("Sepia"), Dark("Dark"), Black("Black") }

enum class ReaderFont(val label: String) {
    NotoSerif("Noto Serif"),
    TiroSanskrit("Tiro Sanskrit"),
    NotoSans("Noto Sans"),
    Martel("Martel"),
}

enum class ReadingMode(val label: String) { Scroll("Scroll"), Pages("Pages"), Verse("Verse") }

data class ReaderSettings(
    val theme: ReaderTheme = ReaderTheme.Sepia,
    val font: ReaderFont = ReaderFont.NotoSerif,
    val fontSize: Float = 22f,          // sp, Sanskrit text
    val letterSpacing: Float = 0f,      // em
    val lineHeight: Float = 1.7f,       // multiple of font size
    val textWidth: Float = 0.92f,       // fraction of screen width
    val mode: ReadingMode = ReadingMode.Scroll,
    val showEnglish: Boolean = false,
    val showHindi: Boolean = false,
    val showVerseNumbers: Boolean = true,
)

/** Where the reader stopped in one scripture. */
data class Progress(val verseIndex: Int, val totalVerses: Int, val verseId: String, val updatedAt: Long)
