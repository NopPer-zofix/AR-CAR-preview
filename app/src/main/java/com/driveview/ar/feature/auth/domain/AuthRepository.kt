package com.driveview.ar.feature.auth.domain

import com.driveview.ar.core.network.ApiResult
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val isSignedIn: Flow<Boolean>

    suspend fun signIn(email: String, password: String): ApiResult<Unit>

    suspend fun signUp(email: String, password: String, displayName: String): ApiResult<Unit>

    suspend fun signInWithGoogle(idToken: String): ApiResult<Unit>

    suspend fun signOut()
}
