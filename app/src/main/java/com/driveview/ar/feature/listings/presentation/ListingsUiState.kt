package com.driveview.ar.feature.listings.presentation

import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.listings.domain.CarSort
import com.driveview.ar.feature.listings.domain.PriceVerdict

data class ListingsUiState(
    val cars: List<ListedCar> = emptyList(),
    val total: Int = 0,
    val hasMore: Boolean = false,
    val sort: CarSort = CarSort.NEWEST,
    val loading: Load? = Load.FIRST_PAGE,
    /** The last load, if it failed. */
    val failed: Load? = null,
    /** The cars come from an earlier search, because the API could not be reached. */
    val isCached: Boolean = false
)

data class ListedCar(val car: Car, val verdict: PriceVerdict?)

enum class Load {
    FIRST_PAGE,
    REFRESH,
    NEXT_PAGE
}
