package com.driveview.ar.feature.cardetail.domain

import com.driveview.ar.core.network.ApiResult
import javax.inject.Inject

interface CarDetailsRepository {
    suspend fun find(id: String): ApiResult<CarDetails>
}

class GetCarDetailsUseCase @Inject constructor(private val repository: CarDetailsRepository) {
    suspend operator fun invoke(id: String): ApiResult<CarDetails> = repository.find(id)
}
