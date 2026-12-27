package com.driveview.ar.feature.listings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.SecondaryButton
import com.driveview.ar.feature.listings.domain.CarSort

@Composable
fun ListingsScreen(
    onOpenCar: (String) -> Unit,
    onEditFilters: () -> Unit,
    viewModel: ListingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ListingsContent(
        state,
        ListingsActions(
            onRefresh = viewModel::onRefresh,
            onLoadMore = viewModel::onLoadMore,
            onSortChange = viewModel::onSortChange,
            onEditFilters = onEditFilters,
            onOpenCar = onOpenCar
        )
    )
}

internal class ListingsActions(
    val onRefresh: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onSortChange: (CarSort) -> Unit = {},
    val onEditFilters: () -> Unit = {},
    val onOpenCar: (String) -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListingsContent(state: ListingsUiState, actions: ListingsActions) {
    var isSheetOpen by rememberSaveable { mutableStateOf(false) }
    // A new order starts at the top again.
    val listState = rememberSaveable(state.sort, saver = LazyListState.Saver) { LazyListState() }

    PullToRefreshBox(state.loading == Load.REFRESH, actions.onRefresh, Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            listState,
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") { ListingsHeader(state, onOpenSheet = { isSheetOpen = true }) }
            if (state.isCached) {
                item(key = "cached") { Problem(stringResource(R.string.listings_cached), actions.onRefresh) }
            }
            items(state.cars, key = { it.car.id }) { (car, verdict) ->
                CarCard(car, verdict, onClick = { actions.onOpenCar(car.id) })
            }
            item(key = "footer") { ListingsFooter(state, actions) }
        }
    }

    if (isSheetOpen) {
        SortAndFilterSheet(
            state.sort,
            onSortChange = actions.onSortChange,
            onEditFilters = actions.onEditFilters,
            onDismiss = { isSheetOpen = false }
        )
    }
}

@Composable
private fun ListingsHeader(state: ListingsUiState, onOpenSheet: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.listings_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium
        )
        if (state.cars.isNotEmpty()) {
            Text(
                pluralStringResource(
                    R.plurals.listings_count,
                    state.total,
                    state.total,
                    stringResource(state.sort.label)
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SecondaryButton(stringResource(R.string.listings_sort_and_filter), onOpenSheet)
        if (state.loading == Load.FIRST_PAGE) Loading()
    }
}

/** What stands below the cars: an explanation when there are none, or the next page. */
@Composable
private fun ListingsFooter(state: ListingsUiState, actions: ListingsActions) {
    when {
        state.loading == Load.NEXT_PAGE -> Loading()

        state.loading != null -> Unit

        state.failed == Load.NEXT_PAGE -> Problem(stringResource(R.string.error_load_cars), actions.onLoadMore)

        state.cars.isEmpty() && state.failed != null ->
            Problem(stringResource(R.string.error_offline), actions.onRefresh)

        state.cars.isEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.listings_empty))
            SecondaryButton(stringResource(R.string.listings_change_filters), actions.onEditFilters)
        }

        // Runs when the end of the list comes into view, and again after each page that arrives.
        state.hasMore -> LaunchedEffect(state.cars.size) { actions.onLoadMore() }
    }
}

@Composable
private fun Loading() {
    val description = stringResource(R.string.listings_loading)
    LinearProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = description })
}

@Composable
private fun Problem(text: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        SecondaryButton(stringResource(R.string.retry), onRetry)
    }
}
