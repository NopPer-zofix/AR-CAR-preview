package com.driveview.ar.feature.search.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.ChoiceChip
import com.driveview.ar.core.designsystem.PrimaryButton
import com.driveview.ar.core.designsystem.ScreenLayout
import com.driveview.ar.core.designsystem.SecondaryButton
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel
import com.driveview.ar.feature.search.domain.SearchFilters

@Composable
fun SearchScreen(
    onShowCars: () -> Unit,
    onScan: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column {
        ScreenLayout(stringResource(R.string.search_title), Modifier.weight(1f)) {
            SearchFilterFields(state, viewModel)
            if (state.filters != SearchFilters()) {
                TextButton(viewModel::onClear) { Text(stringResource(R.string.search_clear)) }
            }
            SecondaryButton(stringResource(R.string.search_scan), onScan)
            TextButton(onSignOut, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sign_out)) }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
            if (state.hasFailed) LoadError(viewModel::onRetry)
            ShowCarsButton(state, onShowCars)
        }
    }
}

@Composable
private fun ColumnScope.SearchFilterFields(state: SearchUiState, viewModel: SearchViewModel) {
    val filters = state.filters

    SectionTitle(R.string.search_body_type)
    ChipRow {
        BodyType.entries.forEach { bodyType ->
            ChoiceChip(
                text = stringResource(bodyType.label),
                selected = bodyType in filters.bodyTypes,
                onClick = { viewModel.onBodyTypeToggle(bodyType) }
            )
        }
    }

    SectionTitle(R.string.search_price)
    PriceFilter(state, viewModel::onPriceChange)

    SectionTitle(R.string.search_fuel)
    ChipRow {
        Fuel.entries.forEach { fuel ->
            ChoiceChip(
                text = stringResource(fuel.label),
                selected = fuel in filters.fuels,
                onClick = { viewModel.onFuelToggle(fuel) }
            )
        }
    }

    // A city chosen earlier stays visible while the list is not loaded, so that it can be switched off.
    val locations = state.locations.ifEmpty { listOfNotNull(filters.location) }
    if (locations.isNotEmpty()) {
        SectionTitle(R.string.search_location)
        ChipRow {
            locations.forEach { location ->
                ChoiceChip(location, location == filters.location, onClick = { viewModel.onLocationToggle(location) })
            }
        }
    }

    ArOnlyToggle(filters.arOnly, viewModel::onArOnlyChange)
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun ArOnlyToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    // The whole row is one control, so the label can be tapped and is read out with the switch.
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.search_ar_only), Modifier.weight(1f))
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun LoadError(onRetry: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.error_load_cars),
            Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
private fun ShowCarsButton(state: SearchUiState, onClick: () -> Unit) {
    val count = state.matchCount
    val text = when {
        state.hasNoMatch -> stringResource(R.string.search_no_cars)
        count == null || count == 0 -> stringResource(R.string.search_show_cars)
        else -> pluralStringResource(R.plurals.search_show_count, count, count)
    }
    PrimaryButton(text, onClick, enabled = !state.hasNoMatch)
}

@get:StringRes
private val BodyType.label: Int
    get() = when (this) {
        BodyType.SEDAN -> R.string.body_sedan
        BodyType.HATCHBACK -> R.string.body_hatchback
        BodyType.SUV -> R.string.body_suv
        BodyType.ESTATE -> R.string.body_estate
    }

@get:StringRes
private val Fuel.label: Int
    get() = when (this) {
        Fuel.PETROL -> R.string.fuel_petrol
        Fuel.DIESEL -> R.string.fuel_diesel
        Fuel.HYBRID -> R.string.fuel_hybrid
        Fuel.ELECTRIC -> R.string.fuel_electric
    }
