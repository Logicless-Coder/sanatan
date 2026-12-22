package org.sanatan.reader.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import org.sanatan.reader.R
import org.sanatan.reader.data.ReaderFont
import org.sanatan.reader.data.ReaderTheme

@Immutable
data class ReaderColors(
    val background: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val divider: Color,
    val isDark: Boolean,
) {
    /** Text and icons drawn on [accent]. */
    val onAccent: Color get() = if (isDark) Color(0xFF1A1510) else Color.White
}

fun ReaderTheme.colors(): ReaderColors = when (this) {
    // Accents follow the scribes: red ochre (gairika) on pale paper, gold on indigo-dyed paper.
    ReaderTheme.Light -> ReaderColors(Color(0xFFFCFCFA), Color(0xFFF1F0EC), Color(0xFF191815), Color(0xFF66635C), Color(0xFFB3261E), Color(0x1F000000), false)
    ReaderTheme.Sepia -> ReaderColors(Color(0xFFF4E9D2), Color(0xFFE9DBBD), Color(0xFF32271A), Color(0xFF6E5D46), Color(0xFF9C2A14), Color(0x24000000), false)
    ReaderTheme.Nila -> ReaderColors(Color(0xFF14203A), Color(0xFF1E2D4E), Color(0xFFEDE4CC), Color(0xFFA3AEC6), Color(0xFFE5B95F), Color(0x2EFFFFFF), true)
    ReaderTheme.Dark -> ReaderColors(Color(0xFF1C1D1F), Color(0xFF292A2D), Color(0xFFDDDAD3), Color(0xFF9D9A93), Color(0xFFEF8F7A), Color(0x2BFFFFFF), true)
    ReaderTheme.Black -> ReaderColors(Color(0xFF000000), Color(0xFF17181A), Color(0xFFCFCCC5), Color(0xFF908D86), Color(0xFFE5826C), Color(0x2EFFFFFF), true)
}

val NotoSerifDeva = FontFamily(Font(R.font.noto_serif_devanagari))
val NotoSansDeva = FontFamily(Font(R.font.noto_sans_devanagari))
val TiroSanskrit = FontFamily(Font(R.font.tiro_devanagari_sanskrit))
val Martel = FontFamily(Font(R.font.martel))

fun ReaderFont.family(): FontFamily = when (this) {
    ReaderFont.NotoSerif -> NotoSerifDeva
    ReaderFont.TiroSanskrit -> TiroSanskrit
    ReaderFont.NotoSans -> NotoSansDeva
    ReaderFont.Martel -> Martel
}

val LocalReaderColors = staticCompositionLocalOf { ReaderTheme.Sepia.colors() }

@Composable
fun SanatanTheme(theme: ReaderTheme, content: @Composable () -> Unit) {
    val c = theme.colors()
    val scheme = if (c.isDark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.onAccent, background = c.background, onBackground = c.text,
            surface = c.background, onSurface = c.text, surfaceVariant = c.surface, onSurfaceVariant = c.muted,
            surfaceContainer = c.surface, surfaceContainerLow = c.surface, surfaceContainerHigh = c.surface,
            secondaryContainer = c.accent.copy(alpha = 0.25f), onSecondaryContainer = c.text, outline = c.muted,
            outlineVariant = c.divider,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.onAccent, background = c.background, onBackground = c.text,
            surface = c.background, onSurface = c.text, surfaceVariant = c.surface, onSurfaceVariant = c.muted,
            surfaceContainer = c.surface, surfaceContainerLow = c.surface, surfaceContainerHigh = c.surface,
            secondaryContainer = c.accent.copy(alpha = 0.18f), onSecondaryContainer = c.text, outline = c.muted,
            outlineVariant = c.divider,
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalReaderColors provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
