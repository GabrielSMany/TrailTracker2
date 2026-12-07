package pl.trailtracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Paleta z mockupu (Figma)
val Forest = Color(0xFF2F6B55)
val ForestDark = Color(0xFF1F4A3B)
val Moss = Color(0xFF3F6E3F)
val Sage = Color(0xFFEEF3EE)
val SageTrack = Color(0xFFD5E2D9)
val Ember = Color(0xFFEC7A3B)
val Ink = Color(0xFF1D2A24)
val InkMuted = Color(0xFF6B7A72)

@Immutable
data class TrailColors(
    val accent: Color,
    val track: Color,
    val muted: Color,
    val ring: Color,
    val card: Color,
)

val LocalTrailColors = staticCompositionLocalOf {
    TrailColors(accent = Ember, track = SageTrack, muted = InkMuted, ring = Moss, card = Color.White)
}

private val LightScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E8DC),
    onPrimaryContainer = ForestDark,
    secondary = Ember,
    onSecondary = Color.White,
    background = Sage,
    onBackground = Ink,
    surface = Sage,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE3EBE5),
    onSurfaceVariant = InkMuted,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color.White,
    outline = Color(0xFFD6DFD9),
    outlineVariant = Color(0xFFE2E9E4),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF7FC3A4),
    onPrimary = Color(0xFF0C2A1F),
    primaryContainer = Color(0xFF235142),
    onPrimaryContainer = Color(0xFFCDEBDC),
    secondary = Color(0xFFF29A66),
    onSecondary = Color(0xFF3A1600),
    background = Color(0xFF101713),
    onBackground = Color(0xFFE1E9E3),
    surface = Color(0xFF101713),
    onSurface = Color(0xFFE1E9E3),
    surfaceVariant = Color(0xFF26302B),
    onSurfaceVariant = Color(0xFFA6B4AC),
    surfaceContainer = Color(0xFF1A231E),
    surfaceContainerLow = Color(0xFF1A231E),
    surfaceContainerHigh = Color(0xFF202A24),
    outline = Color(0xFF34403A),
    outlineVariant = Color(0xFF2A342F),
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp),
)

/** themeMode: 0 systemowy, 1 jasny, 2 ciemny. */
@Composable
fun TrailTrackerTheme(themeMode: Int = 0, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val scheme = if (dark) DarkScheme else LightScheme
    val trailColors = if (dark) {
        TrailColors(accent = Color(0xFFF29A66), track = Color(0xFF2C3832), muted = Color(0xFFA6B4AC), ring = Color(0xFF8FD0A0), card = Color(0xFF1A231E))
    } else {
        TrailColors(accent = Ember, track = SageTrack, muted = InkMuted, ring = Moss, card = Color.White)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalTrailColors provides trailColors) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}

object TrailTheme {
    val colors: TrailColors
        @Composable get() = LocalTrailColors.current
}
