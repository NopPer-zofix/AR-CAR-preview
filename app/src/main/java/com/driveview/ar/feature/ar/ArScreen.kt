package com.driveview.ar.feature.ar

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.ScreenLayout

@Composable
fun ArScreen(onBack: () -> Unit) {
    ScreenLayout(stringResource(R.string.ar_title), onBack = onBack) {
        Text(stringResource(R.string.coming_soon))
    }
}
