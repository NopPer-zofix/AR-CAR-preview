package com.driveview.ar.feature.cardetail

import com.driveview.ar.BuildConfig
import com.driveview.ar.core.network.ApiExample
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.apiRetrofit
import com.driveview.ar.feature.cardetail.data.CarDetailsRepositoryImpl
import com.driveview.ar.feature.cardetail.data.ViewedCar
import com.driveview.ar.feature.cardetail.data.ViewedCarDao
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.Dealer
import com.driveview.ar.feature.cardetail.domain.Gearbox
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.create

class CarDetailsRepositoryTest {
    private val server = MockWebServer()
    private val dao = InMemoryViewedCarDao()
    private val repository by lazy {
        CarDetailsRepositoryImpl(apiRetrofit(server.url("/api/v1/").toString(), OkHttpClient()).create(), dao)
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun `every fact of the API example is read`() = runTest {
        val example = ApiExample("cars/detail")
        server.enqueue(example.toMockResponse())

        val expected = CarDetails(
            id = "00000000-0000-4000-9000-000000000007",
            make = "BMW",
            model = "320i",
            year = 2020,
            price = 27_900,
            marketPrice = 31_500,
            mileageKm = 56_000,
            fuel = Fuel.PETROL,
            gearbox = Gearbox.AUTOMATIC,
            powerKw = 135,
            bodyType = BodyType.SEDAN,
            colour = "Black",
            owners = 1,
            equipment = listOf("Air conditioning", "Bluetooth", "Parking camera", "Cruise control"),
            imageUrls = listOf(BuildConfig.API_BASE_URL + "images/sedan.png"),
            hasAr = true,
            dealer = Dealer(
                name = "Demo Motors Limassol",
                phone = "+357 00 000002",
                email = "limassol@example.com",
                address = "2 Demo Street",
                city = "Limassol"
            )
        )
        assertEquals(ApiResult.Success(expected), repository.find(expected.id))
        assertEquals(example.path, server.takeRequest().target)
    }

    @Test
    fun `a car without a model has no AR and a missing car is refused`() = runTest {
        server.enqueue(ApiExample("cars/detail-without-ar").toMockResponse())
        server.enqueue(ApiExample("cars/detail-not-found").toMockResponse())

        assertFalse((repository.find("5") as ApiResult.Success).value.hasAr)
        assertEquals(ApiResult.Rejected(status = 404), repository.find("6"))
    }

    @Test
    fun `a viewed car is kept until the API says it is gone`() = runTest {
        server.enqueue(ApiExample("cars/detail").toMockResponse())
        server.enqueue(MockResponse(code = 500))
        server.enqueue(ApiExample("cars/detail-not-found").toMockResponse())
        assertNull(repository.viewedBefore("7"))

        val car = (repository.find("7") as ApiResult.Success).value
        repository.find("7")
        assertEquals(car, repository.viewedBefore("7"))

        repository.find("7")
        assertNull(repository.viewedBefore("7"))
    }

    @Test
    fun `a kept page that can no longer be read is ignored`() = runTest {
        dao.save(ViewedCar("7", "{}", viewedAtMillis = 0))
        assertNull(repository.viewedBefore("7"))
    }
}

private class InMemoryViewedCarDao : ViewedCarDao {
    private val cars = mutableMapOf<String, ViewedCar>()

    override suspend fun find(id: String) = cars[id]

    override suspend fun save(car: ViewedCar) {
        cars[car.id] = car
    }

    override suspend fun delete(id: String) {
        cars.remove(id)
    }

    override suspend fun keepLatest(count: Int) = Unit
}
