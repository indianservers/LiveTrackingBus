package com.indianservers.parentbustracker.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = ParentBlue,
    secondary = ParentTeal,
    background = ParentSurface,
    surface = ParentSurface,
)

@Composable
fun ParentBusTrackerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = AppTypography,
        content = content,
    )
}
