package com.uniccomj.jivana.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val JivanaColorScheme = lightColorScheme(
    primary = JivanaPrimary,
    onPrimary = JivanaOnPrimary,
    primaryContainer = JivanaPrimaryContainer,
    onPrimaryContainer = JivanaOnPrimaryContainer,
    secondary = JivanaSecondary,
    onSecondary = JivanaOnSecondary,
    secondaryContainer = JivanaSecondaryContainer,
    onSecondaryContainer = JivanaOnSecondaryContainer,
    tertiary = JivanaTertiary,
    onTertiary = JivanaOnTertiary,
    tertiaryContainer = JivanaTertiaryContainer,
    onTertiaryContainer = JivanaOnTertiaryContainer,
    background = JivanaSurface,
    onBackground = JivanaOnSurface,
    surface = JivanaSurface,
    onSurface = JivanaOnSurface,
    surfaceVariant = JivanaSurfaceContainerHighest,
    onSurfaceVariant = JivanaOnSurfaceVariant,
    error = JivanaError,
    onError = JivanaOnError,
    errorContainer = JivanaErrorContainer,
    onErrorContainer = JivanaError,
    outline = JivanaOutline,
    outlineVariant = JivanaOutlineVariant,
    surfaceTint = JivanaPrimary,
    inverseSurface = JivanaOnSurface,
    inverseOnSurface = JivanaSurface,
    inversePrimary = JivanaPrimaryContainer,
    scrim = Color.Black,
    surfaceBright = JivanaSurface,
    surfaceDim = JivanaSurfaceContainerHighest,
    surfaceContainerLowest = JivanaSurfaceContainerLowest,
    surfaceContainerLow = JivanaSurfaceContainerLow,
    surfaceContainer = JivanaSurfaceContainer,
    surfaceContainerHigh = JivanaSurfaceContainerHigh,
    surfaceContainerHighest = JivanaSurfaceContainerHighest,
    primaryFixed = JivanaPrimaryContainer,
    primaryFixedDim = JivanaPrimaryContainer,
    onPrimaryFixed = JivanaOnPrimaryContainer,
    onPrimaryFixedVariant = JivanaOnPrimaryContainer,
    secondaryFixed = JivanaSecondaryContainer,
    secondaryFixedDim = JivanaSecondaryContainer,
    onSecondaryFixed = JivanaOnSecondaryContainer,
    onSecondaryFixedVariant = JivanaOnSecondaryContainer,
    tertiaryFixed = JivanaTertiaryContainer,
    tertiaryFixedDim = JivanaTertiaryContainer,
    onTertiaryFixed = JivanaOnTertiaryContainer,
    onTertiaryFixedVariant = JivanaOnTertiaryContainer
)

@Composable
fun JivanaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JivanaColorScheme,
        typography = JivanaTypography,
        shapes = JivanaShapes,
        content = content
    )
}
