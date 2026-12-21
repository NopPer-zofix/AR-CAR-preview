package com.driveview.ar.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun DriveViewTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DriveViewColors, typography = DriveViewTypography, content = content)
}
