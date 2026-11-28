package com.caderno.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF3D5A80),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4F5),
    onPrimaryContainer = Color(0xFF15263D),
    secondary = Color(0xFFD9573A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDBD0),
    onSecondaryContainer = Color(0xFF3B0A00),
    background = Color(0xFFF7F3EA),
    onBackground = Color(0xFF22201C),
    surface = Color(0xFFF7F3EA),
    onSurface = Color(0xFF22201C),
    surfaceVariant = Color(0xFFEAE3D3),
    onSurfaceVariant = Color(0xFF5B564B),
    surfaceContainer = Color(0xFFF1EBDD),
    surfaceContainerLow = Color(0xFFF4EFE3),
    surfaceContainerHigh = Color(0xFFECE5D6),
    outline = Color(0xFFB3AB99),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9EC3E6),
    onPrimary = Color(0xFF0F2A44),
    primaryContainer = Color(0xFF2A4462),
    onPrimaryContainer = Color(0xFFD6E4F5),
    secondary = Color(0xFFFFA48C),
    onSecondary = Color(0xFF4A1200),
    background = Color(0xFF1B1C1E),
    onBackground = Color(0xFFE6E2DA),
    surface = Color(0xFF1B1C1E),
    onSurface = Color(0xFFE6E2DA),
    surfaceVariant = Color(0xFF2C2D30),
    onSurfaceVariant = Color(0xFFC4C0B6),
    surfaceContainer = Color(0xFF232427),
    surfaceContainerLow = Color(0xFF202124),
    surfaceContainerHigh = Color(0xFF2A2B2E),
    outline = Color(0xFF5E5C57),
)

data class PaperColors(val line: Color, val margin: Color, val hint: Color)

val LocalPaper = staticCompositionLocalOf {
    PaperColors(Color(0xFFC9D8EA), Color(0xFFE9A3A3), Color(0xFF9A9384))
}

/** Cores das anotações (índice 0 = papel padrão). */
object NoteColors {
    private val light = listOf(
        Color(0xFFFFFCF5), Color(0xFFFFF1B8), Color(0xFFD9F2D0), Color(0xFFD6E8FA),
        Color(0xFFFADADD), Color(0xFFE7DDF7), Color(0xFFFFE0C2),
    )
    private val dark = listOf(
        Color(0xFF26272A), Color(0xFF4A4220), Color(0xFF26402A), Color(0xFF213649),
        Color(0xFF4A2A31), Color(0xFF3A2F4D), Color(0xFF4A3320),
    )
    /** Cor "forte" para marcadores de caderno. */
    val accents = listOf(
        Color(0xFF8D8778), Color(0xFFE0B21B), Color(0xFF4CAF50), Color(0xFF3D7CC9),
        Color(0xFFE0566E), Color(0xFF8A63D2), Color(0xFFEE8A2E),
    )
    val count get() = light.size

    @Composable
    fun of(index: Int): Color {
        val list = if (isSystemInDarkTheme()) dark else light
        return list[index.coerceIn(0, list.lastIndex)]
    }

    fun accent(index: Int): Color = accents[index.coerceIn(0, accents.lastIndex)]
}

@Composable
fun CadernoTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val paper = if (dark) {
        PaperColors(Color(0xFF34383F), Color(0xFF6A3B3B), Color(0xFF77746C))
    } else {
        PaperColors(Color(0xFFC9D8EA), Color(0xFFE9A3A3), Color(0xFF9A9384))
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors) {
        CompositionLocalProvider(LocalPaper provides paper, content = content)
    }
}
