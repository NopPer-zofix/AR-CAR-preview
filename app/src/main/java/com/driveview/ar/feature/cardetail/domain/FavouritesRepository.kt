package com.driveview.ar.feature.cardetail.domain

import com.driveview.ar.core.network.ApiResult
import javax.inject.Inject

interface FavouritesRepository {
    suspend fun isFavourite(carId: String): ApiResult<Boolean>

    suspend fun setFavourite(carId: String, isFavourite: Boolean): ApiResult<Unit>
}

class IsFavouriteUseCase @Inject constructor(private val repository: FavouritesRepository) {
    suspend operator fun invoke(carId: String): ApiResult<Boolean> = repository.isFavourite(carId)
}

class ToggleFavouriteUseCase @Inject constructor(private val repository: FavouritesRepository) {
    /** [isFavourite] is the state before the change. */
    suspend operator fun invoke(carId: String, isFavourite: Boolean): ApiResult<Unit> =
        repository.setFavourite(carId, !isFavourite)
}
