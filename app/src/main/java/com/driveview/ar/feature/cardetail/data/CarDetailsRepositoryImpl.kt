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
import retrofit2.Retrofit
import retrofit2.create

class CarDetailsRepositoryImpl @Inject constructor(private val api: CarDetailsApi) : CarDetailsRepository {
    override suspend fun find(id: String): ApiResult<CarDetails> = apiCall { api.find(id) }.map { it.toCarDetails() }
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
