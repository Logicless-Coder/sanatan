package org.sanatan.reader.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.sanatan.reader.data.Chapter
import org.sanatan.reader.data.FlatVerse
import org.sanatan.reader.data.ReaderSettings

/** All text styles for one set of reader settings. Shared by drawing and by page measuring. */
class ReaderStyles(s: ReaderSettings, c: ReaderColors) {
    private val family = s.font.family()
    val sa = TextStyle(
        fontFamily = family, fontSize = s.fontSize.sp, lineHeight = (s.fontSize * s.lineHeight).sp,
        letterSpacing = s.letterSpacing.em, textAlign = TextAlign.Center, color = c.text,
    )
    private val tSize = (s.fontSize * 0.68f).coerceAtLeast(13f)
    val en = TextStyle(
        fontFamily = FontFamily.Serif, fontSize = tSize.sp, lineHeight = (tSize * 1.5f).sp,
        textAlign = TextAlign.Start, color = c.text.copy(alpha = 0.82f),
    )
    val hi = TextStyle(
        fontFamily = family, fontSize = (tSize * 1.05f).sp, lineHeight = (tSize * 1.05f * 1.6f).sp,
        textAlign = TextAlign.Start, color = c.text.copy(alpha = 0.82f),
    )
    val label = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, color = c.accent, textAlign = TextAlign.Center, letterSpacing = 0.08.em)
    val tag = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, color = c.muted, letterSpacing = 0.1.em)
    val speaker = TextStyle(
        fontFamily = family, fontSize = (s.fontSize * 0.7f).sp, lineHeight = (s.fontSize * 0.7f * 1.5f).sp,
        fontStyle = FontStyle.Italic, color = c.accent, textAlign = TextAlign.Center,
    )
    val chapterNo = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, color = c.muted, textAlign = TextAlign.Center, letterSpacing = 0.15.em)
    val chapterTitle = TextStyle(
        fontFamily = family, fontSize = (s.fontSize * 1.15f).sp, lineHeight = (s.fontSize * 1.15f * 1.4f).sp,
        color = c.accent, textAlign = TextAlign.Center,
    )
    val chapterTitleEn = TextStyle(fontFamily = FontFamily.Serif, fontSize = 14.sp, lineHeight = 20.sp, fontStyle = FontStyle.Italic, color = c.muted, textAlign = TextAlign.Center)
    val colophon = TextStyle(
        fontFamily = family, fontSize = (s.fontSize * 0.62f).sp, lineHeight = (s.fontSize * 0.62f * 1.6f).sp,
        color = c.muted, textAlign = TextAlign.Center,
    )
    val showEn = s.showEnglish
    val showHi = s.showHindi
    val showNumbers = s.showVerseNumbers
    val divider: Color = c.divider
}

/** Spacing used by VerseBlock; the page splitter adds the same amounts. */
object BlockSpacing {
    val blockVertical: Dp = 14.dp
    val headerTop: Dp = 20.dp
    val headerBottom: Dp = 22.dp
    val afterLabel: Dp = 4.dp
    val afterSpeaker: Dp = 4.dp
    val beforeTranslation: Dp = 12.dp
    val translationTag: Dp = 2.dp
    val beforeColophon: Dp = 28.dp
    val columnGap: Dp = 28.dp
}

@Composable
fun ChapterHeader(ch: Chapter, st: ReaderStyles) {
    Column(Modifier.fillMaxWidth().padding(top = BlockSpacing.headerTop, bottom = BlockSpacing.headerBottom)) {
        Text("CHAPTER ${ch.number}", style = st.chapterNo, modifier = Modifier.fillMaxWidth())
        Text(ch.title, style = st.chapterTitle, modifier = Modifier.fillMaxWidth())
        ch.titleEn?.let { Text(it, style = st.chapterTitleEn, modifier = Modifier.fillMaxWidth()) }
    }
}

/** True when this verse has a translation that the reader has turned on. */
fun ReaderStyles.hasTranslation(fv: FlatVerse) = (showEn && fv.verse.en != null) || (showHi && fv.verse.hi != null)

/**
 * One verse. With [wide] (landscape or tablet) and a translation turned on,
 * the Sanskrit and the translation sit side by side instead of stacked.
 */
@Composable
fun VerseBlock(fv: FlatVerse, st: ReaderStyles, showHeader: Boolean = true, wide: Boolean = false, modifier: Modifier = Modifier) {
    val sideBySide = wide && st.hasTranslation(fv)
    Column(modifier.fillMaxWidth().padding(vertical = BlockSpacing.blockVertical)) {
        if (showHeader && fv.firstInChapter) ChapterHeader(fv.chapter, st)
        if (sideBySide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { SanskritPart(fv, st) }
                Spacer(Modifier.width(BlockSpacing.columnGap))
                Column(Modifier.weight(1f)) { TranslationPart(fv, st, leadingSpace = false) }
            }
        } else {
            SanskritPart(fv, st)
            TranslationPart(fv, st, leadingSpace = true)
        }
        if (fv.lastInChapter) fv.chapter.colophon?.let {
            Spacer(Modifier.height(BlockSpacing.beforeColophon))
            Text(it, style = st.colophon, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SanskritPart(fv: FlatVerse, st: ReaderStyles) {
    val v = fv.verse
    val sa = remember(v) { fv.saMarked }
    if (st.showNumbers) {
        Text(v.id, style = st.label, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(BlockSpacing.afterLabel))
    }
    v.speaker?.let {
        Text(it, style = st.speaker, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(BlockSpacing.afterSpeaker))
    }
    Text(sa, style = st.sa, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun TranslationPart(fv: FlatVerse, st: ReaderStyles, leadingSpace: Boolean) {
    val v = fv.verse
    var first = true
    @Composable
    fun one(tag: String, text: String, style: androidx.compose.ui.text.TextStyle) {
        if (!first || leadingSpace) Spacer(Modifier.height(BlockSpacing.beforeTranslation))
        first = false
        Text(tag, style = st.tag)
        Spacer(Modifier.height(BlockSpacing.translationTag))
        Text(text, style = style, modifier = Modifier.fillMaxWidth())
    }
    if (st.showEn && v.en != null) one("ENGLISH", v.en, st.en)
    if (st.showHi && v.hi != null) one("हिन्दी", v.hi, st.hi)
}

@Composable
fun VerseDivider(st: ReaderStyles) {
    HorizontalDivider(Modifier.padding(horizontal = 48.dp), color = st.divider)
}
