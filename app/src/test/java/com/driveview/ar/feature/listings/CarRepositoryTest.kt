package com.driveview.ar.feature.listings

import com.driveview.ar.core.network.ApiExample
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.apiRetrofit
import com.driveview.ar.feature.listings.data.CarRepositoryImpl
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel
import com.driveview.ar.feature.search.domain.PriceHistogram
import com.driveview.ar.feature.search.domain.SearchFilters
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.create

class CarRepositoryTest {
    private val server = MockWebServer()
    private val repository by lazy {
        CarRepositoryImpl(apiRetrofit(server.url("/api/v1/").toString(), OkHttpClient()).create())
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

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
