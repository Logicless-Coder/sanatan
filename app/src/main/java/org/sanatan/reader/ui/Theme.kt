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
)

fun ReaderTheme.colors(): ReaderColors = when (this) {
    ReaderTheme.Light -> ReaderColors(Color(0xFFFFFFFF), Color(0xFFF5F2EC), Color(0xFF1D1B18), Color(0xFF6B655C), Color(0xFF9A3412), Color(0x1F000000), false)
    ReaderTheme.Sepia -> ReaderColors(Color(0xFFF6EEDC), Color(0xFFEDE2CA), Color(0xFF3B2F23), Color(0xFF7A6A55), Color(0xFF8B3A0F), Color(0x22000000), false)
    ReaderTheme.Dark -> ReaderColors(Color(0xFF1C1B1A), Color(0xFF282624), Color(0xFFE6E1D6), Color(0xFFA39C90), Color(0xFFF0A35E), Color(0x26FFFFFF), true)
    ReaderTheme.Black -> ReaderColors(Color(0xFF000000), Color(0xFF141414), Color(0xFFD9D4C9), Color(0xFF8E887E), Color(0xFFE8924A), Color(0x22FFFFFF), true)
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
            primary = c.accent, onPrimary = Color.Black, background = c.background, onBackground = c.text,
            surface = c.background, onSurface = c.text, surfaceVariant = c.surface, onSurfaceVariant = c.muted,
            surfaceContainer = c.surface, surfaceContainerLow = c.surface, surfaceContainerHigh = c.surface,
            secondaryContainer = c.accent.copy(alpha = 0.25f), onSecondaryContainer = c.text, outline = c.muted,
            outlineVariant = c.divider,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = Color.White, background = c.background, onBackground = c.text,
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
