package com.driveview.ar.feature.cardetail.domain

import com.driveview.ar.core.network.ApiResult
import javax.inject.Inject

interface CarDetailsRepository {
    /** A car that is found is also kept for [viewedBefore]. */
    suspend fun find(id: String): ApiResult<CarDetails>

    /** The car as it was when its page was last opened, or null if it never was. */
    suspend fun viewedBefore(id: String): CarDetails?
}

class GetCarDetailsUseCase @Inject constructor(private val repository: CarDetailsRepository) {
    suspend operator fun invoke(id: String): ApiResult<CarDetails> = repository.find(id)
}

class GetViewedCarUseCase @Inject constructor(private val repository: CarDetailsRepository) {
    suspend operator fun invoke(id: String): CarDetails? = repository.viewedBefore(id)
}
