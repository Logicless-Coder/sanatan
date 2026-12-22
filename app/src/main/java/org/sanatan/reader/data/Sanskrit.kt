package org.sanatan.reader.data

import kotlin.math.abs

fun devanagariDigits(s: String): String = buildString {
    s.forEach { ch -> append(if (ch in '0'..'9') '०' + (ch - '0') else ch) }
}

private const val VIRAMA = '\u094D'
private fun isConsonant(c: Char) = c in 'क'..'ह' || c == 'ळ'
private fun isVowel(c: Char) = c in 'अ'..'औ' || c == 'ॠ' || c == 'ॡ' || c == 'ॐ'
private fun isVowelSign(c: Char) = c in '\u093E'..'\u094C' || c == '\u0962' || c == '\u0963'

/** Positions just after each syllable's vowel and any ं ः ँ ऽ that belongs to it. */
private fun syllableEnds(s: String): List<Int> {
    val ends = ArrayList<Int>()
    var i = 0
    while (i < s.length) {
        val c = s[i]
        val syllabic = isVowel(c) || (isConsonant(c) && s.getOrNull(i + 1) != VIRAMA)
        i++
        if (!syllabic) continue
        while (i < s.length && (isVowelSign(s[i]) || s[i] in "\u0901\u0902\u0903")) i++
        ends += i
    }
    return ends
}

fun countSyllables(s: String): Int = syllableEnds(s).size

/**
 * Splits a half-verse into its two quarters (पाद), the way a narrow printed page does, or returns
 * null when the line is prose or already a quarter. Shlokas have 8 + 8 syllables and trishtubh
 * verses 11 + 11. When a word runs across the join, the first quarter ends in a hyphen.
 */
fun splitQuarters(line: String): Pair<String, String>? {
    val ends = syllableEnds(line)
    val n = ends.size
    if (n !in 15..17 && n !in 20..24) return null
    /** Where the second quarter starts if a word ends with syllable [k], else null. */
    fun wordBreak(k: Int): Int? {
        var i = ends.getOrNull(k - 1) ?: return null
        while (i + 1 < line.length && isConsonant(line[i]) && line[i + 1] == VIRAMA) i += 2
        if (line.getOrNull(i) == 'ऽ') i++
        return if (line.getOrNull(i) == ' ') i + 1 else null
    }
    val regular = n == 16 || n == 22
    val half = n / 2
    val candidates = if (regular) listOf(half) else (half - 2..half + 2).sortedBy { abs(it - n / 2f) }
    candidates.firstNotNullOfOrNull { wordBreak(it) }?.let { return line.substring(0, it).trimEnd() to line.substring(it) }
    if (!regular) return null
    val cut = ends[half - 1]
    return line.substring(0, cut) + "-" to line.substring(cut)
}

private val IAST_VOWELS = mapOf(
    'अ' to "a", 'आ' to "ā", 'इ' to "i", 'ई' to "ī", 'उ' to "u", 'ऊ' to "ū", 'ऋ' to "ṛ", 'ॠ' to "ṝ", 'ऌ' to "ḷ", 'ॡ' to "ḹ",
    'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au", 'ॐ' to "oṃ",
)
private val IAST_SIGNS = mapOf(
    'ा' to "ā", 'ि' to "i", 'ी' to "ī", 'ु' to "u", 'ू' to "ū", 'ृ' to "ṛ", 'ॄ' to "ṝ", 'ॢ' to "ḷ", 'ॣ' to "ḹ",
    'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au",
)
private val IAST_CONSONANTS = mapOf(
    'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "ṅ", 'च' to "c", 'छ' to "ch", 'ज' to "j", 'झ' to "jh", 'ञ' to "ñ",
    'ट' to "ṭ", 'ठ' to "ṭh", 'ड' to "ḍ", 'ढ' to "ḍh", 'ण' to "ṇ", 'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
    'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m", 'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v",
    'श' to "ś", 'ष' to "ṣ", 'स' to "s", 'ह' to "h", 'ळ' to "ḻ",
)

/** Devanagari to Roman script in the scholarly IAST standard. Every letter maps one to one. */
fun toIast(s: String): String = buildString {
    var i = 0
    while (i < s.length) {
        val c = s[i]
        val cons = IAST_CONSONANTS[c]
        if (cons != null) {
            append(cons)
            val next = s.getOrNull(i + 1)
            when {
                next == VIRAMA -> i++
                next != null && next in IAST_SIGNS -> { append(IAST_SIGNS[next]); i++ }
                else -> append('a')
            }
        } else append(
            IAST_VOWELS[c] ?: when (c) {
                'ं' -> "ṃ"
                'ः' -> "ḥ"
                'ँ' -> "m\u0310"
                'ऽ' -> "’"
                '।' -> "|"
                '॥' -> "||"
                in '०'..'९' -> ('0' + (c - '०')).toString()
                else -> c.toString()
            },
        )
        i++
    }
}
