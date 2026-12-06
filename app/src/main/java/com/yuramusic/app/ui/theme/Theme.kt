package com.yuramusic.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.yuramusic.app.data.model.ThemeMode

private val BrandPurple = Color(0xFF6C3CE0)
private val BrandPurpleDark = Color(0xFFB39DFF)
private val AccentTeal = Color(0xFF00BFA5)

private val LightColors = lightColorScheme(
    primary = BrandPurple,
    secondary = AccentTeal,
    tertiary = Color(0xFFFF6D6D),
)

private val DarkColors = darkColorScheme(
    primary = BrandPurpleDark,
    secondary = Color(0xFF64CCC5),
    tertiary = Color(0xFFFF9A9A),
)

private val AppTypography = Typography()

@Composable
fun YuraMusicTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
