package com.driveview.ar.feature.listings.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.SecondaryButton
import com.driveview.ar.feature.listings.domain.CarSort

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SortAndFilterSheet(
    sort: CarSort,
    onSortChange: (CarSort) -> Unit,
    onEditFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                stringResource(R.string.listings_sort),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge
            )
            Column(Modifier.selectableGroup()) {
                CarSort.entries.forEach { option ->
                    SortOption(option, selected = option == sort) {
                        onSortChange(option)
                        onDismiss()
                    }
                }
            }
            SecondaryButton(
                stringResource(R.string.listings_change_filters),
                onClick = {
                    onDismiss()
                    onEditFilters()
                }
            )
        }
    }
}

@Composable
private fun SortOption(sort: CarSort, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected, onClick = null)
        Text(stringResource(sort.label))
    }
}

@get:StringRes
internal val CarSort.label: Int
    get() = when (this) {
        CarSort.NEWEST -> R.string.sort_newest
        CarSort.PRICE_ASC -> R.string.sort_price_asc
        CarSort.PRICE_DESC -> R.string.sort_price_desc
        CarSort.MILEAGE_ASC -> R.string.sort_mileage
        CarSort.YEAR_DESC -> R.string.sort_year
    }
