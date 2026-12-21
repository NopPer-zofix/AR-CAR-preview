package com.driveview.ar.feature.recognition

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.ScreenLayout

@Composable
fun RecognitionScreen() {
    ScreenLayout(stringResource(R.string.recognition_title)) {
        Text(stringResource(R.string.coming_soon))
    }
}
