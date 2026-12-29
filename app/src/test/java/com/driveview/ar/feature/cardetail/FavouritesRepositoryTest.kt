package com.driveview.ar.feature.cardetail

import com.driveview.ar.core.network.ApiExample
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.apiRetrofit
import com.driveview.ar.feature.cardetail.data.FavouritesRepositoryImpl
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.create

private const val CAR = "00000000-0000-4000-9000-000000000007"

class FavouritesRepositoryTest {
    private val server = MockWebServer()
    private val repository by lazy {
        FavouritesRepositoryImpl(apiRetrofit(server.url("/api/v1/").toString(), OkHttpClient()).create())
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    private suspend fun <T> answerWith(name: String, call: suspend () -> ApiResult<T>): ApiResult<T> {
        val example = ApiExample(name)
        server.enqueue(example.toMockResponse())
        val result = call()
        val request = server.takeRequest()
        assertEquals("${example.method} ${example.path}", "${request.method} ${request.target}")
        return result
    }

    @Test
    fun `requests match the API`() = runTest {
        assertEquals(ApiResult.Success(true), answerWith("favourites/list") { repository.isFavourite(CAR) })
        assertEquals(ApiResult.Success(false), answerWith("favourites/list") { repository.isFavourite("other") })
        assertEquals(ApiResult.Success(Unit), answerWith("favourites/add") { repository.setFavourite(CAR, true) })
        assertEquals(ApiResult.Success(Unit), answerWith("favourites/remove") { repository.setFavourite(CAR, false) })
    }

    @Test
    fun `a missing session is refused`() = runTest {
        val result = answerWith("favourites/list-without-token") { repository.isFavourite(CAR) }
        assertEquals(ApiResult.Rejected(status = 401), result)
    }
}
