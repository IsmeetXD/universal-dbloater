package com.uad.android.ui.theme

import android.os.Build
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = UadPrimary,
    onPrimary = UadOnPrimary,
    primaryContainer = UadPrimaryContainer,
    onPrimaryContainer = UadOnPrimaryContainer,
    secondary = UadSecondary,
    onSecondary = UadOnSecondary,
    secondaryContainer = UadSecondaryContainer,
    onSecondaryContainer = UadOnSecondaryContainer,
    tertiary = UadTertiary,
    onTertiary = UadOnTertiary,
    tertiaryContainer = UadTertiaryContainer,
    onTertiaryContainer = UadOnTertiaryContainer,
    error = UadError,
    onError = UadOnError,
    errorContainer = UadErrorContainer,
    onErrorContainer = UadOnErrorContainer,
    background = UadLightSurface,
    onBackground = UadLightOnSurface,
    surface = UadLightSurface,
    onSurface = UadLightOnSurface,
    surfaceVariant = UadLightSurfaceVariant,
    onSurfaceVariant = UadLightOnSurfaceVariant,
    surfaceContainerLowest = UadLightSurfaceContainerLowest,
    surfaceContainerLow = UadLightSurfaceContainerLow,
    surfaceContainer = UadLightSurfaceContainer,
    surfaceContainerHigh = UadLightSurfaceContainerHigh,
    surfaceContainerHighest = UadLightSurfaceContainerHighest,
    outline = UadLightOutline,
    outlineVariant = UadLightOutlineVariant
)

private val DarkColors = darkColorScheme(
    primary = UadDarkPrimary,
    onPrimary = UadDarkOnPrimary,
    primaryContainer = UadDarkPrimaryContainer,
    onPrimaryContainer = UadDarkOnPrimaryContainer,
    secondary = UadDarkSecondary,
    onSecondary = UadDarkOnSecondary,
    secondaryContainer = UadDarkSecondaryContainer,
    onSecondaryContainer = UadDarkOnSecondaryContainer,
    tertiary = UadTertiaryContainer,
    onTertiary = UadOnTertiaryContainer,
    error = UadErrorContainer,
    onError = UadOnErrorContainer,
    background = UadDarkSurface,
    onBackground = UadDarkOnSurface,
    surface = UadDarkSurface,
    onSurface = UadDarkOnSurface,
    surfaceVariant = UadDarkSurfaceVariant,
    onSurfaceVariant = UadDarkOnSurfaceVariant,
    surfaceContainerLowest = UadDarkSurfaceContainerLowest,
    surfaceContainerLow = UadDarkSurfaceContainerLow,
    surfaceContainer = UadDarkSurfaceContainer,
    surfaceContainerHigh = UadDarkSurfaceContainerHigh,
    surfaceContainerHighest = UadDarkSurfaceContainerHighest,
    outline = UadDarkOutline,
    outlineVariant = UadDarkOutlineVariant
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UadExpressiveTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = UadTypography,
        content = content
    )
}
