package com.driveview.ar.feature.cardetail.presentation

import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.listings.domain.PriceVerdict

sealed interface CarDetailUiState {
    data object Loading : CarDetailUiState

    /** The car was sold or removed, so trying again does not help. */
    data object NotFound : CarDetailUiState

    data object Failed : CarDetailUiState

    data class Content(
        val car: CarDetails,
        val verdict: PriceVerdict?,
        /** The car is shown as it was last time, because the API could not be reached. */
        val isCached: Boolean = false,
        /** Null while unknown. The heart is hidden then. */
        val isFavourite: Boolean? = null,
        val hasFavouriteFailed: Boolean = false
    ) : CarDetailUiState
}
