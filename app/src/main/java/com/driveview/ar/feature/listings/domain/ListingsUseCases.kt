package com.driveview.ar.feature.listings.domain

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.search.domain.SavedSearch
import javax.inject.Inject

class SearchCarsUseCase @Inject constructor(private val repository: CarRepository) {
    suspend operator fun invoke(search: SavedSearch, page: Int): ApiResult<CarPage> = repository.search(search, page)
}

class GetCachedCarsUseCase @Inject constructor(private val repository: CarRepository) {
    suspend operator fun invoke(): List<Car> = repository.cachedCars()
}
