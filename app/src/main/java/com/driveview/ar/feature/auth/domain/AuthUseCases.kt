package com.driveview.ar.feature.auth.domain

import com.driveview.ar.core.network.ApiResult
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveAuthStateUseCase @Inject constructor(private val repository: AuthRepository) {
    operator fun invoke(): Flow<Boolean> = repository.isSignedIn
}

class SignInWithEmailUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): ApiResult<Unit> =
        repository.signIn(email.trim(), password)
}

class SignUpUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String, displayName: String): ApiResult<Unit> =
        repository.signUp(email.trim(), password, displayName.trim())
}

class SignInWithGoogleUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(idToken: String): ApiResult<Unit> = repository.signInWithGoogle(idToken)
}

class SignOutUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke() = repository.signOut()
}
