package org.sanatan.reader.ui

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import org.sanatan.reader.data.FlatVerse

/**
 * Splits the verses into book pages that fit [widthPx] x [heightPx].
 * Each page is a range of verse indexes. A verse never breaks across pages;
 * a verse taller than a page gets a page of its own (that page scrolls).
 */
fun paginate(
    verses: List<FlatVerse>,
    st: ReaderStyles,
    measurer: TextMeasurer,
    density: Density,
    widthPx: Int,
    heightPx: Int,
    wide: Boolean = false,
): List<IntRange> {
    if (verses.isEmpty() || widthPx <= 0 || heightPx <= 0) return listOf(0 until verses.size.coerceAtLeast(1))
    val c = Constraints(maxWidth = widthPx)
    fun h(text: String, style: TextStyle): Int = measurer.measure(text, style, constraints = c).size.height
    with(density) {
        val tagH = h("ENGLISH", st.tag)
        val gapPx = BlockSpacing.columnGap.roundToPx()
        val half = Constraints(maxWidth = ((widthPx - gapPx) / 2).coerceAtLeast(1))
        fun hh(text: String, style: TextStyle): Int = measurer.measure(text, style, constraints = half).size.height

        fun blockHeight(fv: FlatVerse, header: Boolean): Int {
            val v = fv.verse
            val side = wide && st.hasTranslation(fv)
            val m: (String, TextStyle) -> Int = if (side) ::hh else ::h
            var total = (BlockSpacing.blockVertical * 2).roundToPx()
            if (header) {
                total += (BlockSpacing.headerTop + BlockSpacing.headerBottom).roundToPx()
                total += h("CHAPTER ${fv.chapter.number}", st.chapterNo)
                total += h(fv.chapter.title, st.chapterTitle)
                fv.chapter.titleEn?.let { total += h(it, st.chapterTitleEn) }
            }
            var sa = 0
            if (st.showNumbers) sa += m(v.id, st.label) + BlockSpacing.afterLabel.roundToPx()
            v.speaker?.let { sa += m(it, st.speaker) + BlockSpacing.afterSpeaker.roundToPx() }
            sa += m(fv.saMarked, st.sa)
            var tr = 0
            val trGap = (BlockSpacing.beforeTranslation + BlockSpacing.translationTag).roundToPx()
            if (st.showEn && v.en != null) tr += trGap + tagH + m(v.en, st.en)
            if (st.showHi && v.hi != null) tr += trGap + tagH + m(v.hi, st.hi)
            total += if (side) maxOf(sa, tr - BlockSpacing.beforeTranslation.roundToPx()) else sa + tr
            if (fv.lastInChapter) fv.chapter.colophon?.let { total += BlockSpacing.beforeColophon.roundToPx() + h(it, st.colophon) }
            return total
        }

        val pages = ArrayList<IntRange>()
        var start = 0
        var used = 0
        for (i in verses.indices) {
            val fv = verses[i]
            // A new chapter always starts a new page, like a printed book.
            if (fv.firstInChapter && i > start) {
                pages += start until i; start = i; used = 0
            }
            val bh = blockHeight(fv, header = fv.firstInChapter)
            if (used > 0 && used + bh > heightPx) {
                pages += start until i; start = i; used = 0
            }
            used += bh
        }
        pages += start until verses.size
        return pages
    }
}
