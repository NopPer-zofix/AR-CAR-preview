package com.driveview.ar.feature.auth

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.auth.domain.AuthRepository
import com.driveview.ar.feature.auth.domain.SignInWithEmailUseCase
import com.driveview.ar.feature.auth.domain.SignInWithGoogleUseCase
import com.driveview.ar.feature.auth.domain.SignUpUseCase
import com.driveview.ar.feature.auth.presentation.LoginError
import com.driveview.ar.feature.auth.presentation.LoginField
import com.driveview.ar.feature.auth.presentation.LoginUiState
import com.driveview.ar.feature.auth.presentation.LoginViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val repository = FakeAuthRepository()
    private val viewModel = LoginViewModel(
        SignInWithEmailUseCase(repository),
        SignUpUseCase(repository),
        SignInWithGoogleUseCase(repository)
    )
    private val state get() = viewModel.uiState.value

    @Before
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun submit(email: String = " buyer@example.com ", password: String = "correct horse") {
        viewModel.onEmailChange(email)
        viewModel.onPasswordChange(password)
        viewModel.onSubmit()
    }

    @Test
    fun `a wrong password shows an error and keeps the email`() {
        submit()
        repository.answer.complete(ApiResult.Rejected(status = 401))

        assertEquals(LoginError.WRONG_CREDENTIALS, state.error)
        assertEquals(" buyer@example.com ", state.email)
        viewModel.onPasswordChange("another try")
        assertEquals(null, state.error)
    }

    @Test
    fun `invalid input is not sent`() {
        submit(email = "buyer@example", password = "")
        assertEquals(setOf(LoginField.EMAIL, LoginField.PASSWORD), state.invalidFields)

        viewModel.onModeToggle()
        submit(password = "short")
        assertEquals(setOf(LoginField.PASSWORD, LoginField.DISPLAY_NAME), state.invalidFields)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `a second tap while loading is ignored and success clears the password`() {
        submit()
        assertTrue(state.isLoading)
        viewModel.onSubmit()
        assertEquals(listOf("signIn buyer@example.com"), repository.calls)

        repository.answer.complete(ApiResult.Success(Unit))
        assertEquals(LoginUiState(), state)
    }

    @Test
    fun `signing up shows the fields the API refused`() {
        viewModel.onModeToggle()
        viewModel.onDisplayNameChange("Buyer")
        submit()
        repository.answer.complete(ApiResult.Rejected(status = 422, setOf("email")))

        assertEquals(listOf("signUp buyer@example.com Buyer"), repository.calls)
        assertEquals(setOf(LoginField.EMAIL), state.invalidFields)
        assertEquals(null, state.error)
    }

    @Test
    fun `each failure has its own message`() {
        val taken = ApiResult.Rejected(status = 409)
        assertEquals(LoginError.EMAIL_HAS_PASSWORD, errorAfter(taken) { viewModel.onGoogleToken("token") })
        assertEquals(LoginError.EMAIL_TAKEN, errorAfter(taken) { submit() })
        assertEquals(LoginError.TOO_MANY_ATTEMPTS, errorAfter(ApiResult.Rejected(status = 429)) { submit() })
        assertEquals(LoginError.UNEXPECTED, errorAfter(ApiResult.Rejected(status = 503)) { submit() })
        assertEquals(LoginError.OFFLINE, errorAfter(ApiResult.Unreachable) { submit() })
    }

    private fun errorAfter(answer: ApiResult<Unit>, action: () -> Unit): LoginError? {
        repository.answer = CompletableDeferred(answer)
        action()
        return state.error
    }
}

private class FakeAuthRepository : AuthRepository {
    var answer = CompletableDeferred<ApiResult<Unit>>()
    val calls = mutableListOf<String>()

    override val isSignedIn = flowOf(false)

    override suspend fun signIn(email: String, password: String): ApiResult<Unit> {
        calls += "signIn $email"
        return answer.await()
    }

    override suspend fun signUp(email: String, password: String, displayName: String): ApiResult<Unit> {
        calls += "signUp $email $displayName"
        return answer.await()
    }

    override suspend fun signInWithGoogle(idToken: String): ApiResult<Unit> {
        calls += "google"
        return answer.await()
    }

    override suspend fun signOut() = Unit
}
