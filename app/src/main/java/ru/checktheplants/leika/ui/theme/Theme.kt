package ru.checktheplants.leika.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F6B47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9EFEA),
    onPrimaryContainer = Color(0xFF2F6B47),
    secondary = Color(0xFF1F6E73),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9EFEA),
    onSecondaryContainer = Color(0xFF2F6B47),
    tertiary = Color(0xFF1F6E73),
    onTertiary = Color.White,
    background = Color(0xFFFAF8F5),
    onBackground = Color(0xFF2D2D2D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2D2D2D),
    surfaceVariant = Color(0xFFF5F3EF),
    onSurfaceVariant = Color(0xFF686C66),
    outline = Color(0xFFE5E5DF),
    outlineVariant = Color(0xFFE5E5DF),
    error = Color(0xFFB3352C),
    onError = Color.White,
    errorContainer = Color(0xFFFCF0EF),
    onErrorContainer = Color(0xFFB3352C)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA5C0AE),
    onPrimary = Color(0xFF10301F),
    primaryContainer = Color(0xFF24332B),
    onPrimaryContainer = Color(0xFFA5C0AE),
    secondary = Color(0xFF7FD1A0),
    onSecondary = Color(0xFF10301F),
    secondaryContainer = Color(0xFF24332B),
    onSecondaryContainer = Color(0xFFA5C0AE),
    tertiary = Color(0xFFA5C0AE),
    onTertiary = Color(0xFF0C0D10),
    background = Color(0xFF0C0D10),
    onBackground = Color(0xFFF4F5F4),
    surface = Color(0xFF191A1F),
    onSurface = Color(0xFFF4F5F4),
    surfaceVariant = Color(0xFF222329),
    onSurfaceVariant = Color(0xFFA7AAA8),
    outline = Color(0xFF303238),
    outlineVariant = Color(0xFF303238),
    error = Color(0xFFFFB7B7),
    onError = Color(0xFF3A1210),
    errorContainer = Color(0xFF482A2C),
    onErrorContainer = Color(0xFFFFB7B7)
)

@Composable
fun LeikaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = LeikaTypography,
        content = content
    )
}
