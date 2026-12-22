package org.sanatan.reader.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** One scripture, stored as a JSON file in assets/texts/. */
@Serializable
data class Scripture(
    val id: String,
    val title: String,
    val titleEn: String,
    /** Shelf the text sits on in the library, e.g. "Upanishads". */
    val category: String = "Scriptures",
    /** Cover colour as #RRGGBB. White text is drawn on it. */
    val cover: String? = null,
    /** Place in the library, lowest first. */
    val order: Int = 100,
    val source: String? = null,
    val license: String? = null,
    /** Either a plain string or {"en": url, "hi": url}. */
    val translationSource: JsonElement? = null,
    val notes: List<String> = emptyList(),
    val chapters: List<Chapter>,
)

@Serializable
data class Chapter(
    val number: Int,
    val title: String,
    val titleEn: String? = null,
    /** Opening prayer recited before the text (शान्तिपाठ). */
    val invocation: String? = null,
    /** Closing line of the chapter (the traditional "ॐ तत्सदिति ..." colophon). */
    val colophon: String? = null,
    val verses: List<Verse>,
)

@Serializable
data class Verse(
    val id: String,
    val speaker: String? = null,
    /** Line of [sa] the speaker starts on. 0 unless the narrator speaks first (Gita 1.21, 1.28). */
    val speakerLine: Int = 0,
    val sa: String,
    val en: String? = null,
    val hi: String? = null,
)

/** Light-weight entry for the library list. */
data class ScriptureSummary(
    val id: String,
    val assetPath: String,
    val title: String,
    val titleEn: String,
    val category: String,
    val cover: String?,
    val order: Int,
    val chapterCount: Int,
    val verseCount: Int,
)

/** A verse placed in reading order with its chapter. Index = position across the whole text. */
data class FlatVerse(
    val index: Int,
    val chapterIndex: Int,
    val chapter: Chapter,
    val verse: Verse,
    val firstInChapter: Boolean,
    val lastInChapter: Boolean,
) {
    /** The verse's number within its chapter, in Devanagari digits. */
    val number: String get() = devanagariDigits(verse.id.substringAfterLast('.'))

    /** Sanskrit text ending with the traditional verse mark, e.g. "॥ ४७ ॥". */
    val saMarked: String get() = "${verse.sa.trim()} ॥ $number ॥"
}

/** Links to where the translations came from, as (language, url). */
fun Scripture.translationLinks(): List<Pair<String, String>> = when (val t = translationSource) {
    is JsonPrimitive -> listOfNotNull(t.contentOrNull?.let { "Translation" to it })
    is JsonObject -> t.mapNotNull { (k, v) ->
        (v as? JsonPrimitive)?.contentOrNull?.let { (when (k) { "hi" -> "Hindi"; "en" -> "English"; else -> k }) to it }
    }
    else -> emptyList()
}

fun Scripture.flatten(): List<FlatVerse> {
    val out = ArrayList<FlatVerse>()
    chapters.forEachIndexed { ci, ch ->
        ch.verses.forEachIndexed { vi, v ->
            out += FlatVerse(out.size, ci, ch, v, vi == 0, vi == ch.verses.lastIndex)
        }
    }
    return out
}

/** Plain text of a verse for copying and sharing. */
fun FlatVerse.shareText(s: Scripture, english: Boolean): String = buildString {
    append(saMarked)
    if (english && verse.en != null) append("\n\n").append(verse.en)
    append("\n\n").append(s.titleEn).append(' ').append(verse.id)
}
