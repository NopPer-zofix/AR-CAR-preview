package com.driveview.ar.feature.cardetail.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.GetCarDetailsUseCase
import com.driveview.ar.feature.cardetail.domain.GetViewedCarUseCase
import com.driveview.ar.feature.cardetail.domain.IsFavouriteUseCase
import com.driveview.ar.feature.cardetail.domain.ToggleFavouriteUseCase
import com.driveview.ar.feature.listings.domain.GetPriceVerdictUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val HTTP_NOT_FOUND = 404

@HiltViewModel(assistedFactory = CarDetailViewModel.Factory::class)
class CarDetailViewModel @AssistedInject constructor(
    @Assisted private val carId: String,
    private val getCarDetails: GetCarDetailsUseCase,
    private val getViewedCar: GetViewedCarUseCase,
    private val getPriceVerdict: GetPriceVerdictUseCase,
    private val isFavourite: IsFavouriteUseCase,
    private val toggleFavourite: ToggleFavouriteUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow<CarDetailUiState>(CarDetailUiState.Loading)
    val uiState: StateFlow<CarDetailUiState> = _uiState.asStateFlow()

    private var favouriteJob: Job? = null

    init {
        load()
    }

    fun onRetry() = load()

    fun onFavouriteToggle() {
        val before = (uiState.value as? CarDetailUiState.Content)?.isFavourite ?: return
        if (favouriteJob?.isActive == true) return
        // The heart changes at once and goes back if the API does not accept it.
        updateContent { it.copy(isFavourite = !before, hasFavouriteFailed = false) }
        favouriteJob = viewModelScope.launch {
            if (toggleFavourite(carId, before) !is ApiResult.Success) {
                updateContent { it.copy(isFavourite = before, hasFavouriteFailed = true) }
            }
        }
    }

    private fun load() {
        _uiState.value = CarDetailUiState.Loading
        viewModelScope.launch {
            val result = getCarDetails(carId)
            _uiState.value = when {
                result is ApiResult.Success -> content(result.value, isCached = false)
                result is ApiResult.Rejected && result.status == HTTP_NOT_FOUND -> CarDetailUiState.NotFound
                else -> getViewedCar(carId)?.let { content(it, isCached = true) } ?: CarDetailUiState.Failed
            }
            if (result is ApiResult.Success) loadFavourite()
        }
    }

    // The page does not wait for the heart, and works without it.
    private suspend fun loadFavourite() {
        val result = isFavourite(carId)
        if (result is ApiResult.Success) updateContent { it.copy(isFavourite = result.value) }
    }

    private fun content(car: CarDetails, isCached: Boolean) =
        CarDetailUiState.Content(car, getPriceVerdict(car.price, car.marketPrice), isCached)

    private fun updateContent(change: (CarDetailUiState.Content) -> CarDetailUiState.Content) =
        _uiState.update { if (it is CarDetailUiState.Content) change(it) else it }

    @AssistedFactory
    interface Factory {
        fun create(carId: String): CarDetailViewModel
    }
}
