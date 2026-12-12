package com.sakina.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = SageDark,
    onPrimary = Color.White,
    primaryContainer = SageLight,
    onPrimaryContainer = Ink,
    secondary = Sage,
    onSecondary = Color.White,
    background = Sand,
    onBackground = Ink,
    surface = Color(0xFFFFFCF8),
    onSurface = Ink,
    surfaceVariant = SandDark,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFB9C7C1)
)

private val DarkColors = darkColorScheme(
    primary = SageNight,
    onPrimary = Color(0xFF0F1A16),
    primaryContainer = NightSurface2,
    onPrimaryContainer = NightText,
    secondary = Sage,
    onSecondary = Color.White,
    background = NightBg,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = NightSurface2,
    onSurfaceVariant = NightMuted,
    outline = Color(0xFF4A5A55)
)

@Composable
fun SakinaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Keep Sakina's own calm identity by default; dynamic color off.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
