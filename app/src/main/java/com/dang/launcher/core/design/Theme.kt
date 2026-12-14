package com.dang.launcher.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val SeniorLightColorScheme = lightColorScheme(
    primary = SeniorPrimary,
    onPrimary = SeniorOnPrimary,
    background = SeniorBackground,
    onBackground = SeniorTextPrimary,
    surface = SeniorSurfaceWhite,
    onSurface = SeniorTextPrimary,
    surfaceVariant = SeniorHeaderGray,
    onSurfaceVariant = SeniorTextSecondary,
    outline = SeniorOutline
)

/**
 * Material 3 theme tuned for high contrast and senior readability.
 */
@Composable
fun DangLauncherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SeniorLightColorScheme,
        typography = SeniorTypography,
        content = content
    )
}
