package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.prefs.AppPreferences
import com.example.prefs.AppThemeId
import com.example.prefs.CornerStyle

val LocalAppPreferences = staticCompositionLocalOf { AppPreferences() }

private fun buildColorScheme(theme: AppThemeId): ColorScheme {
    val onPrimaryColor = theme.onAccent
    val onSecondaryColor = if (theme.isDark) theme.background else Color.White
    val onTertiaryColor = if (theme.isDark) theme.background else Color.White

    return if (theme.isDark) {
        darkColorScheme(
            primary = theme.primary,
            onPrimary = onPrimaryColor,
            primaryContainer = theme.primaryContainer,
            onPrimaryContainer = theme.primary,
            secondary = theme.secondary,
            onSecondary = onSecondaryColor,
            secondaryContainer = theme.secondaryContainer,
            onSecondaryContainer = theme.secondary,
            tertiary = theme.tertiary,
            onTertiary = onTertiaryColor,
            tertiaryContainer = theme.tertiaryContainer,
            onTertiaryContainer = theme.tertiary,
            background = theme.background,
            onBackground = theme.onBackground,
            surface = theme.surface,
            onSurface = theme.onBackground,
            surfaceVariant = theme.surfaceContainerHigh,
            onSurfaceVariant = theme.onSurfaceVariant,
            surfaceContainerLowest = theme.background,
            surfaceContainerLow = theme.surface,
            surfaceContainer = theme.surfaceContainer,
            surfaceContainerHigh = theme.surfaceContainerHigh,
            surfaceContainerHighest = theme.surfaceContainerHighest,
            outline = theme.outline,
            outlineVariant = theme.outlineVariant,
            error = Color(0xFFFF8A80),
            onError = theme.background
        )
    } else {
        lightColorScheme(
            primary = theme.primary,
            onPrimary = onPrimaryColor,
            primaryContainer = theme.primaryContainer,
            onPrimaryContainer = theme.primary,
            secondary = theme.secondary,
            onSecondary = onSecondaryColor,
            secondaryContainer = theme.secondaryContainer,
            onSecondaryContainer = theme.secondary,
            tertiary = theme.tertiary,
            onTertiary = onTertiaryColor,
            tertiaryContainer = theme.tertiaryContainer,
            onTertiaryContainer = theme.onBackground,
            background = theme.background,
            onBackground = theme.onBackground,
            surface = theme.surface,
            onSurface = theme.onBackground,
            surfaceVariant = theme.surfaceContainerHigh,
            onSurfaceVariant = theme.onSurfaceVariant,
            surfaceContainerLowest = theme.background,
            surfaceContainerLow = theme.surface,
            surfaceContainer = theme.surfaceContainer,
            surfaceContainerHigh = theme.surfaceContainerHigh,
            surfaceContainerHighest = theme.surfaceContainerHighest,
            outline = theme.outline,
            outlineVariant = theme.outlineVariant,
            error = Color(0xFFC62828),
            onError = Color.White
        )
    }
}

private fun buildShapes(cornerStyle: CornerStyle): Shapes {
    val s = cornerStyle.scale
    return Shapes(
        small = RoundedCornerShape((10f * s).dp),
        medium = RoundedCornerShape((16f * s).dp),
        large = RoundedCornerShape((22f * s).dp),
        extraLarge = RoundedCornerShape((28f * s).dp)
    )
}

@Composable
fun BrindisTheme(
    preferences: AppPreferences = AppPreferences(),
    content: @Composable () -> Unit
) {
    val colorScheme = remember(preferences.themeId) { buildColorScheme(preferences.themeId) }
    val typography = remember(preferences.fontStyle) { buildBrindisTypography(preferences.fontStyle) }
    val shapes = remember(preferences.cornerStyle) { buildShapes(preferences.cornerStyle) }

    CompositionLocalProvider(LocalAppPreferences provides preferences) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
