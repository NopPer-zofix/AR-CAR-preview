package com.driveview.ar.feature.auth.data

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.core.network.TokenStore
import com.driveview.ar.core.network.Tokens
import com.driveview.ar.core.network.apiCall
import com.driveview.ar.core.network.map
import com.driveview.ar.feature.auth.domain.AuthRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AuthRepositoryImpl @Inject constructor(private val api: AuthApi, private val store: TokenStore) :
    AuthRepository {
    override val isSignedIn: Flow<Boolean> = store.tokens.map { it != null }.distinctUntilChanged()

    override suspend fun signIn(email: String, password: String) =
        startSession { api.login(LoginRequest(email, password)) }

    override suspend fun signUp(email: String, password: String, displayName: String) =
        startSession { api.register(RegisterRequest(email, password, displayName)) }

    override suspend fun signInWithGoogle(idToken: String) = startSession { api.google(GoogleRequest(idToken)) }

    override suspend fun signOut() = store.clear()

    private suspend fun startSession(call: suspend () -> Tokens): ApiResult<Unit> = apiCall(call).map { store.save(it) }
}

@Module
@InstallIn(SingletonComponent::class)
interface AuthModule {
    @Binds
    fun authRepository(repository: AuthRepositoryImpl): AuthRepository
}
