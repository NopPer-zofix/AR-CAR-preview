package com.driveview.ar.feature.auth

import com.driveview.ar.core.network.ApiExample
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.InMemoryTokenStore
import com.driveview.ar.core.network.Tokens
import com.driveview.ar.core.network.apiRetrofit
import com.driveview.ar.feature.auth.data.AuthRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.create

class AuthRepositoryTest {
    private val server = MockWebServer()
    private val store = InMemoryTokenStore()
    private val repository by lazy {
        val retrofit = apiRetrofit(server.url("/api/v1/").toString(), OkHttpClient())
        AuthRepositoryImpl(retrofit.create(), store)
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    /** Answers with the example and checks that the app sent exactly the request in it. */
    private suspend fun answerWith(name: String, call: suspend () -> ApiResult<Unit>): ApiResult<Unit> {
        val example = ApiExample(name)
        server.enqueue(example.toMockResponse())
        val result = call()
        val request = server.takeRequest()
        assertEquals(example.method, request.method)
        assertEquals(example.path, request.target)
        assertEquals(example.requestBody, Json.parseToJsonElement(request.body?.utf8().orEmpty()))
        return result
    }

    @Test
    fun `signing in stores the tokens`() = runTest {
        assertFalse(repository.isSignedIn.first())
        val result = answerWith("auth/login") { repository.signIn("buyer@example.com", "correct horse") }

        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(Tokens("example-access-token", "example-refresh-token"), store.tokens.value)
        assertTrue(repository.isSignedIn.first())

        repository.signOut()
        assertFalse(repository.isSignedIn.first())
    }

    @Test
    fun `signing up and Google sign-in match the API`() = runTest {
        val signUp = answerWith("auth/register") { repository.signUp("buyer@example.com", "correct horse", "Buyer") }
        val google = answerWith("auth/google") { repository.signInWithGoogle("example-google-id-token") }
        assertEquals(listOf(ApiResult.Success(Unit), ApiResult.Success(Unit)), listOf(signUp, google))
    }

    @Test
    fun `a refusal keeps the status and the invalid fields`() = runTest {
        val wrong = answerWith("auth/login-wrong-password") { repository.signIn("buyer@example.com", "wrong password") }
        assertEquals(ApiResult.Rejected(status = 401), wrong)

        val invalid = answerWith("auth/register-invalid") { repository.signUp("not-an-email", "short", "") }
        assertEquals(ApiResult.Rejected(status = 422, setOf("email", "password", "displayName")), invalid)
        assertNull(store.tokens.value)
    }

    @Test
    fun `answers that are not from the API do not crash the app`() = runTest {
        server.enqueue(MockResponse(code = 502, body = "<html>Bad gateway</html>"))
        assertEquals(ApiResult.Rejected(status = 502), repository.signIn("a@b.co", "x"))

        server.enqueue(MockResponse(body = "<html>Hotel wifi</html>"))
        assertEquals(ApiResult.Unreachable, repository.signIn("a@b.co", "x"))

        server.close()
        assertEquals(ApiResult.Unreachable, repository.signIn("a@b.co", "x"))
    }
}
