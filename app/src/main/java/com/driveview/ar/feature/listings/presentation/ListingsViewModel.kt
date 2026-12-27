package com.driveview.ar.feature.listings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.listings.domain.CarSort
import com.driveview.ar.feature.listings.domain.GetCachedCarsUseCase
import com.driveview.ar.feature.listings.domain.GetPriceVerdictUseCase
import com.driveview.ar.feature.listings.domain.SearchCarsUseCase
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SavedSearchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ListingsViewModel @Inject constructor(
    private val savedSearch: SavedSearchRepository,
    private val searchCars: SearchCarsUseCase,
    private val getCachedCars: GetCachedCarsUseCase,
    private val getPriceVerdict: GetPriceVerdictUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ListingsUiState())
    val uiState: StateFlow<ListingsUiState> = _uiState.asStateFlow()

    private var search = SavedSearch()
    private var page = 1
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            savedSearch.search.collect {
                search = it
                _uiState.update { state -> state.copy(sort = it.sort) }
                loadFirstPage(Load.FIRST_PAGE)
            }
        }
    }

    fun onRefresh() = loadFirstPage(Load.REFRESH)

    fun onSortChange(sort: CarSort) {
        viewModelScope.launch { savedSearch.saveSort(sort) }
    }

    fun onLoadMore() {
        val state = uiState.value
        if (state.loading != null || !state.hasMore) return
        _uiState.update { it.copy(loading = Load.NEXT_PAGE, failed = null) }
        loadJob = viewModelScope.launch {
            val result = searchCars(search, page + 1)
            if (result is ApiResult.Success) {
                page++
                _uiState.update {
                    // A car added meanwhile moves the others down, so the next page can repeat one.
                    val cars = (it.cars + result.value.cars.toListed()).distinctBy { listed -> listed.car.id }
                    it.copy(cars = cars, total = result.value.total, hasMore = result.value.hasMore, loading = null)
                }
            } else {
                _uiState.update { it.copy(loading = null, failed = Load.NEXT_PAGE) }
            }
        }
    }

    private fun loadFirstPage(load: Load) {
        loadJob?.cancel()
        _uiState.update { it.copy(loading = load, failed = null) }
        loadJob = viewModelScope.launch {
            val result = searchCars(search, page = 1)
            if (result is ApiResult.Success) {
                page = 1
                val (cars, total, hasMore) = result.value
                _uiState.update {
                    ListingsUiState(cars.toListed(), total, hasMore, sort = it.sort, loading = null)
                }
            } else {
                val cars = getCachedCars().toListed()
                _uiState.update {
                    ListingsUiState(
                        cars,
                        total = cars.size,
                        sort = it.sort,
                        loading = null,
                        failed = load,
                        isCached = cars.isNotEmpty()
                    )
                }
            }
        }
    }

    private fun List<Car>.toListed() = map { ListedCar(it, getPriceVerdict(it.price, it.marketPrice)) }
}
