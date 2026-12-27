package com.driveview.ar.feature.listings.data

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.apiCall
import com.driveview.ar.core.network.map
import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.listings.domain.CarPage
import com.driveview.ar.feature.listings.domain.CarRepository
import com.driveview.ar.feature.search.domain.PriceHistogram
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SearchFilters
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import retrofit2.Retrofit
import retrofit2.create

class CarRepositoryImpl @Inject constructor(private val api: CarApi, private val dao: CarDao) : CarRepository {
    override suspend fun search(search: SavedSearch, page: Int): ApiResult<CarPage> {
        val filters = search.filters
        val paging = mapOf("sort" to search.sort.apiName, "page" to page.toString())
        return apiCall { api.search(filters.bodyTypeNames(), filters.fuelNames(), filters.singleValues() + paging) }
            .map { answer ->
                val firstPosition = (page - 1) * answer.pageSize
                val cars = answer.items.mapIndexed { index, car -> car.toEntity(firstPosition + index) }
                if (page == 1) dao.replaceAll(cars) else dao.add(cars)
                CarPage(cars.map { it.toCar() }, answer.total, hasMore = page * answer.pageSize < answer.total)
            }
    }

    override suspend fun cachedCars(): List<Car> = dao.getAll().map { it.toCar() }

    override suspend fun count(filters: SearchFilters): ApiResult<Int> =
        apiCall { api.count(filters.bodyTypeNames(), filters.fuelNames(), filters.singleValues()) }.map { it.count }

    override suspend fun priceHistogram(filters: SearchFilters): ApiResult<PriceHistogram?> =
        apiCall { api.priceHistogram(filters.bodyTypeNames(), filters.fuelNames(), filters.singleValues()) }.map {
            if (it.min == null || it.max == null) null else PriceHistogram(it.min, it.max, it.buckets)
        }

    override suspend fun locations(): ApiResult<List<String>> = apiCall { api.locations() }
}

private fun SearchFilters.bodyTypeNames() = bodyTypes.map { it.apiName }

private fun SearchFilters.fuelNames() = fuels.map { it.apiName }

private fun SearchFilters.singleValues(): Map<String, String> = buildMap {
    priceMin?.let { put("priceMin", it.toString()) }
    priceMax?.let { put("priceMax", it.toString()) }
    location?.let { put("location", it) }
    if (arOnly) put("arOnly", "true")
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CarModule {
    @Binds
    abstract fun carRepository(repository: CarRepositoryImpl): CarRepository

    companion object {
        @Provides
        @Singleton
        fun carApi(retrofit: Retrofit): CarApi = retrofit.create()
    }
}
