package com.driveview.ar.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.driveview.ar.R

private val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold)
)

private fun TextStyle.manrope(weight: FontWeight) = copy(fontFamily = Manrope, fontWeight = weight)

internal val DriveViewTypography = with(Typography()) {
    Typography(
        displayLarge = displayLarge.manrope(FontWeight.Bold),
        displayMedium = displayMedium.manrope(FontWeight.Bold),
        displaySmall = displaySmall.manrope(FontWeight.Bold),
        headlineLarge = headlineLarge.manrope(FontWeight.Bold),
        headlineMedium = headlineMedium.manrope(FontWeight.Bold),
        headlineSmall = headlineSmall.manrope(FontWeight.Bold),
        titleLarge = titleLarge.manrope(FontWeight.Bold),
        titleMedium = titleMedium.manrope(FontWeight.SemiBold),
        titleSmall = titleSmall.manrope(FontWeight.SemiBold),
        bodyLarge = bodyLarge.manrope(FontWeight.Normal),
        bodyMedium = bodyMedium.manrope(FontWeight.Normal),
        bodySmall = bodySmall.manrope(FontWeight.Normal),
        labelLarge = labelLarge.manrope(FontWeight.SemiBold),
        labelMedium = labelMedium.manrope(FontWeight.SemiBold),
        labelSmall = labelSmall.manrope(FontWeight.SemiBold)
    )
}
