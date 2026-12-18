package org.sanatan.reader.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sanatan.reader.data.FlatVerse
import org.sanatan.reader.data.ReaderFont
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.ReaderTheme
import org.sanatan.reader.data.ReadingMode
import org.sanatan.reader.data.Scripture
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(s: ReaderSettings, hasEn: Boolean, hasHi: Boolean, onChange: (ReaderSettings) -> Unit, onDismiss: () -> Unit) {
    val c = LocalReaderColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionLabel("Reading mode")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ReadingMode.entries.forEachIndexed { i, m ->
                    SegmentedButton(
                        selected = s.mode == m,
                        onClick = { onChange(s.copy(mode = m)) },
                        shape = SegmentedButtonDefaults.itemShape(i, ReadingMode.entries.size),
                        colors = SegmentedButtonDefaults.colors(activeContainerColor = c.accent.copy(alpha = 0.2f), activeContentColor = c.text, inactiveContainerColor = c.surface, inactiveContentColor = c.muted),
                    ) { Text(m.label) }
                }
            }

            SectionLabel("Theme")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderTheme.entries.forEach { t ->
                    val tc = t.colors()
                    FilterChip(
                        selected = s.theme == t,
                        onClick = { onChange(s.copy(theme = t)) },
                        label = { Text(t.label, color = tc.text) },
                        colors = FilterChipDefaults.filterChipColors(containerColor = tc.background, selectedContainerColor = tc.background),
                        border = FilterChipDefaults.filterChipBorder(true, s.theme == t, borderColor = c.divider, selectedBorderColor = c.accent, selectedBorderWidth = 2.dp),
                    )
                }
            }

            SectionLabel("Font")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderFont.entries.forEach { f ->
                    FilterChip(
                        selected = s.font == f,
                        onClick = { onChange(s.copy(font = f)) },
                        label = {
                            Column(Modifier.padding(vertical = 4.dp)) {
                                Text("धर्मक्षेत्रे", fontFamily = f.family(), fontSize = 18.sp, color = c.text)
                                Text(f.label, fontSize = 11.sp, color = c.muted)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.accent.copy(alpha = 0.18f)),
                    )
                }
            }

            LabeledSlider("Font size", "${s.fontSize.toInt()} sp", s.fontSize, 14f..44f, 29) { onChange(s.copy(fontSize = it)) }
            LabeledSlider("Line height", String.format(Locale.US, "%.1f×", s.lineHeight), s.lineHeight, 1.2f..2.6f, 13) { onChange(s.copy(lineHeight = it)) }
            LabeledSlider("Letter spacing", String.format(Locale.US, "%+.2f", s.letterSpacing), s.letterSpacing, -0.05f..0.25f, 5) { onChange(s.copy(letterSpacing = it)) }
            LabeledSlider("Text width", "${(s.textWidth * 100).toInt()}%", s.textWidth, 0.6f..1f, 7) { onChange(s.copy(textWidth = it)) }

            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
            if (hasEn) SwitchRow("English translation", s.showEnglish) { onChange(s.copy(showEnglish = it)) }
            if (hasHi) SwitchRow("Hindi translation (हिन्दी)", s.showHindi) { onChange(s.copy(showHindi = it)) }
            SwitchRow("Verse numbers", s.showVerseNumbers) { onChange(s.copy(showVerseNumbers = it)) }

            TextButton(onClick = { onChange(ReaderSettings(mode = s.mode, showEnglish = s.showEnglish, showHindi = s.showHindi)) }, modifier = Modifier.align(Alignment.End)) {
                Text("Reset text style", color = c.accent)
            }
        }
    }
}

@Composable
private fun SectionLabel(t: String) {
    Text(t, style = MaterialTheme.typography.labelLarge, color = LocalReaderColors.current.muted, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun LabeledSlider(label: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit) {
    val c = LocalReaderColors.current
    Column {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = c.muted, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelLarge, color = c.text)
        }
        Slider(
            value = v, onValueChange = onChange, valueRange = range, steps = steps,
            colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.divider, activeTickColor = c.accent.copy(alpha = 0f), inactiveTickColor = c.accent.copy(alpha = 0f)),
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalReaderColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = c.text, modifier = Modifier.weight(1f))
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = c.background))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterSheet(s: Scripture, flat: List<FlatVerse>, current: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val c = LocalReaderColors.current
    val starts = flat.filter { it.firstInChapter }.map { it.index }
    val currentChapter = flat.getOrNull(current)?.chapterIndex ?: 0
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentChapter - 1).coerceAtLeast(0))
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surface) {
        Text("Chapters", style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        LazyColumn(state = listState, modifier = Modifier.navigationBarsPadding()) {
            itemsIndexed(s.chapters) { ci, ch ->
                val selected = ci == currentChapter
                Column {
                    ListItem(
                        headlineContent = { Text(ch.title, fontFamily = NotoSerifDeva, fontSize = 18.sp, color = if (selected) c.accent else c.text) },
                        supportingContent = { Text(listOfNotNull(ch.titleEn, "${ch.verses.size} verses").joinToString(" · "), color = c.muted) },
                        leadingContent = { Text("${ch.number}", color = c.muted, modifier = Modifier.width(28.dp)) },
                        colors = ListItemDefaults.colors(containerColor = c.surface),
                        modifier = Modifier.clickable { onPick(starts[ci]) }.padding(horizontal = 8.dp),
                    )
                    // Verse shortcuts for the chapter the reader is in.
                    if (selected) {
                        FlowRow(Modifier.padding(start = 72.dp, end = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ch.verses.forEachIndexed { vi, v ->
                                val idx = starts[ci] + vi
                                FilterChip(
                                    selected = idx == current, onClick = { onPick(idx) },
                                    label = { Text(v.id.substringAfterLast('.'), fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.accent.copy(alpha = 0.2f)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
