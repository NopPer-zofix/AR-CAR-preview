package com.driveview.ar.feature.listings

import com.driveview.ar.BuildConfig
import com.driveview.ar.core.network.ApiExample
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.apiRetrofit
import com.driveview.ar.feature.listings.data.CarDao
import com.driveview.ar.feature.listings.data.CarEntity
import com.driveview.ar.feature.listings.data.CarRepositoryImpl
import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.listings.domain.CarSort
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel
import com.driveview.ar.feature.search.domain.PriceHistogram
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SearchFilters
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import retrofit2.create

class CarRepositoryTest {
    private val server = MockWebServer()
    private val dao = InMemoryCarDao()
    private val repository by lazy {
        CarRepositoryImpl(apiRetrofit(server.url("/api/v1/").toString(), OkHttpClient()).create(), dao)
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun `search reads the cars and asks for the right page`() = runTest {
        server.enqueue(ApiExample("cars/list").toMockResponse())
        val search = SavedSearch(SearchFilters(bodyTypes = setOf(BodyType.SEDAN), arOnly = true), CarSort.PRICE_ASC)
        val page = (repository.search(search, page = 1) as ApiResult.Success).value

        val expected = Car(
            id = "00000000-0000-4000-9000-000000000008",
            make = "BMW",
            model = "320i",
            year = 2018,
            price = 21_500,
            marketPrice = 22_400,
            mileageKm = 92_000,
            fuel = Fuel.PETROL,
            imageUrl = BuildConfig.API_BASE_URL + "images/sedan.png",
            hasAr = true
        )
        assertEquals(expected, page.cars.first())
        assertEquals(4, page.total)
        assertFalse(page.hasMore)
        val target = "/api/v1/cars?bodyType=sedan&arOnly=true&sort=priceAsc&page=1"
        assertEquals(target, server.takeRequest().target)
    }

    @Test
    fun `pages are kept in order until a new search replaces them`() = runTest {
        fun page(number: Int, vararg ids: String) = MockResponse(
            body = """{"page": $number, "pageSize": 2, "total": 3, "items": [${ids.joinToString { car(it) }}]}"""
        )
        server.enqueue(page(1, "b", "c"))
        server.enqueue(page(2, "a"))
        server.enqueue(MockResponse(code = 500))
        server.enqueue(page(1, "d"))

        assertEquals(true, (repository.search(SavedSearch(), page = 1) as ApiResult.Success).value.hasMore)
        assertEquals(false, (repository.search(SavedSearch(), page = 2) as ApiResult.Success).value.hasMore)
        repository.search(SavedSearch(), page = 1)
        assertEquals(listOf("b", "c", "a"), repository.cachedCars().map { it.id })

        repository.search(SavedSearch(), page = 1)
        assertEquals(listOf("d"), repository.cachedCars().map { it.id })
    }

    // Has a fuel that the app does not know, and neither a photo nor a 3D model.
    private fun car(id: String) = """
        {"id": "$id", "make": "Demo", "model": "One", "year": 2020, "price": 1, "marketPrice": 1, "mileageKm": 1,
        "fuel": "hydrogen", "imageUrl": null, "modelUrl": null}
    """

    @Test
    fun `count sends the filters the way the API expects them`() = runTest {
        val example = ApiExample("cars/count")
        server.enqueue(example.toMockResponse())
        val filters = SearchFilters(
            bodyTypes = setOf(BodyType.SUV, BodyType.SEDAN),
            fuels = setOf(Fuel.PETROL),
            arOnly = true
        )

        assertEquals(ApiResult.Success(7), repository.count(filters))
        assertEquals(example.path, server.takeRequest().target)
    }

    @Test
    fun `prices and location are sent only when they are set`() = runTest {
        repeat(2) { server.enqueue(ApiExample("cars/count").toMockResponse()) }
        repository.count(SearchFilters(priceMin = 10_000, priceMax = 20_000, location = "Nicosia"))
        repository.count(SearchFilters())

        assertEquals("/api/v1/cars/count?priceMin=10000&priceMax=20000&location=Nicosia", server.takeRequest().target)
        assertEquals("/api/v1/cars/count", server.takeRequest().target)
    }

    @Test
    fun `the histogram is null when no car matches`() = runTest {
        server.enqueue(ApiExample("cars/price-histogram").toMockResponse())
        server.enqueue(ApiExample("cars/price-histogram-empty").toMockResponse())

        val histogram = (repository.priceHistogram(SearchFilters()) as ApiResult.Success<PriceHistogram?>).value
        assertEquals(16_900, histogram?.min)
        assertEquals(44_500, histogram?.max)
        assertEquals(20, histogram?.buckets?.size)
        assertEquals(ApiResult.Success(null), repository.priceHistogram(SearchFilters()))
    }

    @Test
    fun `locations are read`() = runTest {
        val example = ApiExample("cars/locations")
        server.enqueue(example.toMockResponse())

        assertEquals(ApiResult.Success(listOf("Larnaca", "Limassol", "Nicosia", "Paphos")), repository.locations())
        assertEquals(example.path, server.takeRequest().target)
    }
}

private class InMemoryCarDao : CarDao {
    private val cars = mutableMapOf<String, CarEntity>()

    override suspend fun getAll() = cars.values.sortedBy { it.position }

    override suspend fun add(cars: List<CarEntity>) {
        cars.forEach { this.cars[it.id] = it }
    }

    override suspend fun deleteAll() = cars.clear()
}
