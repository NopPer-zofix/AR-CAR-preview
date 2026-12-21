package com.driveview.ar.core.designsystem

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF0B1220)
private val Blue = Color(0xFF2457F5)
private val Lime = Color(0xFFC6F432)
private val Background = Color(0xFFF3F5F9)
private val PaleBlue = Color(0xFFDCE5FF)
private val Slate = Color(0xFF4A5568)
private val Border = Color(0xFF7A8599)
private val Divider = Color(0xFFD5DBE6)

internal val DriveViewColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = PaleBlue,
    onPrimaryContainer = Navy,
    secondary = Navy,
    onSecondary = Color.White,
    secondaryContainer = PaleBlue,
    onSecondaryContainer = Navy,
    tertiary = Lime,
    onTertiary = Navy,
    tertiaryContainer = Lime,
    onTertiaryContainer = Navy,
    background = Background,
    onBackground = Navy,
    surface = Background,
    onSurface = Navy,
    surfaceVariant = Divider,
    onSurfaceVariant = Slate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = Border,
    outlineVariant = Divider
)
