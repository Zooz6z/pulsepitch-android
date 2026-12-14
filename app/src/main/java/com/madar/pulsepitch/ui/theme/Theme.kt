package com.madar.pulsepitch.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.chrisbanes.haze.HazeState

val PitchEmerald = Color(0xFF00B87C)
val PitchEmeraldDark = Color(0xFF10D494)
val LiveCrimson = Color(0xFFE53935)
val CardAmber = Color(0xFFF59E0B)
val StatSky = Color(0xFF0EA5E9)

val StadiumObsidian = Color(0xFF070C0A)
val StadiumSurfaceDark = Color(0xFF121C18)
val ChalkCanvasLight = Color(0xFFEEF4F1)
val ChalkSurfaceLight = Color(0xFFFFFFFF)

private val DarkPalette = darkColorScheme(
    primary = PitchEmeraldDark,
    secondary = StatSky,
    tertiary = CardAmber,
    background = StadiumObsidian,
    surface = StadiumSurfaceDark,
    onBackground = Color(0xFFF2F8F5),
    onSurface = Color(0xFFF2F8F5),
    onSurfaceVariant = Color(0xFF9BB4AA),
    error = LiveCrimson
)

private val LightPalette = lightColorScheme(
    primary = PitchEmerald,
    secondary = StatSky,
    tertiary = CardAmber,
    background = ChalkCanvasLight,
    surface = ChalkSurfaceLight,
    onBackground = Color(0xFF0B1B15),
    onSurface = Color(0xFF0B1B15),
    onSurfaceVariant = Color(0xFF4A635A),
    error = LiveCrimson
)

val LocalHazeState = staticCompositionLocalOf<HazeState> {
    error("LocalHazeState not provided")
}

@Composable
fun PulsePitchTheme(
    darkTheme: Boolean,
    hazeState: HazeState,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalHazeState provides hazeState) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkPalette else LightPalette,
            content = content
        )
    }
}
