package com.driveview.ar.feature.listings.domain

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.search.domain.PriceHistogram
import com.driveview.ar.feature.search.domain.SearchFilters

interface CarRepository {
    suspend fun count(filters: SearchFilters): ApiResult<Int>

    suspend fun priceHistogram(filters: SearchFilters): ApiResult<PriceHistogram?>

    /** The cities that have cars. */
    suspend fun locations(): ApiResult<List<String>>
}
