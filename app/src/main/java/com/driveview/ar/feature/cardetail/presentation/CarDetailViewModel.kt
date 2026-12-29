package com.driveview.ar.feature.cardetail.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.GetCarDetailsUseCase
import com.driveview.ar.feature.listings.domain.GetPriceVerdictUseCase
import com.driveview.ar.feature.listings.domain.PriceVerdict
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val HTTP_NOT_FOUND = 404

sealed interface CarDetailUiState {
    data object Loading : CarDetailUiState

    /** The car was sold or removed, so trying again does not help. */
    data object NotFound : CarDetailUiState

    data object Failed : CarDetailUiState

    data class Content(val car: CarDetails, val verdict: PriceVerdict?) : CarDetailUiState
}

@HiltViewModel(assistedFactory = CarDetailViewModel.Factory::class)
class CarDetailViewModel @AssistedInject constructor(
    @Assisted private val carId: String,
    private val getCarDetails: GetCarDetailsUseCase,
    private val getPriceVerdict: GetPriceVerdictUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow<CarDetailUiState>(CarDetailUiState.Loading)
    val uiState: StateFlow<CarDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun onRetry() = load()

    private fun load() {
        _uiState.value = CarDetailUiState.Loading
        viewModelScope.launch {
            val result = getCarDetails(carId)
            _uiState.value = when {
                result is ApiResult.Success -> result.value.let {
                    CarDetailUiState.Content(it, getPriceVerdict(it.price, it.marketPrice))
                }

                result is ApiResult.Rejected && result.status == HTTP_NOT_FOUND -> CarDetailUiState.NotFound

                else -> CarDetailUiState.Failed
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(carId: String): CarDetailViewModel
    }
}
