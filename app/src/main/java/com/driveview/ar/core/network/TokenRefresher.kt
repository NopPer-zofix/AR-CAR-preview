package com.driveview.ar.core.network

import com.driveview.ar.feature.auth.data.AuthApi
import com.driveview.ar.feature.auth.data.RefreshRequest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

private const val AUTHORIZATION = "Authorization"
private const val UNAUTHORIZED = 401
private const val INVALID_REQUEST = 422

private fun Request.withToken(tokens: Tokens): Request =
    newBuilder().header(AUTHORIZATION, "Bearer ${tokens.accessToken}").build()

/** Adds the access token to every request. OkHttp calls this on its own threads, so blocking is fine. */
@Singleton
class TokenInterceptor @Inject constructor(private val store: TokenStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val tokens = runBlocking { store.tokens.first() }
        return chain.proceed(if (tokens == null) chain.request() else chain.request().withToken(tokens))
    }
}

/** Gets new tokens when the API answers 401, then repeats the request once. */
@Singleton
class TokenRefresher @Inject constructor(private val store: TokenStore, private val authApi: AuthApi) : Authenticator {
    // Requests that fail together wait here, so only the first of them refreshes.
    @Synchronized
    override fun authenticate(route: Route?, response: Response): Request? = runBlocking {
        val sent = response.request.header(AUTHORIZATION)
        val stored = store.tokens.first()
        when {
            sent == null || stored == null || response.priorResponse != null -> null
            sent != "Bearer ${stored.accessToken}" -> response.request.withToken(stored)
            else -> refresh(stored)?.let { response.request.withToken(it) }
        }
    }

    private suspend fun refresh(old: Tokens): Tokens? =
        when (val result = apiCall { authApi.refresh(RefreshRequest(old.refreshToken)) }) {
            is ApiResult.Success -> result.value.also { store.replace(old, it) }

            is ApiResult.Rejected -> {
                // Only a refused token ends the session. A server fault must not sign anyone out.
                if (result.status == UNAUTHORIZED || result.status == INVALID_REQUEST) store.replace(old, null)
                null
            }

            ApiResult.Unreachable -> null
        }
}
