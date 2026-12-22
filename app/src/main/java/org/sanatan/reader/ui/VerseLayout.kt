package org.sanatan.reader.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.sanatan.reader.data.Chapter
import org.sanatan.reader.data.FlatVerse
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.splitQuarters
import org.sanatan.reader.data.toIast
import kotlin.math.roundToInt

/** All text styles for one set of reader settings. Shared by drawing and by page measuring. */
class ReaderStyles(settings: ReaderSettings, c: ReaderColors, scale: Float = 1f) {
    private val s = settings.copy(fontSize = settings.fontSize * scale)
    private val family = s.font.family()
    val centered = s.centered
    private val align = if (centered) TextAlign.Center else TextAlign.Start
    private val small = (settings.fontSize * 0.78f).coerceAtLeast(14f)

    val sa = TextStyle(
        fontFamily = family, fontSize = s.fontSize.sp, lineHeight = (s.fontSize * s.lineHeight).sp,
        letterSpacing = s.letterSpacing.em, textAlign = align, color = c.text, lineHeightStyle = FullLines,
    )
    val speaker = SpanStyle(fontSize = (s.fontSize * 0.78f).sp, color = c.accent)
    val number = SpanStyle(color = c.accent)
    val roman = TextStyle(
        fontFamily = TiroSanskrit, fontSize = small.sp, lineHeight = (small * 1.5f).sp,
        textAlign = align, color = c.muted, lineHeightStyle = FullLines,
    )
    val en = TextStyle(
        fontFamily = TiroSanskrit, fontSize = small.sp, lineHeight = (small * 1.5f).sp, lineBreak = LineBreak.Paragraph,
        textAlign = align, color = c.text.copy(alpha = 0.86f),
    )
    val hi = en.copy(fontFamily = family, lineHeight = (small * 1.65f).sp)
    val chapterTitle = TextStyle(
        fontFamily = family, fontSize = (s.fontSize * 1.45f).sp, lineHeight = (s.fontSize * 1.45f * 1.65f).sp,
        color = c.accent, textAlign = align, lineHeightStyle = FullLines,
    )
    val chapterTitleEn = TextStyle(fontFamily = TiroSanskrit, fontSize = small.sp, lineHeight = (small * 1.4f).sp, color = c.muted, textAlign = align)
    val prayer = TextStyle(
        fontFamily = family, fontSize = (s.fontSize * 0.86f).sp, lineHeight = (s.fontSize * 0.86f * s.lineHeight).sp,
        letterSpacing = s.letterSpacing.em, color = c.muted, textAlign = align,
    )
    val colophon = prayer.copy(fontSize = (s.fontSize * 0.74f).sp, lineHeight = (s.fontSize * 0.74f * s.lineHeight).sp)
    val folio = TextStyle(fontFamily = TiroSanskrit, fontSize = 13.sp, lineHeight = 16.sp, color = c.muted, textAlign = TextAlign.Center)

    val showRoman = s.showRoman
    val showEn = s.showEnglish
    val showHi = s.showHindi
    val showNumbers = s.showVerseNumbers
}

/** Each line of a verse is its own paragraph, so none may have its line height trimmed. */
private val FullLines = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** The column the text is set in. */
data class TextColumn(val widthPx: Int, val wide: Boolean, val gapPx: Int)

/** A run of the text that is never broken across pages. [verse] is the verse it belongs to. */
sealed interface Piece {
    val verse: Int

    data class Header(override val verse: Int, val chapter: Chapter) : Piece
    data class Prayer(override val verse: Int, val text: String) : Piece

    /** The Sanskrit. When [beside] is set, the translation is laid out next to it. */
    data class Body(val fv: FlatVerse, val beside: Boolean) : Piece {
        override val verse get() = fv.index
    }
    data class Roman(val fv: FlatVerse) : Piece {
        override val verse get() = fv.index
    }
    data class Prose(override val verse: Int, val text: String, val hindi: Boolean) : Piece
    data class Colophon(override val verse: Int, val text: String) : Piece
}

private fun translations(fv: FlatVerse, st: ReaderStyles): List<Piece> = buildList {
    if (st.showRoman) add(Piece.Roman(fv))
    if (st.showEn) fv.verse.en?.let { add(Piece.Prose(fv.index, it, false)) }
    if (st.showHi) fv.verse.hi?.let { add(Piece.Prose(fv.index, it, true)) }
}

/** Everything shown for one verse, top to bottom. In a wide column the translation goes beside the Sanskrit. */
fun piecesOf(fv: FlatVerse, st: ReaderStyles, wide: Boolean, chapterMatter: Boolean = true): List<Piece> = buildList {
    if (chapterMatter && fv.firstInChapter) {
        add(Piece.Header(fv.index, fv.chapter))
        fv.chapter.invocation?.let { add(Piece.Prayer(fv.index, it)) }
    }
    val tr = translations(fv, st)
    val beside = wide && tr.isNotEmpty()
    add(Piece.Body(fv, beside))
    if (!beside) addAll(tr)
    if (chapterMatter && fv.lastInChapter) fv.chapter.colophon?.let { add(Piece.Colophon(fv.index, it)) }
}

/** Space above a piece. Zero at the top of a page. */
fun Piece.spaceAbove(): Dp = when (this) {
    is Piece.Header -> 56.dp
    is Piece.Prayer -> 20.dp
    is Piece.Body -> 30.dp
    is Piece.Roman -> 10.dp
    is Piece.Prose -> 10.dp
    is Piece.Colophon -> 40.dp
}

/** Fits text to the column. One instance per column width and style; safe to use off the main thread. */
class VerseSetter(private val measurer: TextMeasurer, private val density: Density, val st: ReaderStyles, val col: TextColumn) {
    private val half = ((col.widthPx - col.gapPx) / 2).coerceAtLeast(1)

    private fun widthOf(t: AnnotatedString) =
        measurer.measure(t, st.sa, softWrap = false, maxLines = 1).size.width

    private fun line(text: String, number: String?): AnnotatedString = buildAnnotatedString {
        // The danda and the verse number stay on the line they close.
        append(text.replace(" ।", "\u00A0।"))
        if (number != null) withStyle(st.number) { append("\u00A0$number") }
    }

    /**
     * Sets the Sanskrit in its metre: each half-verse on one line when it fits, otherwise each
     * quarter on its own line with the second quarter indented.
     */
    fun sanskrit(fv: FlatVerse, beside: Boolean): AnnotatedString {
        val width = if (beside) half else col.widthPx
        val v = fv.verse
        val lines = v.sa.trim().split('\n')
        val end = if (st.showNumbers) "॥\u2060\u00A0${fv.number}\u00A0॥" else "॥"
        val whole = lines.mapIndexed { i, l -> line(l, end.takeIf { i == lines.lastIndex }) }
        val fits = whole.all { widthOf(it) <= width }
        return buildAnnotatedString {
            fun paragraph(t: AnnotatedString, indent: Boolean) {
                val style = if (st.centered) ParagraphStyle() else ParagraphStyle(textIndent = TextIndent(if (indent) 1.2.em else 0.em, if (indent) 2.4.em else 1.2.em))
                withStyle(style) { append(t) }
            }
            lines.forEachIndexed { i, l ->
                if (v.speaker != null && i == v.speakerLine.coerceIn(0, lines.lastIndex)) {
                    withStyle(ParagraphStyle()) { withStyle(st.speaker) { append(v.speaker) } }
                }
                val quarters = if (fits) null else splitQuarters(l)
                if (quarters == null) paragraph(whole[i], false)
                else {
                    paragraph(line(quarters.first, null), false)
                    paragraph(line(quarters.second, end.takeIf { i == lines.lastIndex }), true)
                }
            }
        }
    }

    fun roman(fv: FlatVerse): AnnotatedString = buildAnnotatedString {
        fv.verse.sa.trim().split('\n').forEach { l ->
            withStyle(if (st.centered) ParagraphStyle() else ParagraphStyle(textIndent = TextIndent(0.em, 1.2.em))) { append(toIast(l).replace(" |", "\u00A0|")) }
        }
    }

    private fun h(t: AnnotatedString, style: TextStyle, w: Int) = measurer.measure(t, style, constraints = Constraints(maxWidth = w)).size.height
    private fun h(t: String, style: TextStyle, w: Int) = h(AnnotatedString(t), style, w)

    /** Height of a piece without the space above it. Must agree with [PieceView]. */
    fun height(p: Piece, w: Int = col.widthPx): Int = when (p) {
        is Piece.Header -> h(p.chapter.title, st.chapterTitle, w) + (p.chapter.titleEn?.let { h(it, st.chapterTitleEn, w) } ?: 0)
        is Piece.Prayer -> h(p.text, st.prayer, w)
        is Piece.Colophon -> h(p.text, st.colophon, w)
        is Piece.Roman -> h(roman(p.fv), st.roman, w)
        is Piece.Prose -> h(p.text, if (p.hindi) st.hi else st.en, w)
        is Piece.Body -> {
            val sa = h(sanskrit(p.fv, p.beside), st.sa, if (p.beside) half else w)
            if (!p.beside) sa else {
                val tr = translations(p.fv, st)
                maxOf(sa, besideShift(p) + tr.sumOf { height(it, half) } + (tr.size - 1) * px(10.dp))
            }
        }
    }

    /** How far a translation set beside the Sanskrit moves down so that their first lines share a baseline. */
    fun besideShift(p: Piece.Body): Int {
        val first = translations(p.fv, st).firstOrNull() ?: return 0
        val other = when (first) {
            is Piece.Roman -> measurer.measure(roman(p.fv), st.roman, constraints = Constraints(maxWidth = half))
            is Piece.Prose -> measurer.measure(AnnotatedString(first.text), if (first.hindi) st.hi else st.en, constraints = Constraints(maxWidth = half))
            else -> return 0
        }
        val sa = measurer.measure(sanskrit(p.fv, true), st.sa, constraints = Constraints(maxWidth = half))
        return (sa.firstBaseline - other.firstBaseline).roundToInt().coerceAtLeast(0)
    }

    fun px(d: Dp): Int = with(density) { d.roundToPx() }

    /**
     * Splits the text into book pages of [heightPx]. Chapters start on a new page. A verse stays with
     * its translation when they fit on one page together; if not, the translation runs on to the next.
     *
     * The chapter holding [current] is laid out first and handed to [onChapter], so that a long text
     * can be read while the rest is measured.
     */
    suspend fun paginate(verses: List<FlatVerse>, heightPx: Int, current: Int = 0, onChapter: (List<List<Piece>>) -> Unit = {}): List<List<Piece>> = coroutineScope {
        val chapters = verses.groupBy { it.chapterIndex }
        val here = verses[current].chapterIndex
        val first = withContext(Dispatchers.Default) { paginateChapter(chapters.getValue(here), heightPx) }
        if (chapters.size > 1) onChapter(first)
        chapters.map { (i, ch) -> async(Dispatchers.Default) { if (i == here) first else paginateChapter(ch, heightPx) } }.awaitAll().flatten()
    }

    private fun paginateChapter(verses: List<FlatVerse>, heightPx: Int): List<List<Piece>> {
        val pages = ArrayList<List<Piece>>()
        var page = ArrayList<Piece>()
        var used = 0
        fun close() { if (page.isNotEmpty()) pages += page; page = ArrayList(); used = 0 }
        for (fv in verses) {
            val pieces = piecesOf(fv, st, col.wide)
            val sizes = pieces.map { height(it) }
            val gaps = pieces.map { px(it.spaceAbove()) }
            fun need(i: Int) = sizes[i] + if (used == 0) 0 else gaps[i]
            val all = sizes.sum() + gaps.sum() - if (used == 0) gaps[0] else 0
            if (used > 0 && used + all > heightPx) {
                // Start this verse on a fresh page if that keeps it whole, or if its first piece doesn't fit here.
                if (sizes.sum() + gaps.drop(1).sum() <= heightPx || used + need(0) > heightPx) close()
            }
            pieces.forEachIndexed { i, p ->
                if (used > 0 && used + need(i) > heightPx) close()
                used += need(i)
                page += p
            }
        }
        close()
        return pages
    }
}

/** Draws a run of pieces with their spacing. The first piece gets no space above when [flushTop] is set. */
@Composable
fun Pieces(pieces: List<Piece>, setter: VerseSetter, modifier: Modifier = Modifier, flushTop: Boolean = true) {
    Column(modifier.fillMaxWidth()) {
        pieces.forEachIndexed { i, p ->
            PieceView(p, setter, Modifier.padding(top = if (i == 0 && flushTop) 0.dp else p.spaceAbove()))
        }
    }
}

@Composable
private fun PieceView(p: Piece, setter: VerseSetter, modifier: Modifier) {
    val st = setter.st
    val full = modifier.fillMaxWidth()
    when (p) {
        is Piece.Header -> Column(full) {
            Text(p.chapter.title, style = st.chapterTitle, modifier = Modifier.fillMaxWidth())
            p.chapter.titleEn?.let { Text(it, style = st.chapterTitleEn, modifier = Modifier.fillMaxWidth()) }
        }
        is Piece.Prayer -> Text(p.text, style = st.prayer, modifier = full)
        is Piece.Colophon -> Text(p.text, style = st.colophon, modifier = full)
        is Piece.Roman -> Text(remember(p, setter) { setter.roman(p.fv) }, style = st.roman, modifier = full)
        is Piece.Prose -> Text(p.text, style = if (p.hindi) st.hi else st.en, modifier = full)
        is Piece.Body -> {
            val text = remember(p, setter) { setter.sanskrit(p.fv, p.beside) }
            if (!p.beside) Text(text, style = st.sa, modifier = full)
            else Row(full, verticalAlignment = Alignment.Top) {
                Text(text, style = st.sa, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(ColumnGap))
                val shift = remember(p, setter) { setter.besideShift(p) }
                Column(Modifier.weight(1f).padding(top = with(LocalDensity.current) { shift.toDp() })) {
                    translations(p.fv, st).forEachIndexed { i, t -> PieceView(t, setter, Modifier.padding(top = if (i == 0) 0.dp else 10.dp)) }
                }
            }
        }
    }
}

val ColumnGap = 32.dp
