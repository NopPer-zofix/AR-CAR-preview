package com.driveview.ar.feature.search.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel
import com.driveview.ar.feature.search.domain.GetLocationsUseCase
import com.driveview.ar.feature.search.domain.ObserveMatchCountUseCase
import com.driveview.ar.feature.search.domain.ObservePriceHistogramUseCase
import com.driveview.ar.feature.search.domain.SavedSearchRepository
import com.driveview.ar.feature.search.domain.SearchFilters
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PRICE_STEP = 100

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val savedSearch: SavedSearchRepository,
    private val observeMatchCount: ObserveMatchCountUseCase,
    private val observePriceHistogram: ObservePriceHistogramUseCase,
    private val getLocations: GetLocationsUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val attempt = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            val filters = savedSearch.search.first().filters
            _uiState.update { it.copy(filters = filters) }
            launch { uiState.map { it.filters }.distinctUntilChanged().collect(savedSearch::saveFilters) }
            loadAnswers()
        }
    }

    private fun CoroutineScope.loadAnswers() {
        launch {
            observeMatchCount(filtersToLoad { it }).collect { result ->
                _uiState.update {
                    val count = (result as? ApiResult.Success)?.value
                    it.copy(matchCount = count, isLoading = false, hasFailed = count == null)
                }
            }
        }
        launch {
            // Moving the price slider does not change the chart, so it must not load it again.
            observePriceHistogram(filtersToLoad { it.copy(priceMin = null, priceMax = null) }).collect { result ->
                if (result is ApiResult.Success) _uiState.update { it.copy(histogram = result.value) }
            }
        }
        launch {
            attempt.collectLatest {
                val result = getLocations()
                if (result is ApiResult.Success) _uiState.update { it.copy(locations = result.value) }
            }
        }
    }

    fun onBodyTypeToggle(bodyType: BodyType) = changeFilters { it.copy(bodyTypes = it.bodyTypes.toggle(bodyType)) }

    fun onFuelToggle(fuel: Fuel) = changeFilters { it.copy(fuels = it.fuels.toggle(fuel)) }

    fun onLocationToggle(location: String) =
        changeFilters { it.copy(location = location.takeIf { _ -> location != it.location }) }

    fun onArOnlyChange(arOnly: Boolean) = changeFilters { it.copy(arOnly = arOnly) }

    /** A slider at either end means no limit, so that cars added later are not hidden. */
    fun onPriceChange(prices: ClosedFloatingPointRange<Float>) {
        val histogram = uiState.value.histogram ?: return
        val low = prices.start.toPriceStep()
        val high = prices.endInclusive.toPriceStep()
        changeFilters {
            it.copy(
                priceMin = low.takeIf { prices.start > histogram.min },
                priceMax = maxOf(low, high).takeIf { prices.endInclusive < histogram.max }
            )
        }
    }

    fun onClear() = changeFilters { SearchFilters() }

    fun onRetry() {
        _uiState.update { it.copy(isLoading = true, hasFailed = false) }
        attempt.update { it + 1 }
    }

    private fun changeFilters(change: (SearchFilters) -> SearchFilters) {
        val old = uiState.value.filters
        val new = change(old)
        if (new == old) return
        _uiState.update { it.copy(filters = new, isLoading = true) }
    }

    private fun filtersToLoad(relevant: (SearchFilters) -> SearchFilters): Flow<SearchFilters> =
        combine(uiState.map { relevant(it.filters) }.distinctUntilChanged(), attempt) { filters, _ -> filters }
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

private fun Float.toPriceStep(): Int = (this / PRICE_STEP).roundToInt() * PRICE_STEP
