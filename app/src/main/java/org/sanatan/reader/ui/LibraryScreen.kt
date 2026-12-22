package org.sanatan.reader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.sanatan.reader.AppDeps
import org.sanatan.reader.data.FlatVerse
import org.sanatan.reader.data.Progress
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.Scripture
import org.sanatan.reader.data.ScriptureSummary
import org.sanatan.reader.data.flatten

private val CoverShape = RoundedCornerShape(6.dp)

private fun ScriptureSummary.color(): Color =
    runCatching { Color(cover!!.toColorInt()) }.getOrDefault(Color(0xFF5A4632))

@Composable
fun LibraryScreen(app: AppDeps, settings: ReaderSettings, onOpen: (String) -> Unit) {
    val c = LocalReaderColors.current
    val loaded by produceState<Result<List<ScriptureSummary>>?>(null) { value = runCatching { app.repo.library() } }
    val progress by app.prefs.progress.collectAsStateWithLifecycle(emptyMap())
    val lastRead by app.prefs.lastRead.collectAsStateWithLifecycle(null)
    var aboutId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    val books = loaded?.getOrNull().orEmpty()
    val resume = books.firstOrNull { it.id == lastRead && it.id in progress }
    // The very words the reader stopped at.
    val place by produceState<FlatVerse?>(null, resume?.id, progress[resume?.id]?.verseIndex) {
        value = resume?.let { b -> app.repo.scripture(b.id)?.flatten()?.getOrNull(progress[b.id]?.verseIndex ?: 0) }
    }
    val about by produceState<Scripture?>(null, aboutId) { value = aboutId?.let { app.repo.scripture(it) } }

    BoxWithConstraints(Modifier.fillMaxSize().background(c.background)) {
        val pad = WindowInsets.safeDrawing.asPaddingValues()
        val dir = LocalLayoutDirection.current
        LazyVerticalGrid(
            GridCells.Adaptive(320.dp), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = pad.calculateStartPadding(dir) + 16.dp, end = pad.calculateEndPadding(dir) + 16.dp,
                top = pad.calculateTopPadding() + 8.dp, bottom = pad.calculateBottomPadding() + 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("सनातन", fontFamily = TiroSanskrit, fontSize = 34.sp, lineHeight = 48.sp, color = c.text, modifier = Modifier.weight(1f))
                    IconButton({ showSettings = true }) { Icon(Icons.Outlined.TextFields, "Text and theme", tint = c.text) }
                }
            }
            loaded?.exceptionOrNull()?.let { e ->
                item(span = { GridItemSpan(maxLineSpan) }) { Text("The texts could not be opened. Reinstalling the app should fix this. (${e.message})", color = c.text) }
            }
            val p = place
            if (resume != null && p != null) item(key = "resume", span = { GridItemSpan(maxLineSpan) }) {
                Resume(resume, p) { onOpen(resume.id) }
            }
            books.groupBy { it.category }.forEach { (category, shelf) ->
                item(key = "shelf:$category", span = { GridItemSpan(maxLineSpan) }) {
                    Text(category, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.muted, modifier = Modifier.padding(top = 16.dp))
                }
                items(shelf, key = { it.id }) { b -> Cover(b, progress[b.id], { onOpen(b.id) }, { aboutId = b.id }) }
            }
        }
        if (showSettings) Box(Modifier.fillMaxSize().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = "Close") { showSettings = false })
        SettingsPanel(showSettings, settings, maxWidth > maxHeight, app::update) { showSettings = false }
    }
    about?.let { AboutSheet(it) { aboutId = null } }
}

@Composable
private fun Resume(b: ScriptureSummary, at: FlatVerse, onClick: () -> Unit) {
    val c = LocalReaderColors.current
    Column(Modifier.fillMaxWidth().clip(CoverShape).clickable(onClickLabel = "Continue reading", onClick = onClick).padding(vertical = 12.dp)) {
        Text(
            at.verse.sa.lineSequence().take(2).joinToString("\n").let { if (it.length < at.verse.sa.length) "$it …" else it },
            fontFamily = TiroSanskrit, fontSize = 24.sp, lineHeight = 40.sp, color = c.text, maxLines = 4, overflow = TextOverflow.Ellipsis,
        )
        Text("Continue ${b.titleEn} ${at.verse.id}", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.accent, modifier = Modifier.padding(top = 8.dp))
    }
}

/**
 * A text on the shelf. Shaped like a pothi, the wide unbound manuscript, in its dyed wrapping cloth,
 * with the ruled margins scribes drew on each leaf.
 */
@Composable
private fun Cover(b: ScriptureSummary, p: Progress?, onOpen: () -> Unit, onAbout: () -> Unit) {
    val ink = Color.White
    Row(
        Modifier.fillMaxWidth().heightIn(min = 112.dp).clip(CoverShape).background(b.color()).clickable(onClick = onOpen)
            .drawBehind {
                val w = 1.dp.toPx()
                for (x in listOf(12.dp.toPx(), 16.dp.toPx())) {
                    drawRect(ink.copy(alpha = 0.45f), Offset(x, 0f), Size(w, size.height))
                    drawRect(ink.copy(alpha = 0.45f), Offset(size.width - x - w, 0f), Size(w, size.height))
                }
                if (p != null) {
                    val h = 4.dp.toPx()
                    drawRect(Color.Black.copy(alpha = 0.25f), Offset(0f, size.height - h), Size(size.width, h))
                    drawRect(ink, Offset(0f, size.height - h), Size(size.width * p.fraction.coerceIn(0.01f, 1f), h))
                }
            }.padding(start = 32.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(b.title, fontFamily = TiroSanskrit, fontSize = 28.sp, lineHeight = 40.sp, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(b.titleEn, fontSize = 15.sp, lineHeight = 20.sp, color = ink)
            val size = if (b.chapterCount > 1) "${b.chapterCount} chapters, ${b.verseCount} verses" else "${b.verseCount} verses"
            Text(if (p != null) "$size · at ${p.verseId}" else size, fontSize = 13.sp, lineHeight = 18.sp, color = ink.copy(alpha = 0.85f))
        }
        IconButton(onAbout) { Icon(Icons.Outlined.Info, "About ${b.titleEn}", tint = ink) }
    }
}
