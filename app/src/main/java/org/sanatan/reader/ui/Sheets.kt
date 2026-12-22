package org.sanatan.reader.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sanatan.reader.data.FlatVerse
import org.sanatan.reader.data.Scripture
import org.sanatan.reader.data.shareText
import org.sanatan.reader.data.toIast
import org.sanatan.reader.data.translationLinks
import android.content.ClipData
import android.content.ClipboardManager

/** Chapters with a grid of their verses, and the reader's bookmarks. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContentsSheet(s: Scripture, flat: List<FlatVerse>, current: Int, bookmarks: Set<String>, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val c = LocalReaderColors.current
    var showBookmarks by remember { mutableStateOf(false) }
    val here = flat[current].chapterIndex
    var open by remember { mutableIntStateOf(here) }
    val starts = remember(flat) { flat.filter { it.firstInChapter }.map { it.index } }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.surface, contentColor = c.text) {
        Segments(listOf(false, true), showBookmarks, { if (it) "Bookmarks" else "Contents" }, Modifier.padding(horizontal = 20.dp).fillMaxWidth()) { showBookmarks = it }
        if (showBookmarks) {
            val marked = remember(flat, bookmarks) { flat.filter { it.verse.id in bookmarks } }
            if (marked.isEmpty()) Text("No bookmarks yet. Press and hold a verse to bookmark, copy or share it.", color = c.muted, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(24.dp))
            LazyColumn(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                items(marked, key = { it.index }) { fv ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(fv.index) }.padding(horizontal = 24.dp, vertical = 12.dp)) {
                        Text(fv.verse.id, color = c.accent, fontSize = 14.sp, modifier = Modifier.width(56.dp).padding(top = 4.dp))
                        Text(fv.verse.sa.substringBefore('\n'), fontFamily = TiroSanskrit, fontSize = 18.sp, lineHeight = 26.sp, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else LazyColumn(Modifier.fillMaxWidth().padding(top = 8.dp), state = rememberLazyListState(here)) {
            itemsIndexed(s.chapters) { ci, ch ->
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Show verses") { open = if (open == ci) -1 else ci }.padding(horizontal = 24.dp, vertical = 12.dp)) {
                        Text("${ch.number}", color = c.muted, fontSize = 14.sp, modifier = Modifier.width(36.dp).padding(top = 5.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ch.title, fontFamily = TiroSanskrit, fontSize = 20.sp, lineHeight = 28.sp, color = if (ci == here) c.accent else c.text)
                            Text(listOfNotNull(ch.titleEn, "${ch.verses.size} verses").joinToString(" · "), color = c.muted, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                    if (open == ci) FlowRow(Modifier.padding(start = 52.dp, end = 12.dp, bottom = 12.dp)) {
                        ch.verses.forEachIndexed { vi, v ->
                            val idx = starts[ci] + vi
                            val on = idx == current
                            Box(
                                Modifier.sizeIn(minWidth = 48.dp, minHeight = 44.dp).clip(RoundedCornerShape(8.dp)).background(if (on) c.accent else c.surface)
                                    .clickable { onPick(idx) }.semantics { contentDescription = "Verse ${v.id}" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(v.id.substringAfterLast('.'), fontSize = 15.sp, color = if (on) c.onAccent else if (v.id in bookmarks) c.accent else c.text, textDecoration = if (v.id in bookmarks) TextDecoration.Underline else null)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One verse with everything known about it. Opened by pressing and holding, so it also works as a quick look-up. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseSheet(s: Scripture, fv: FlatVerse, bookmarked: Boolean, onBookmark: () -> Unit, onDismiss: () -> Unit) {
    val c = LocalReaderColors.current
    val context = LocalContext.current
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.surface, contentColor = c.text) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 12.dp)) {
            Text("${s.titleEn} ${fv.verse.id}", fontSize = 14.sp, color = c.accent)
            Text(fv.verse.sa, fontFamily = TiroSanskrit, fontSize = 20.sp, lineHeight = 32.sp, color = c.text, modifier = Modifier.padding(top = 8.dp))
            Text(remember(fv) { toIast(fv.verse.sa) }, fontFamily = TiroSanskrit, fontSize = 16.sp, lineHeight = 24.sp, color = c.muted, modifier = Modifier.padding(top = 10.dp))
            listOfNotNull(fv.verse.en, fv.verse.hi).forEach { Text(it, fontFamily = TiroSanskrit, fontSize = 17.sp, lineHeight = 25.sp, color = c.text, modifier = Modifier.padding(top = 10.dp)) }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                SheetAction(if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, if (bookmarked) "Bookmarked" else "Bookmark", onBookmark)
                SheetAction(Icons.Outlined.ContentCopy, "Copy") {
                    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("${s.titleEn} ${fv.verse.id}", fv.shareText(s, true)))
                    onDismiss()
                }
                SheetAction(Icons.Outlined.Share, "Share") {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, fv.shareText(s, true))
                    context.startActivity(Intent.createChooser(send, null))
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalReaderColors.current
    TextButton(onClick) {
        Icon(icon, null, tint = c.accent)
        Text(label, color = c.text, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp), maxLines = 1)
    }
}

/** Where the text and its translation come from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSheet(s: Scripture, onDismiss: () -> Unit) {
    val c = LocalReaderColors.current
    val link = TextLinkStyles(SpanStyle(color = c.accent, textDecoration = TextDecoration.Underline))
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.surface, contentColor = c.text) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(s.title, fontFamily = TiroSanskrit, fontSize = 26.sp, lineHeight = 36.sp, color = c.text)
            Text(
                buildAnnotatedString {
                    append("Read the source: ")
                    val links = listOfNotNull(s.source?.let { "Sanskrit" to it }) + s.translationLinks()
                    links.forEachIndexed { i, (name, url) ->
                        if (i > 0) append(", ")
                        withLink(LinkAnnotation.Url(url, link)) { append(name) }
                    }
                },
                fontSize = 15.sp, lineHeight = 22.sp,
            )
            s.license?.let { Text(it, fontSize = 15.sp, lineHeight = 22.sp) }
            HorizontalDivider(color = c.divider)
            s.notes.forEach { Text(it, fontSize = 14.sp, lineHeight = 21.sp, color = c.muted) }
        }
    }
}
