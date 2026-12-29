package com.driveview.ar.feature.cardetail.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.Loading
import com.driveview.ar.core.designsystem.PrimaryButton
import com.driveview.ar.core.designsystem.Problem
import com.driveview.ar.core.designsystem.ScreenLayout
import com.driveview.ar.core.designsystem.SectionTitle
import com.driveview.ar.core.designsystem.formatNumber
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.Dealer
import com.driveview.ar.feature.cardetail.domain.Gearbox
import com.driveview.ar.feature.listings.domain.PriceVerdict
import com.driveview.ar.feature.listings.presentation.PriceBadge
import com.driveview.ar.feature.search.presentation.label
import kotlin.math.roundToInt

private const val HORSEPOWER_PER_KW = 1.35962

@Composable
fun CarDetailScreen(
    carId: String,
    onBack: () -> Unit,
    onViewInAr: () -> Unit,
    viewModel: CarDetailViewModel =
        hiltViewModel<CarDetailViewModel, CarDetailViewModel.Factory>(creationCallback = { it.create(carId) })
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CarDetailContent(
        state,
        CarDetailActions(
            onBack = onBack,
            onViewInAr = onViewInAr,
            onRetry = viewModel::onRetry,
            onFavouriteToggle = viewModel::onFavouriteToggle
        )
    )
}

internal class CarDetailActions(
    val onBack: () -> Unit,
    val onViewInAr: () -> Unit,
    val onRetry: () -> Unit,
    val onFavouriteToggle: () -> Unit
)

@Composable
internal fun CarDetailContent(state: CarDetailUiState, actions: CarDetailActions) {
    val content = state as? CarDetailUiState.Content
    val car = content?.car
    Column {
        ScreenLayout(
            title = car?.let { "${it.make} ${it.model}" } ?: stringResource(R.string.car_title),
            modifier = Modifier.weight(1f),
            onBack = actions.onBack,
            actions = { content?.isFavourite?.let { FavouriteToggle(it, actions.onFavouriteToggle) } }
        ) {
            when (state) {
                CarDetailUiState.Loading -> Loading(stringResource(R.string.car_loading))

                CarDetailUiState.NotFound -> Text(stringResource(R.string.car_not_found))

                CarDetailUiState.Failed -> Problem(stringResource(R.string.error_offline), actions.onRetry)

                is CarDetailUiState.Content -> {
                    if (state.isCached) Problem(stringResource(R.string.car_cached), actions.onRetry)
                    if (state.hasFavouriteFailed) FavouriteError()
                    CarFacts(state.car, state.verdict)
                }
            }
        }
        // Stays in place while the page scrolls.
        if (car?.hasAr == true) {
            PrimaryButton(
                stringResource(R.string.car_view_in_ar),
                actions.onViewInAr,
                Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun FavouriteToggle(isFavourite: Boolean, onToggle: () -> Unit) {
    IconToggleButton(isFavourite, onCheckedChange = { onToggle() }) {
        // The control itself says whether it is on, so the name stays the same.
        Icon(
            painterResource(if (isFavourite) R.drawable.ic_favourite else R.drawable.ic_favourite_border),
            stringResource(R.string.car_favourite)
        )
    }
}

@Composable
private fun FavouriteError() {
    Text(
        stringResource(R.string.car_favourite_failed),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error
    )
}

@Composable
private fun CarFacts(car: CarDetails, verdict: PriceVerdict?) {
    if (car.imageUrls.isNotEmpty()) PhotoGallery(car.imageUrls, "${car.make} ${car.model}")
    Price(car, verdict)

    SectionTitle(R.string.car_characteristics)
    Characteristics(car)

    SectionTitle(R.string.car_equipment)
    if (car.equipment.isEmpty()) {
        Text(stringResource(R.string.not_provided))
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            car.equipment.forEach { Text(stringResource(R.string.car_equipment_item, it)) }
        }
    }

    SectionTitle(R.string.car_dealer)
    DealerFacts(car.dealer)
}

@Composable
private fun Price(car: CarDetails, verdict: PriceVerdict?) {
    val difference = car.price - car.marketPrice
    val market = formatNumber(car.marketPrice)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.price, formatNumber(car.price)),
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium
            )
            if (verdict != null) PriceBadge(verdict)
        }
        Text(
            when {
                difference < 0 -> stringResource(R.string.car_below_market, formatNumber(-difference), market)
                difference > 0 -> stringResource(R.string.car_above_market, formatNumber(difference), market)
                else -> stringResource(R.string.car_at_market, market)
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Characteristics(car: CarDetails) {
    val horsepower = (car.powerKw * HORSEPOWER_PER_KW).roundToInt()
    val gearbox = when (car.gearbox) {
        Gearbox.MANUAL -> stringResource(R.string.gearbox_manual)
        Gearbox.AUTOMATIC -> stringResource(R.string.gearbox_automatic)
        null -> null
    }
    Column {
        Fact(stringResource(R.string.car_year), car.year.toString())
        Fact(stringResource(R.string.car_mileage), stringResource(R.string.mileage, formatNumber(car.mileageKm)))
        Fact(stringResource(R.string.search_fuel), car.fuel?.let { stringResource(it.label) })
        Fact(stringResource(R.string.car_gearbox), gearbox)
        Fact(stringResource(R.string.car_power), stringResource(R.string.car_power_value, car.powerKw, horsepower))
        Fact(stringResource(R.string.search_body_type), car.bodyType?.let { stringResource(it.label) })
        Fact(stringResource(R.string.car_colour), car.colour)
        Fact(stringResource(R.string.car_owners), car.owners.toString())
    }
}

@Composable
private fun DealerFacts(dealer: Dealer) {
    Column {
        Text(dealer.name, style = MaterialTheme.typography.titleLarge)
        Fact(stringResource(R.string.car_dealer_address), "${dealer.address}, ${dealer.city}")
        Fact(stringResource(R.string.car_dealer_phone), dealer.phone)
        Fact(stringResource(R.string.login_email), dealer.email)
    }
}

/** A row of a table. Name and value are read out together. */
@Composable
private fun Fact(name: String, value: String?) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(name, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value ?: stringResource(R.string.not_provided), Modifier.weight(1f), textAlign = TextAlign.End)
    }
    HorizontalDivider()
}
