package org.sanatan.reader.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sanatan.reader.data.FlatVerse
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.ReadingMode
import org.sanatan.reader.data.Scripture
import kotlin.math.roundToInt

/** The controls drawn over the page. They come and go together. */
@Composable
fun BoxScope.ReaderBars(
    visible: Boolean, wide: Boolean, narrow: Boolean, s: Scripture, flat: List<FlatVerse>, current: Int, settings: ReaderSettings,
    hasEn: Boolean, hasHi: Boolean, bookmarked: Boolean,
    onBack: () -> Unit, onBookmark: () -> Unit, onJump: (Int) -> Unit, onContents: () -> Unit, onSettings: () -> Unit,
    onChange: ((ReaderSettings) -> ReaderSettings) -> Unit,
) {
    val c = LocalReaderColors.current
    // While a finger is on the slider the bar previews the verse; the page moves when it lifts.
    var scrub by remember { mutableStateOf<Int?>(null) }
    val fv = flat[scrub ?: current]
    // Bars swallow taps so a near miss on a button doesn't turn the page underneath.
    val solid = Modifier.fillMaxWidth().background(c.surface).clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = null) {}

    AnimatedVisibility(visible, Modifier.align(Alignment.TopCenter), enter = fadeIn() + slideInVertically { -it / 2 }, exit = fadeOut() + slideOutVertically { -it / 2 }) {
        Row(
            solid.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to library", tint = c.text) }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Open contents", onClick = onContents).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(s.title, fontFamily = TiroSanskrit, fontSize = 18.sp, lineHeight = 24.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val chapter = fv.chapter.titleEn?.let { " · $it" }.orEmpty()
                Text(fv.verse.id + chapter, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onBookmark) {
                Icon(if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, if (bookmarked) "Remove bookmark" else "Bookmark verse ${fv.verse.id}", tint = if (bookmarked) c.accent else c.text)
            }
        }
    }

    AnimatedVisibility(visible, Modifier.align(Alignment.BottomCenter), enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
        Column(solid.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).padding(horizontal = 12.dp, vertical = 6.dp)) {
            val place: @Composable RowScope.() -> Unit = {
                Text(fv.verse.id, fontSize = 13.sp, color = c.text, fontWeight = FontWeight.Medium, modifier = Modifier.width(52.dp).padding(start = 8.dp), maxLines = 1)
                ThinSlider(
                    (scrub ?: current).toFloat(), 0f..flat.lastIndex.coerceAtLeast(1).toFloat(),
                    Modifier.weight(1f).semantics { contentDescription = "Place in the text"; stateDescription = "Verse ${fv.verse.id}" },
                    onDone = { scrub?.let(onJump); scrub = null },
                ) { scrub = it.roundToInt() }
                val pct = if (flat.size > 1) 100 * fv.index / (flat.size - 1) else 100
                Text("$pct%", fontSize = 13.sp, color = c.muted, modifier = Modifier.width(48.dp).padding(start = 12.dp), maxLines = 1)
            }
            val tools: @Composable RowScope.() -> Unit = {
                IconButton(onContents) { Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, "Contents and bookmarks", tint = c.text) }
                if (narrow) Spacer(Modifier.weight(1f))
                else ModePicker(settings.mode, if (wide) Modifier.width(230.dp) else Modifier.weight(1f)) { m -> onChange { it.copy(mode = m) } }
                Spacer(Modifier.width(6.dp))
                Toggle("ā", "Roman letters", settings.showRoman) { onChange { it.copy(showRoman = !it.showRoman) } }
                if (hasEn) Toggle("En", "English translation", settings.showEnglish) { onChange { it.copy(showEnglish = !it.showEnglish) } }
                if (hasHi) Toggle("हि", "Hindi translation", settings.showHindi) { onChange { it.copy(showHindi = !it.showHindi) } }
                IconButton(onSettings) { Icon(Icons.Outlined.TextFields, "Text and theme", tint = c.text) }
            }
            if (wide) Row(verticalAlignment = Alignment.CenterVertically) { place(); tools() }
            else {
                Row(verticalAlignment = Alignment.CenterVertically) { place() }
                if (narrow) ModePicker(settings.mode, Modifier.fillMaxWidth()) { m -> onChange { it.copy(mode = m) } }
                Row(verticalAlignment = Alignment.CenterVertically) { tools() }
            }
        }
    }
}

@Composable
fun ModePicker(mode: ReadingMode, modifier: Modifier = Modifier, onPick: (ReadingMode) -> Unit) {
    val c = LocalReaderColors.current
    Segments(ReadingMode.entries, mode, { it.label }, modifier, background = c.background, onPick = onPick)
}

@Composable
fun <T> Segments(items: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, background: androidx.compose.ui.graphics.Color = LocalReaderColors.current.background, onPick: (T) -> Unit) {
    val c = LocalReaderColors.current
    Row(modifier.clip(RoundedCornerShape(10.dp)).background(background).padding(3.dp).selectableGroup()) {
        items.forEach { m ->
            val on = m == selected
            Box(
                Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(8.dp)).background(if (on) c.accent else background)
                    .selectable(on, role = Role.RadioButton) { onPick(m) },
                contentAlignment = Alignment.Center,
            ) { Text(label(m), fontSize = 14.sp, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, color = if (on) c.onAccent else c.text, maxLines = 1) }
        }
    }
}

@Composable
private fun Toggle(label: String, description: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalReaderColors.current
    Box(Modifier.size(width = 44.dp, height = 48.dp).toggleable(on, role = Role.Switch) { onClick() }.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(if (on) c.accent else c.surface), contentAlignment = Alignment.Center) {
            Text(label, fontFamily = TiroSanskrit, fontSize = 18.sp, color = if (on) c.onAccent else c.text)
        }
    }
}

/** A quiet slider: thin track, round thumb, no ticks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThinSlider(value: Float, range: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier, onDone: (() -> Unit)? = null, onChange: (Float) -> Unit) {
    val c = LocalReaderColors.current
    Slider(
        value = value, onValueChange = onChange, valueRange = range, modifier = modifier, onValueChangeFinished = onDone,
        thumb = { Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(16.dp).background(c.accent, CircleShape)) } },
        track = { st ->
            val f = ((st.value - st.valueRange.start) / (st.valueRange.endInclusive - st.valueRange.start)).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(c.text.copy(alpha = 0.22f))) {
                Box(Modifier.fillMaxWidth(f).height(3.dp).background(c.accent))
            }
        },
    )
}
