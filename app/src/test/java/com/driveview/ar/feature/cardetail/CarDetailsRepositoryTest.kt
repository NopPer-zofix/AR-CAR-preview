package com.driveview.ar.feature.cardetail

import com.driveview.ar.BuildConfig
import com.driveview.ar.core.network.ApiExample
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.apiRetrofit
import com.driveview.ar.feature.cardetail.data.CarDetailsRepositoryImpl
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.Dealer
import com.driveview.ar.feature.cardetail.domain.Gearbox
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import retrofit2.create

class CarDetailsRepositoryTest {
    private val server = MockWebServer()
    private val repository by lazy {
        CarDetailsRepositoryImpl(apiRetrofit(server.url("/api/v1/").toString(), OkHttpClient()).create())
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
}
