package org.sanatan.reader.ui

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.sanatan.reader.AppDeps
import org.sanatan.reader.data.FlatVerse
import org.sanatan.reader.data.Progress
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.ReadingMode
import org.sanatan.reader.data.Scripture
import org.sanatan.reader.data.flatten

/** Requests to move. They are events, not state, so an old jump can't replay when the mode changes. */
private sealed interface Move {
    data class To(val verse: Int) : Move
    data class Turn(val by: Int) : Move
}

private val MaxTextWidth = 680.dp
private val MaxWideTextWidth = 1100.dp
private val SidePadding = 20.dp

/** Landscape phones and tablets: wide enough to put Sanskrit and translation side by side. */
private fun isWide(w: Dp, h: Dp) = w > h && w >= 560.dp

private enum class Overlay { Settings, Contents }

@Composable
fun ReaderScreen(app: AppDeps, settings: ReaderSettings, id: String, onBack: () -> Unit) {
    val c = LocalReaderColors.current
    val opened by produceState<Pair<Scripture, Int>?>(null, id) {
        val s = app.repo.scripture(id)
        if (s == null) { onBack(); return@produceState }
        val total = s.chapters.sumOf { it.verses.size }
        value = s to (app.prefs.progress.first()[id]?.verseIndex ?: 0).coerceIn(0, total - 1)
    }
    val (s, start) = opened ?: run {
        Box(Modifier.fillMaxSize().background(c.background))
        return
    }
    Reader(app, settings, s, start, onBack)
}

@Composable
private fun Reader(app: AppDeps, settings: ReaderSettings, s: Scripture, start: Int, onBack: () -> Unit) {
    val c = LocalReaderColors.current
    val flat = remember(s) { s.flatten() }
    var current by rememberSaveable(s.id) { mutableIntStateOf(start) }
    var chrome by rememberSaveable { mutableStateOf(true) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var selected by remember { mutableStateOf<Int?>(null) }
    val moves = remember { MutableSharedFlow<Move>(extraBufferCapacity = 4) }
    val bookmarks by remember(s.id) { app.prefs.bookmarks(s.id) }.collectAsState(emptySet())
    val scope = rememberCoroutineScope()
    val hasEn = remember(flat) { flat.any { it.verse.en != null } }
    val hasHi = remember(flat) { flat.any { it.verse.hi != null } }

    fun progressAt(i: Int) = Progress(i, flat.size, flat[i].verse.id, System.currentTimeMillis())
    // Save shortly after the reader settles on a verse, and once more on leaving.
    LaunchedEffect(flat) {
        snapshotFlow { current }.collectLatest { i -> delay(400); app.prefs.saveProgress(s.id, progressAt(i)) }
    }
    DisposableEffect(flat) {
        onDispose { val i = current; app.scope.launch { app.prefs.saveProgress(s.id, progressAt(i)) } }
    }
    SystemBars(visible = chrome || overlay != null, keepAwake = settings.keepScreenOn)

    fun toggleBookmark(i: Int) { scope.launch { app.prefs.toggleBookmark(s.id, flat[i].verse.id) } }
    fun goTo(i: Int) { current = i; moves.tryEmit(Move.To(i)) }

    BoxWithConstraints(Modifier.fillMaxSize().background(c.background)) {
        val widthPx = constraints.maxWidth
        val wide = isWide(maxWidth, maxHeight)
        // One verse has the screen to itself, so its Sanskrit is set larger, unless it shares the width with a translation.
        val beside = wide && (settings.showRoman || settings.showEnglish && hasEn || settings.showHindi && hasHi)
        val scale = if (settings.mode == ReadingMode.Verse && !beside) 1.25f else 1f
        val styles = remember(settings, c, scale) { ReaderStyles(settings, c, scale) }
        // Tapping the outer edges turns the page; the middle shows or hides the controls.
        val onTap = rememberUpdatedState { at: Offset ->
            when {
                overlay != null -> overlay = null
                settings.mode != ReadingMode.Scroll && at.x < widthPx * 0.2f -> moves.tryEmit(Move.Turn(-1))
                settings.mode != ReadingMode.Scroll && at.x > widthPx * 0.8f -> moves.tryEmit(Move.Turn(1))
                else -> chrome = !chrome
            }
        }
        val touch = remember(flat) { VerseTouch({ onTap.value(it) }, { selected = it }) }
        val view = View(flat, styles, settings, current, moves, touch, wide, onVerse = { current = it }, onReading = { if (overlay == null) chrome = false })
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onTap.value(it) } }) {
            when (settings.mode) {
                ReadingMode.Scroll -> ScrollMode(view)
                ReadingMode.Pages -> PagesMode(view)
                ReadingMode.Verse -> VerseMode(view)
            }
        }

        ReaderBars(
            visible = chrome && overlay == null, wide = wide, narrow = maxWidth < 380.dp * LocalDensity.current.fontScale, s = s, flat = flat, current = current, settings = settings,
            hasEn = hasEn, hasHi = hasHi, bookmarked = flat[current].verse.id in bookmarks,
            onBack = onBack, onBookmark = { toggleBookmark(current) }, onJump = ::goTo,
            onContents = { overlay = Overlay.Contents }, onSettings = { overlay = Overlay.Settings }, onChange = app::update,
        )
        SettingsPanel(overlay == Overlay.Settings, settings, wide, onChange = app::update, onDismiss = { overlay = null })
    }

    if (overlay == Overlay.Contents) {
        ContentsSheet(s, flat, current, bookmarks, onPick = { goTo(it); overlay = null }, onDismiss = { overlay = null })
    }
    selected?.let { i ->
        VerseSheet(s, flat[i], flat[i].verse.id in bookmarks, onBookmark = { toggleBookmark(i) }, onDismiss = { selected = null })
    }
}

/** Hides the status and navigation bars while reading, and brings them back with the controls. */
@Composable
private fun SystemBars(visible: Boolean, keepAwake: Boolean) {
    val window = LocalActivity.current?.window ?: return
    LaunchedEffect(visible) {
        val ctl = WindowCompat.getInsetsController(window, window.decorView)
        ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visible) ctl.show(WindowInsetsCompat.Type.systemBars()) else ctl.hide(WindowInsetsCompat.Type.systemBars())
    }
    DisposableEffect(keepAwake) {
        if (keepAwake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    DisposableEffect(Unit) {
        onDispose { WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars()) }
    }
}

/** What every reading mode needs. */
private class View(
    val flat: List<FlatVerse>, val st: ReaderStyles, val s: ReaderSettings, val current: Int, val moves: Flow<Move>,
    val touch: VerseTouch, val wide: Boolean, val onVerse: (Int) -> Unit, val onReading: () -> Unit,
)

/** Taps on a verse behave like taps on the page; a long press opens the verse's own sheet. */
private class VerseTouch(val onTap: (Offset) -> Unit, val onLongPress: (Int) -> Unit) {
    fun on(verse: Int): Modifier {
        var at: LayoutCoordinates? = null
        return Modifier.onPlaced { at = it }
            .pointerInput(verse) {
                detectTapGestures(
                    onLongPress = { onLongPress(verse) },
                    onTap = { p -> onTap((at?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero) + p) },
                )
            }
            .semantics { customActions = listOf(CustomAccessibilityAction("Bookmark, copy or share") { onLongPress(verse); true }) }
    }
}

/** Insets that stay the same when the system bars hide, so the text never shifts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun stableInsets() = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)

@Composable
private fun rememberSetter(v: View, available: Dp): Pair<VerseSetter, Dp> {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val width = minOf(available * v.s.textWidth, if (v.wide) MaxWideTextWidth else MaxTextWidth) - SidePadding * 2
    val setter = remember(measurer, density, v.st, width, v.wide) {
        with(density) { VerseSetter(measurer, density, v.st, TextColumn(width.roundToPx(), v.wide, ColumnGap.roundToPx())) }
    }
    return setter to width
}

@Composable
private fun ScrollMode(v: View) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = v.current)
    LaunchedEffect(state) {
        v.moves.collect { m -> if (m is Move.To) state.scrollToItem(m.verse) }
    }
    LaunchedEffect(state) { snapshotFlow { state.readingVerse() }.drop(1).collect(v.onVerse) }
    LaunchedEffect(state) { snapshotFlow { state.isScrollInProgress }.filter { it }.collect { v.onReading() } }
    val insets = stableInsets()
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))) {
        val (setter, width) = rememberSetter(v, maxWidth)
        val pad = insets.asPaddingValues()
        LazyColumn(
            state = state, modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = pad.calculateTopPadding() + 48.dp, bottom = pad.calculateBottomPadding() + 120.dp),
        ) {
            items(v.flat, key = { it.index }) { fv ->
                Pieces(remember(fv, v.st, v.wide) { piecesOf(fv, v.st, v.wide) }, setter, Modifier.width(width).then(remember(fv, v.touch) { v.touch.on(fv.index) }), flushTop = false)
            }
        }
    }
}

/** The verse being read: the first one that still shows a good part of itself. */
private fun LazyListState.readingVerse(): Int {
    val info = layoutInfo
    val items = info.visibleItemsInfo
    if (items.isEmpty()) return firstVisibleItemIndex
    if (!canScrollForward && canScrollBackward) return items.last().index
    // Offset 0 is just below the top bar, which is also where a reopened text puts its verse.
    return (items.firstOrNull { it.offset >= 0 || it.offset + it.size > it.size / 2 } ?: items.last()).index
}

/** The laid-out pages: at first only those of the open chapter, then the [whole] text. */
private data class Book(val pages: List<List<Piece>>, val whole: Boolean)

@Composable
private fun PagesMode(v: View) {
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(stableInsets())) {
        val (setter, width) = rememberSetter(v, maxWidth)
        val top = if (v.wide) 32.dp else 68.dp
        val bottom = if (v.wide) 32.dp else 48.dp
        val heightPx = setter.px(maxHeight - top - bottom)
        // Measuring 700 verses takes a moment, so it runs off the main thread, the open chapter first.
        val at by rememberUpdatedState(v.current)
        val book by produceState<Book?>(null, v.flat, setter, heightPx) {
            value = Book(setter.paginate(v.flat, heightPx, at) { value = Book(it, whole = false) }, whole = true)
        }
        val (pages, whole) = book ?: return@BoxWithConstraints
        key(pages) {
            val firsts = remember(pages) { pages.map { p -> (p.firstOrNull { it is Piece.Body } ?: p.first()).verse } }
            // Null for a verse whose chapter isn't laid out yet; the pager is rebuilt there once it is.
            fun pageOf(verse: Int) = pages.indexOfFirst { p -> p.any { it.verse == verse } }.takeIf { it >= 0 }
            val pager = rememberPagerState(initialPage = remember(pages) { pageOf(v.current) ?: 0 }) { pages.size }
            // Only a page the reader turned to moves the saved place; re-flowing the text doesn't.
            PagerEvents(pager, v, ::pageOf) { p -> if (whole && p == pages.lastIndex) v.flat.lastIndex else firsts[p] }
            HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { p ->
                Box(Modifier.fillMaxSize()) {
                    Text(v.flat[pages[p].first().verse].chapter.title, style = v.st.folio, maxLines = 1, modifier = Modifier.align(Alignment.TopCenter).padding(top = if (v.wide) 6.dp else 16.dp))
                    Column(
                        Modifier.align(Alignment.TopCenter).padding(top = top, bottom = bottom).width(width)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        // Group by verse so each verse can be pressed on its own.
                        remember(pages, p) { pages[p].groupBy { it.verse }.toList() }.forEachIndexed { i, (verse, pieces) ->
                            Pieces(pieces, setter, remember(verse, v.touch) { v.touch.on(verse) }, flushTop = i == 0)
                        }
                    }
                    if (whole) Text("${p + 1} / ${pages.size}", style = v.st.folio, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (v.wide) 6.dp else 14.dp))
                }
            }
        }
    }
}

@Composable
private fun VerseMode(v: View) {
    val pager = rememberPagerState(initialPage = v.current) { v.flat.size }
    PagerEvents(pager, v, { it }) { it }
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(stableInsets())) {
        val (setter, width) = rememberSetter(v, maxWidth)
        val full = maxHeight
        HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { i ->
            val fv = v.flat[i]
            Box(Modifier.fillMaxSize()) {
                // Centred on the screen; scrolls only when the verse truly doesn't fit.
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = full).padding(vertical = 32.dp),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Pieces(remember(fv, v.st, v.wide) { piecesOf(fv, v.st, v.wide) }, setter, Modifier.width(width).then(remember(i, v.touch) { v.touch.on(i) }))
                }
                Text(fv.verse.id, style = v.st.folio, modifier = Modifier.align(Alignment.BottomCenter).background(LocalReaderColors.current.background).fillMaxWidth().padding(vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun PagerEvents(pager: PagerState, v: View, pageOf: (Int) -> Int?, verseOf: (Int) -> Int) {
    LaunchedEffect(pager) {
        v.moves.collectLatest { m ->
            when (m) {
                is Move.To -> pageOf(m.verse)?.let { pager.scrollToPage(it) }
                is Move.Turn -> pager.animateScrollToPage((pager.currentPage + m.by).coerceIn(0, pager.pageCount - 1))
            }
        }
    }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { v.onVerse(verseOf(it)) } }
    LaunchedEffect(pager) { snapshotFlow { pager.isScrollInProgress }.filter { it }.collect { v.onReading() } }
}
