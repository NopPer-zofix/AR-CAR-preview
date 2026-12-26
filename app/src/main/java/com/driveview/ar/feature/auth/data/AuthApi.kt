package com.driveview.ar.feature.auth.data

import com.driveview.ar.core.network.Tokens
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Tokens

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Tokens

    @POST("auth/google")
    suspend fun google(@Body request: GoogleRequest): Tokens

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): Tokens
}

@Serializable
class LoginRequest(val email: String, val password: String)

@Serializable
class RegisterRequest(val email: String, val password: String, val displayName: String)

@Serializable
class GoogleRequest(val idToken: String)

@Serializable
class RefreshRequest(val refreshToken: String)
