package com.driveview.ar.feature.cardetail.data

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.apiCall
import com.driveview.ar.core.network.map
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.CarDetailsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import retrofit2.create

private const val HTTP_NOT_FOUND = 404
private const val CARS_TO_KEEP = 50

class CarDetailsRepositoryImpl @Inject constructor(private val api: CarDetailsApi, private val dao: ViewedCarDao) :
    CarDetailsRepository {
    override suspend fun find(id: String): ApiResult<CarDetails> {
        val result = apiCall { api.find(id) }
        if (result is ApiResult.Success) {
            val json = Json.encodeToString(CarDetailsDto.serializer(), result.value)
            dao.save(ViewedCar(id, json, System.currentTimeMillis()))
            dao.keepLatest(CARS_TO_KEEP)
        } else if (result is ApiResult.Rejected && result.status == HTTP_NOT_FOUND) {
            dao.delete(id)
        }
        return result.map { it.toCarDetails() }
    }

    override suspend fun viewedBefore(id: String): CarDetails? = dao.find(id)?.let { readCar(it.json) }
}

// A page kept by an older version of the app may lack facts that are needed now.
private fun readCar(json: String): CarDetails? = try {
    Json.decodeFromString(CarDetailsDto.serializer(), json).toCarDetails()
} catch (_: SerializationException) {
    null
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CarDetailsModule {
    @Binds
    abstract fun carDetailsRepository(repository: CarDetailsRepositoryImpl): CarDetailsRepository

    companion object {
        @Provides
        @Singleton
        fun carDetailsApi(retrofit: Retrofit): CarDetailsApi = retrofit.create()
    }
}
