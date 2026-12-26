package com.driveview.ar.core.network

import com.driveview.ar.feature.auth.data.AuthApi
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.create

private const val UNAUTHORIZED = 401
private const val SERVER_ERROR = 500

class TokenRefresherTest {
    private val server = MockWebServer()
    private val old = Tokens("old-access", "old-refresh")
    private val new = Tokens("example-access-token", "example-refresh-token")
    private val store = InMemoryTokenStore(old)
    private var refreshAnswer = ApiExample("auth/refresh").toMockResponse()
    private val seen = mutableListOf<String>()

    @Before
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val token = request.headers["Authorization"]
                synchronized(seen) { seen += "${request.target} $token" }
                return when {
                    request.target == "/auth/refresh" -> refreshAnswer
                    token == "Bearer ${new.accessToken}" -> MockResponse(body = "ok")
                    else -> MockResponse(code = UNAUTHORIZED)
                }
            }
        }
        server.start()
    }

    @After
    fun stop() = server.close()

    private fun get(): Int {
        val api = apiRetrofit(server.url("/").toString(), OkHttpClient()).create<AuthApi>()
        val client = OkHttpClient.Builder()
            .addInterceptor(TokenInterceptor(store))
            .authenticator(TokenRefresher(store, api))
            .build()
        return client.newCall(Request.Builder().url(server.url("/me")).build()).execute().use { it.code }
    }

    @Test
    fun `an expired token is refreshed and the request repeated`() {
        assertEquals(200, get())
        assertEquals(new, store.tokens.value)
        assertEquals(listOf("/me Bearer old-access", "/auth/refresh null", "/me Bearer ${new.accessToken}"), seen)
    }

    @Test
    fun `a refused refresh token ends the session`() {
        refreshAnswer = ApiExample("auth/refresh-invalid").toMockResponse()
        assertEquals(UNAUTHORIZED, get())
        assertNull(store.tokens.value)
    }

    @Test
    fun `a server fault does not sign the user out`() {
        refreshAnswer = MockResponse(code = SERVER_ERROR)
        assertEquals(UNAUTHORIZED, get())
        assertEquals(old, store.tokens.value)
    }

    @Test
    fun `a request without a session is not repeated`() = runTest {
        store.clear()
        assertEquals(UNAUTHORIZED, get())
        assertEquals(listOf("/me null"), seen)
    }
}
