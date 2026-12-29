package com.driveview.ar.feature.cardetail.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.Badge
import com.driveview.ar.core.designsystem.ControlShape
import com.driveview.ar.feature.listings.presentation.PHOTO_RATIO

@Composable
internal fun PhotoGallery(imageUrls: List<String>, carName: String) {
    val pager = rememberPagerState { imageUrls.size }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(PHOTO_RATIO)
            .clip(ControlShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            AsyncImage(
                model = imageUrls[page],
                contentDescription = stringResource(R.string.car_photo, page + 1, imageUrls.size, carName),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        if (imageUrls.size > 1) {
            Badge(
                stringResource(R.string.car_photo_position, pager.currentPage + 1, imageUrls.size),
                MaterialTheme.colorScheme.surface,
                Modifier.align(Alignment.BottomEnd).padding(12.dp)
            )
        }
    }
}
