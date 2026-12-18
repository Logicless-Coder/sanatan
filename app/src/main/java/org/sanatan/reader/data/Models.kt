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
    val source: String? = null,
    val license: String? = null,
    /** Either a plain string or {"en": url, "hi": url}. */
    val translationSource: JsonElement? = null,
    val note: String? = null,
    val notes: List<String> = emptyList(),
    val chapters: List<Chapter>,
)

@Serializable
data class Chapter(
    val number: Int,
    val title: String,
    val titleEn: String? = null,
    /** Closing line of the chapter (the traditional "ॐ तत्सदिति ..." colophon). */
    val colophon: String? = null,
    val verses: List<Verse>,
)

@Serializable
data class Verse(
    val id: String,
    val speaker: String? = null,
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
    /** Sanskrit text ending with the traditional verse mark, e.g. "॥ ४७ ॥". */
    val saMarked: String get() = verse.sa.trim().let { sa ->
        if (sa.endsWith("॥")) sa else "$sa ॥ ${devanagariDigits(verse.id.substringAfterLast('.'))} ॥"
    }
}

fun devanagariDigits(s: String): String = buildString {
    s.forEach { ch -> append(if (ch in '0'..'9') '०' + (ch - '0') else ch) }
}

/** Human-readable lines for where the translations came from. */
fun Scripture.translationSourceLines(): List<String> = when (val t = translationSource) {
    null -> emptyList()
    is JsonPrimitive -> listOfNotNull(t.contentOrNull)
    is JsonObject -> t.mapNotNull { (k, v) ->
        (v as? JsonPrimitive)?.contentOrNull?.let { "${if (k == "hi") "Hindi" else if (k == "en") "English" else k}: $it" }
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
