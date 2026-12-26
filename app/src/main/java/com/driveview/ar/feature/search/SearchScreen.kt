package com.driveview.ar.feature.search

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.ChoiceChip
import com.driveview.ar.core.designsystem.PrimaryButton
import com.driveview.ar.core.designsystem.ScreenLayout
import com.driveview.ar.core.designsystem.SecondaryButton

@Composable
fun SearchScreen(
    onShowCars: () -> Unit,
    onScan: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ScreenLayout(stringResource(R.string.search_title)) {
        Text(stringResource(R.string.search_body_type), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BodyType.entries.forEach { bodyType ->
                ChoiceChip(
                    text = stringResource(bodyType.label),
                    selected = bodyType in state.bodyTypes,
                    onClick = { viewModel.onBodyTypeToggle(bodyType) }
                )
            }
        }
        PrimaryButton(stringResource(R.string.search_show_cars), onShowCars)
        SecondaryButton(stringResource(R.string.search_scan), onScan)
        TextButton(onSignOut, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sign_out)) }
    }
}

@get:StringRes
private val BodyType.label: Int
    get() = when (this) {
        BodyType.SEDAN -> R.string.body_sedan
        BodyType.HATCHBACK -> R.string.body_hatchback
        BodyType.SUV -> R.string.body_suv
        BodyType.ESTATE -> R.string.body_estate
    }
