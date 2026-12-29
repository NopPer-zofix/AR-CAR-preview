package com.driveview.ar.feature.listings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.Badge
import com.driveview.ar.core.designsystem.ControlShape
import com.driveview.ar.core.designsystem.formatNumber
import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.listings.domain.PriceVerdict
import com.driveview.ar.feature.search.presentation.label

internal const val PHOTO_RATIO = 16 / 9f

@Composable
fun CarCard(car: Car, verdict: PriceVerdict?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick, modifier.fillMaxWidth(), shape = ControlShape) {
        if (car.imageUrl != null) {
            AsyncImage(
                model = car.imageUrl,
                // The title below already says which car it is.
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(PHOTO_RATIO)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = ContentScale.Crop
            )
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${car.make} ${car.model}", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (car.hasAr) Badge(stringResource(R.string.ar_badge), MaterialTheme.colorScheme.tertiary)
            }
            Text(car.details(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.price, formatNumber(car.price)),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge
                )
                if (verdict != null) PriceBadge(verdict)
            }
        }
    }
}

@Composable
internal fun PriceBadge(verdict: PriceVerdict) = when (verdict) {
    PriceVerdict.GREAT -> Badge(stringResource(R.string.price_great), MaterialTheme.colorScheme.tertiary)
    PriceVerdict.GOOD -> Badge(stringResource(R.string.price_good), MaterialTheme.colorScheme.primaryContainer)
}

@Composable
private fun Car.details(): String = listOfNotNull(
    year.toString(),
    stringResource(R.string.mileage, formatNumber(mileageKm)),
    fuel?.let { stringResource(it.label) }
).joinToString(" · ")
