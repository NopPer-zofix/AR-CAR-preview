package com.driveview.ar.feature.cardetail.data

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.apiCall
import com.driveview.ar.core.network.map
import com.driveview.ar.feature.cardetail.domain.FavouritesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.Serializable
import retrofit2.Retrofit
import retrofit2.create
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

interface FavouritesApi {
    @GET("me/favourites")
    suspend fun list(): List<FavouriteDto>

    @PUT("me/favourites/{carId}")
    suspend fun add(@Path("carId") carId: String)

    @DELETE("me/favourites/{carId}")
    suspend fun remove(@Path("carId") carId: String)
}

@Serializable
class FavouriteDto(val id: String)

/** Keeps nothing on the phone, so the next user who signs in never sees the favourites of the last one. */
class FavouritesRepositoryImpl @Inject constructor(private val api: FavouritesApi) : FavouritesRepository {
    override suspend fun isFavourite(carId: String): ApiResult<Boolean> =
        apiCall { api.list() }.map { cars -> cars.any { it.id == carId } }

    override suspend fun setFavourite(carId: String, isFavourite: Boolean): ApiResult<Unit> =
        apiCall { if (isFavourite) api.add(carId) else api.remove(carId) }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class FavouritesModule {
    @Binds
    abstract fun favouritesRepository(repository: FavouritesRepositoryImpl): FavouritesRepository

    companion object {
        @Provides
        @Singleton
        fun favouritesApi(retrofit: Retrofit): FavouritesApi = retrofit.create()
    }
}
