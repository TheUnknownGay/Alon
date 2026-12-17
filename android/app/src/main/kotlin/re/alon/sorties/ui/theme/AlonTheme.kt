package re.alon.sorties.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import re.alon.sorties.domain.model.ThemeMode

private val CoralVolcanic = Color(0xFFD94E2E)
private val CoralLight = Color(0xFFFFB5A3)
private val LagoonTeal = Color(0xFF0E7C7B)
private val LagoonLight = Color(0xFF7ADAD8)
private val PitonEmerald = Color(0xFF2E6F40)
private val WarmSand = Color(0xFFFBF8F3)
private val WarmSurface = Color(0xFFF4EFE7)
private val BasaltDark = Color(0xFF101415)
private val BasaltSurface = Color(0xFF181E20)

private val AlonLightColors = lightColorScheme(
    primary = CoralVolcanic,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD2),
    onPrimaryContainer = Color(0xFF3E0A00),
    secondary = LagoonTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC5F0EF),
    onSecondaryContainer = Color(0xFF002020),
    tertiary = PitonEmerald,
    onTertiary = Color.White,
    background = WarmSand,
    onBackground = Color(0xFF1C1B18),
    surface = WarmSand,
    onSurface = Color(0xFF1C1B18),
    surfaceVariant = WarmSurface,
    onSurfaceVariant = Color(0xFF4F4942),
    outline = Color(0xFF81796F),
    error = Color(0xFFBA1A1A)
)

private val AlonDarkColors = darkColorScheme(
    primary = CoralLight,
    onPrimary = Color(0xFF5F1402),
    primaryContainer = Color(0xFF8E240A),
    onPrimaryContainer = Color(0xFFFFDAD2),
    secondary = LagoonLight,
    onSecondary = Color(0xFF003737),
    secondaryContainer = Color(0xFF004F4F),
    onSecondaryContainer = Color(0xFF9DF2F0),
    tertiary = Color(0xFF95D5A6),
    onTertiary = Color(0xFF063918),
    background = BasaltDark,
    onBackground = Color(0xFFEBE6DF),
    surface = BasaltDark,
    onSurface = Color(0xFFEBE6DF),
    surfaceVariant = BasaltSurface,
    onSurfaceVariant = Color(0xFFC7C0B6),
    outline = Color(0xFF8E877E),
    error = Color(0xFFFFB4AB)
)

private val AlonTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun AlonTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (isDark) AlonDarkColors else AlonLightColors,
        typography = AlonTypography,
        content = content
    )
}
