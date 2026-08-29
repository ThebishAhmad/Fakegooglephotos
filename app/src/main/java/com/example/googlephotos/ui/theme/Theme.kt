package com.example.googlephotos.ui.theme

import android.app.Activity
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
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = GoogleBlueLight,
    onPrimary = GoogleDarkSurface,
    primaryContainer = GoogleBlue,
    onPrimaryContainer = GoogleLightSurface,
    secondary = GoogleBlueLight,
    secondaryContainer = Color(0xFF004A77),
    onSecondaryContainer = Color(0xFFC2E7FF),
    tertiary = GoogleYellow,
    background = GoogleDarkSurface,
    onBackground = GoogleDarkOnSurface,
    surface = GoogleDarkSurface,
    onSurface = GoogleDarkOnSurface,
    surfaceVariant = GoogleDarkSurfaceContainer,
    onSurfaceVariant = GoogleDarkOnSurfaceVariant,
    surfaceContainer = GoogleDarkSurfaceContainer,
    surfaceContainerHigh = GoogleDarkSurfaceContainerHigh,
    surfaceContainerLow = GoogleDarkSurfaceContainerLow,
    outline = GoogleDarkOutline,
    outlineVariant = GoogleDarkOutlineVariant
)

private val LightColorScheme = lightColorScheme(
    primary = GoogleBlue,
    onPrimary = Color.White,
    primaryContainer = GoogleBlueContainer,
    onPrimaryContainer = GoogleOnBlueContainer,
    secondary = GoogleBlue,
    secondaryContainer = GoogleBlueContainer,
    onSecondaryContainer = GoogleOnBlueContainer,
    tertiary = GoogleYellow,
    background = GoogleLightSurface,
    onBackground = GoogleLightOnSurface,
    surface = GoogleLightSurface,
    onSurface = GoogleLightOnSurface,
    surfaceVariant = GoogleLightSurfaceContainer,
    onSurfaceVariant = GoogleLightOnSurfaceVariant,
    surfaceContainer = GoogleLightSurfaceContainer,
    surfaceContainerHigh = GoogleLightSurfaceContainerHigh,
    surfaceContainerLow = GoogleLightSurfaceContainerLow,
    outline = GoogleLightOutline,
    outlineVariant = GoogleLightOutlineVariant
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp), // Cards / Thumbnails
    large = RoundedCornerShape(24.dp),  // Large Cards
    extraLarge = RoundedCornerShape(28.dp) // Modals, Bottom Sheets, Floating Nav Pills
)

@Composable
fun GooglePhotosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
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
        shapes = AppShapes,
        content = content
    )
}