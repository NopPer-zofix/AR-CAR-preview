package com.driveview.ar.feature.cardetail

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.PrimaryButton
import com.driveview.ar.core.designsystem.ScreenLayout

@Composable
fun CarDetailScreen(onBack: () -> Unit, onViewInAr: () -> Unit) {
    ScreenLayout(stringResource(R.string.car_title), onBack = onBack) {
        Text(stringResource(R.string.coming_soon))
        PrimaryButton(stringResource(R.string.car_view_in_ar), onViewInAr)
    }
}
