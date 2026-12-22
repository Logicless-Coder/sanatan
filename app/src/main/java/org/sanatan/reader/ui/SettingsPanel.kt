package org.sanatan.reader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.sanatan.reader.data.ReaderFont
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.ReaderTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Text and theme controls. It covers only part of the page and has no dimming, so every change can be
 * seen on the text behind it. In landscape it sits at the side.
 */
@Composable
fun BoxWithConstraintsScope.SettingsPanel(visible: Boolean, s: ReaderSettings, wide: Boolean, onChange: ((ReaderSettings) -> ReaderSettings) -> Unit, onDismiss: () -> Unit) {
    val c = LocalReaderColors.current
    BackHandler(visible, onDismiss)
    val swallow = Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {}
    if (wide) AnimatedVisibility(visible, Modifier.align(Alignment.CenterEnd), enter = fadeIn() + slideInHorizontally { it / 3 }, exit = fadeOut() + slideOutHorizontally { it / 3 }) {
        Controls(
            s, onChange,
            Modifier.fillMaxHeight().background(c.surface).then(swallow).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)).width(340.dp),
        )
    } else AnimatedVisibility(visible, Modifier.align(Alignment.BottomCenter), enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut() + slideOutVertically { it / 3 }) {
        Controls(
            s, onChange,
            Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(max = maxHeight * 0.56f).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(c.surface).then(swallow)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
        )
    }
}

@Composable
private fun Controls(s: ReaderSettings, onChange: ((ReaderSettings) -> ReaderSettings) -> Unit, modifier: Modifier) {
    val c = LocalReaderColors.current
    Column(modifier.semantics { paneTitle = "Text and theme" }.verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderTheme.entries.forEach { t ->
                val tc = t.colors()
                val on = s.theme == t
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(tc.background)
                        .border(if (on) 2.dp else 1.dp, if (on) c.accent else c.muted.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .selectable(on, role = Role.RadioButton) { onChange { it.copy(theme = t) } }.padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("अ", fontFamily = TiroSanskrit, fontSize = 20.sp, lineHeight = 26.sp, color = tc.accent)
                    Text(t.label, fontSize = 12.sp, lineHeight = 16.sp, color = tc.text, maxLines = 1)
                }
            }
        }
        Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderFont.entries.forEach { f ->
                val on = s.font == f
                Column(
                    Modifier.clip(RoundedCornerShape(10.dp)).border(if (on) 2.dp else 1.dp, if (on) c.accent else c.muted.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .selectable(on, role = Role.RadioButton) { onChange { it.copy(font = f) } }.padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text("धर्मक्षेत्रे", fontFamily = f.family(), fontSize = 19.sp, lineHeight = 30.sp, color = c.text, maxLines = 1)
                    Text(f.label, fontSize = 12.sp, lineHeight = 16.sp, color = c.muted, maxLines = 1)
                }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 8.dp)) {
            Setting("Size", "${s.fontSize.roundToInt()}", s.fontSize, 14f..44f, 1f) { v -> onChange { it.copy(fontSize = v) } }
            Setting("Line height", String.format(Locale.US, "%.1f", s.lineHeight), s.lineHeight, 1.3f..2.6f, 0.1f) { v -> onChange { it.copy(lineHeight = v) } }
            // Android never spreads the letters of a Devanagari word, since that would break its headline, so this opens the gaps between words.
            Setting("Word spacing", String.format(Locale.US, "%.2f", s.letterSpacing), s.letterSpacing, 0f..0.4f, 0.02f) { v -> onChange { it.copy(letterSpacing = v) } }
            Setting("Text width", "${(s.textWidth * 100).roundToInt()}%", s.textWidth, 0.6f..1f, 0.02f) { v -> onChange { it.copy(textWidth = v) } }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Alignment", fontSize = 14.sp, color = c.text, modifier = Modifier.weight(1f))
                Segments(listOf(false, true), s.centered, { if (it) "Centred" else "Left" }, Modifier.width(190.dp)) { v -> onChange { it.copy(centered = v) } }
            }
            SwitchRow("Verse numbers", s.showVerseNumbers) { v -> onChange { it.copy(showVerseNumbers = v) } }
            SwitchRow("Keep screen on while reading", s.keepScreenOn) { v -> onChange { it.copy(keepScreenOn = v) } }
            TextButton(onClick = {
                onChange { o -> ReaderSettings(mode = o.mode, theme = o.theme, showRoman = o.showRoman, showEnglish = o.showEnglish, showHindi = o.showHindi, keepScreenOn = o.keepScreenOn) }
            }) { Text("Reset text style", color = c.accent) }
        }
    }
}

@Composable
private fun Setting(label: String, shown: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, onChange: (Float) -> Unit) {
    val c = LocalReaderColors.current
    Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = c.text, modifier = Modifier.width(104.dp))
        ThinSlider(value.coerceIn(range), range, Modifier.weight(1f).semantics { contentDescription = "$label $shown" }) { v ->
            val snapped = ((v / step).roundToInt() * step).coerceIn(range)
            if (snapped != value) onChange(snapped)
        }
        Text(shown, fontSize = 14.sp, color = c.muted, modifier = Modifier.width(52.dp).padding(start = 12.dp), maxLines = 1)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalReaderColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = c.text, modifier = Modifier.weight(1f))
        Switch(
            checked, null,
            colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = c.onAccent, uncheckedTrackColor = c.background, uncheckedThumbColor = c.muted, uncheckedBorderColor = c.muted),
        )
    }
}
