package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = IfDarkPrimary,
    onPrimary = Color.Black,
    primaryContainer = IfDarkPrimaryContainer,
    onPrimaryContainer = IfDarkOnPrimaryContainer,
    secondary = IfTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = IfDarkSurfaceVariant,
    onSecondaryContainer = IfDarkTextPrimary,
    background = IfDarkBackground,
    onBackground = IfDarkTextPrimary,
    surface = IfDarkSurface,
    onSurface = IfDarkTextPrimary,
    surfaceVariant = IfDarkSurfaceVariant,
    onSurfaceVariant = IfDarkTextSecondary,
    outline = IfDarkBorder,
    error = IfError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = IfEmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = IfEmeraldContainer,
    onPrimaryContainer = IfOnEmeraldContainer,
    secondary = IfTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = IfTealContainer,
    onSecondaryContainer = IfOnTealContainer,
    background = IfSlateBackground,
    onBackground = IfTextPrimary,
    surface = IfSurfaceLight,
    onSurface = IfTextPrimary,
    surfaceVariant = IfSurfaceVariant,
    onSurfaceVariant = IfTextSecondary,
    outline = IfBorderLight,
    error = IfError,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Use our brand colors for cohesive IF identity
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
