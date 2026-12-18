package org.sanatan.reader.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.sanatan.reader.AppDeps
import org.sanatan.reader.data.FlatVerse
import org.sanatan.reader.data.Progress
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.ReadingMode
import org.sanatan.reader.data.Scripture
import org.sanatan.reader.data.flatten

/** A request to move to a verse; [nonce] makes repeated jumps to the same verse still fire. */
private data class Jump(val index: Int, val nonce: Long = System.nanoTime())

private val MaxTextWidth = 760.dp
private val MaxWideTextWidth = 1100.dp

/** Landscape phones and tablets: wide enough to put Sanskrit and translation side by side. */
private fun isWide(w: androidx.compose.ui.unit.Dp, h: androidx.compose.ui.unit.Dp) = w > h && w >= 560.dp
private val SidePadding = 20.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(app: AppDeps, id: String, onBack: () -> Unit) {
    var scripture by remember { mutableStateOf<Scripture?>(null) }
    var startIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(id) {
        val s = app.repo.scripture(id)
        val saved = app.prefs.progress.first()[id]
        scripture = s
        val total = s?.chapters?.sumOf { it.verses.size } ?: 0
        startIndex = (saved?.verseIndex ?: 0).coerceIn(0, (total - 1).coerceAtLeast(0))
    }
    val settings by app.prefs.settings.collectAsState(initial = ReaderSettings())
    val s = scripture
    val start = startIndex
    if (s == null || start == null) {
        Box(Modifier.fillMaxSize().background(LocalReaderColors.current.background))
        return
    }
    val flat = remember(s) { s.flatten() }
    // Only offer a translation when this text actually has one.
    val hasEn = remember(flat) { flat.any { it.verse.en != null } }
    val hasHi = remember(flat) { flat.any { it.verse.hi != null } }
    var current by rememberSaveable { mutableIntStateOf(start) }
    var jump by remember { mutableStateOf<Jump?>(null) }
    var chrome by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var showChapters by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val c = LocalReaderColors.current

    fun progressAt(i: Int) = Progress(i, flat.size, flat[i].verse.id, System.currentTimeMillis())

    // Save progress shortly after the reader settles on a verse, and once more on leaving.
    LaunchedEffect(flat) {
        snapshotFlow { current }.collectLatest { i ->
            delay(400)
            app.prefs.saveProgress(s.id, progressAt(i))
        }
    }
    DisposableEffect(flat) {
        onDispose { val i = current; app.scope.launch { app.prefs.saveProgress(s.id, progressAt(i)) } }
    }

    fun updateSettings(n: ReaderSettings) { scope.launch { app.prefs.update(n) } }

    val styles = remember(settings, c) { ReaderStyles(settings, c) }
    val fv = flat[current.coerceIn(0, flat.lastIndex)]

    Box(
        Modifier.fillMaxSize().background(c.background)
            .pointerInput(Unit) { detectTapGestures(onTap = { chrome = !chrome }) }
    ) {
        val contentModifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
        when (settings.mode) {
            ReadingMode.Scroll -> ScrollMode(flat, styles, settings, current, jump, contentModifier, chrome) { current = it }
            ReadingMode.Pages -> PagesMode(flat, styles, settings, current, jump, contentModifier) { current = it }
            ReadingMode.Verse -> VerseMode(flat, styles, settings, current, jump, contentModifier) { current = it }
        }

        AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                Modifier.fillMaxWidth().background(c.background.copy(alpha = 0.96f)).statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = c.text) }
                Column(Modifier.weight(1f)) {
                    Text(s.title, fontFamily = NotoSerifDeva, fontSize = 16.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Chapter ${fv.chapter.number} · ${fv.verse.id}", style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 1)
                }
                if (hasEn) TranslationToggle("EN", settings.showEnglish) { updateSettings(settings.copy(showEnglish = !settings.showEnglish)) }
                if (hasHi) TranslationToggle("हि", settings.showHindi) { updateSettings(settings.copy(showHindi = !settings.showHindi)) }
                IconButton(onClick = { showChapters = true }) { Icon(Icons.AutoMirrored.Outlined.MenuBook, "Chapters", tint = c.text) }
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Outlined.TextFields, "Reading settings", tint = c.text) }
            }
        }
        AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
            Column(Modifier.fillMaxWidth().background(c.background.copy(alpha = 0.96f)).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
                val frac = (current + 1f) / flat.size
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(3.dp), color = c.accent, trackColor = c.divider, drawStopIndicator = {})
                Spacer(Modifier.height(6.dp))
                Row {
                    Text("Verse ${current + 1} of ${flat.size}", style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.weight(1f))
                    Text("${(frac * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            }
        }
    }

    if (showSettings) {
        ReaderSettingsSheet(settings, hasEn, hasHi, onChange = ::updateSettings, onDismiss = { showSettings = false })
    }
    if (showChapters) {
        ChapterSheet(s, flat, current, onPick = { idx -> current = idx; jump = Jump(idx); showChapters = false }, onDismiss = { showChapters = false })
    }
}

@Composable
private fun TranslationToggle(label: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalReaderColors.current
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
        Text(
            label,
            color = if (on) c.accent else c.muted.copy(alpha = 0.7f),
            fontFamily = if (label == "हि") NotoSansDeva else null,
            fontSize = 15.sp,
            modifier = if (on) Modifier.background(c.accent.copy(alpha = 0.15f), MaterialTheme.shapes.small).padding(horizontal = 6.dp, vertical = 2.dp)
            else Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** Centers the text column at the chosen width. */
private fun Modifier.textColumn(s: ReaderSettings, wide: Boolean = false) =
    this.fillMaxWidth(s.textWidth).widthIn(max = if (wide) MaxWideTextWidth else MaxTextWidth).padding(horizontal = SidePadding)

@Composable
private fun ScrollMode(
    flat: List<FlatVerse>, st: ReaderStyles, s: ReaderSettings, current: Int, jump: Jump?,
    modifier: Modifier, chrome: Boolean, onCurrent: (Int) -> Unit,
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = current)
    LaunchedEffect(jump) { jump?.let { state.scrollToItem(it.index) } }
    LaunchedEffect(state) { snapshotFlow { state.firstVisibleItemIndex }.collect(onCurrent) }
    BoxWithConstraints(modifier) {
        val wide = isWide(maxWidth, maxHeight)
        LazyColumn(state = state, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 56.dp, bottom = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            itemsIndexed(flat, key = { _, v -> v.index }) { _, v ->
                Column(Modifier.textColumn(s, wide)) {
                    VerseBlock(v, st, wide = wide)
                    if (v.index < flat.lastIndex && !flat[v.index + 1].firstInChapter) VerseDivider(st)
                }
            }
        }
    }
}

@Composable
private fun PagesMode(
    flat: List<FlatVerse>, st: ReaderStyles, s: ReaderSettings, current: Int, jump: Jump?,
    modifier: Modifier, onCurrent: (Int) -> Unit,
) {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val wide = isWide(maxWidth, maxHeight)
        // Landscape has little height, so the page uses it all; the top bar overlays until tapped away.
        val pagePadTop = if (wide) 12.dp else 56.dp
        val pagePadBottom = if (wide) 36.dp else 64.dp
        val colWidth = minOf(maxWidth * s.textWidth, if (wide) MaxWideTextWidth else MaxTextWidth) - SidePadding * 2
        val widthPx = with(density) { colWidth.roundToPx() }
        val heightPx = with(density) { (maxHeight - pagePadTop - pagePadBottom).roundToPx() }
        // Measuring 700 verses takes a moment, so it runs off the main thread.
        val computed by produceState<List<IntRange>?>(null, flat, st, widthPx, heightPx, wide) {
            value = null
            value = withContext(Dispatchers.Default) { paginate(flat, st, measurer, density, widthPx, heightPx, wide) }
        }
        val pages = computed ?: return@BoxWithConstraints
        fun pageOf(i: Int) = pages.indexOfFirst { i in it }.coerceAtLeast(0)
        key(pages) {
            val pager = rememberPagerState(initialPage = pageOf(current)) { pages.size }
            LaunchedEffect(jump) { jump?.let { pager.scrollToPage(pageOf(it.index)) } }
            LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { p -> pages.getOrNull(p)?.let { onCurrent(it.first) } } }
            HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { p ->
                val range = pages[p]
                Box(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.align(Alignment.TopCenter).padding(top = pagePadTop, bottom = pagePadBottom).textColumn(s, wide)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        for (i in range) {
                            VerseBlock(flat[i], st, wide = wide)
                            if (i != range.last) VerseDivider(st)
                        }
                    }
                    Text(
                        "${p + 1} / ${pages.size}",
                        style = st.chapterNo,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (wide) 10.dp else 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VerseMode(
    flat: List<FlatVerse>, st: ReaderStyles, s: ReaderSettings, current: Int, jump: Jump?,
    modifier: Modifier, onCurrent: (Int) -> Unit,
) {
    val pager = rememberPagerState(initialPage = current) { flat.size }
    LaunchedEffect(jump) { jump?.let { pager.scrollToPage(it.index) } }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect(onCurrent) }
    HorizontalPager(pager, modifier, beyondViewportPageCount = 1) { i ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = isWide(maxWidth, maxHeight)
            // The verse is centred in the whole screen and only scrolls when it truly doesn't fit.
            // The top and bottom bars overlay it and hide with a tap.
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                    .padding(vertical = if (wide) 8.dp else 48.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.textColumn(s, wide)) { VerseBlock(flat[i], st, wide = wide) }
            }
        }
    }
}
