package com.driveview.ar.feature.listings.domain

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.search.domain.PriceHistogram
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SearchFilters

interface CarRepository {
    /** Pages start at 1. Every page that arrives is also kept for [cachedCars]. */
    suspend fun search(search: SavedSearch, page: Int): ApiResult<CarPage>

    /** The cars of the last search that worked. */
    suspend fun cachedCars(): List<Car>

    suspend fun count(filters: SearchFilters): ApiResult<Int>

    suspend fun priceHistogram(filters: SearchFilters): ApiResult<PriceHistogram?>

    /** The cities that have cars. */
    suspend fun locations(): ApiResult<List<String>>
}
