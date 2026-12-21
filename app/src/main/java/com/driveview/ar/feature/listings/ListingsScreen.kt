package com.driveview.ar.feature.listings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.CarCard
import com.driveview.ar.core.designsystem.ScreenLayout

private const val SAMPLE_CAR_ID = "00000000-0000-4000-9000-000000000001"

@Composable
fun ListingsScreen(onOpenCar: (String) -> Unit) {
    ScreenLayout(stringResource(R.string.listings_title)) {
        CarCard(
            title = stringResource(R.string.listings_sample_car),
            details = stringResource(R.string.listings_sample_details),
            price = stringResource(R.string.listings_sample_price),
            hasAr = true,
            onClick = { onOpenCar(SAMPLE_CAR_ID) }
        )
    }
}
