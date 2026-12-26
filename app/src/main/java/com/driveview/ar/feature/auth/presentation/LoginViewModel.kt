package com.driveview.ar.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.auth.domain.SignInWithEmailUseCase
import com.driveview.ar.feature.auth.domain.SignInWithGoogleUseCase
import com.driveview.ar.feature.auth.domain.SignUpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MIN_PASSWORD_LENGTH = 8
private const val MAX_PASSWORD_LENGTH = 128
private const val MAX_NAME_LENGTH = 80
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_CONFLICT = 409
private const val HTTP_TOO_MANY_REQUESTS = 429

// Catches typing mistakes only; the API has the final say.
private val EMAIL = Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""")

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val signIn: SignInWithEmailUseCase,
    private val signUp: SignUpUseCase,
    private val signInWithGoogle: SignInWithGoogleUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onDisplayNameChange(value: String) =
        _uiState.update { it.copy(displayName = value).withoutError(LoginField.DISPLAY_NAME) }

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value).withoutError(LoginField.EMAIL) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value).withoutError(LoginField.PASSWORD) }

    fun onModeToggle() = _uiState.update { it.copy(isSignUp = !it.isSignUp, invalidFields = emptySet(), error = null) }

    fun onSubmit() {
        val state = uiState.value
        val invalid = state.findInvalidFields()
        if (invalid.isNotEmpty()) {
            _uiState.update { it.copy(invalidFields = invalid, error = null) }
        } else {
            submit(conflict = LoginError.EMAIL_TAKEN, unauthorized = LoginError.WRONG_CREDENTIALS) {
                if (state.isSignUp) {
                    signUp(state.email, state.password, state.displayName)
                } else {
                    signIn(state.email, state.password)
                }
            }
        }
    }

    fun onGoogleToken(idToken: String) =
        submit(conflict = LoginError.EMAIL_HAS_PASSWORD, unauthorized = LoginError.GOOGLE_FAILED) {
            signInWithGoogle(idToken)
        }

    fun onGoogleFailed() = _uiState.update { it.copy(error = LoginError.GOOGLE_FAILED) }

    private fun submit(conflict: LoginError, unauthorized: LoginError, call: suspend () -> ApiResult<Unit>) {
        if (uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, invalidFields = emptySet(), error = null) }
        viewModelScope.launch {
            val result = call()
            _uiState.update { state ->
                when (result) {
                    // This ViewModel outlives the login screen, so the password must not stay in it.
                    is ApiResult.Success -> LoginUiState()

                    is ApiResult.Rejected -> {
                        val fields = LoginField.entries.filter { it.apiName in result.fields }.toSet()
                        val error = when (result.status) {
                            HTTP_UNAUTHORIZED -> unauthorized
                            HTTP_CONFLICT -> conflict
                            HTTP_TOO_MANY_REQUESTS -> LoginError.TOO_MANY_ATTEMPTS
                            else -> LoginError.UNEXPECTED.takeIf { fields.isEmpty() }
                        }
                        state.copy(isLoading = false, invalidFields = fields, error = error)
                    }

                    ApiResult.Unreachable -> state.copy(isLoading = false, error = LoginError.OFFLINE)
                }
            }
        }
    }
}

private fun LoginUiState.withoutError(field: LoginField) = copy(invalidFields = invalidFields - field, error = null)

private fun LoginUiState.findInvalidFields(): Set<LoginField> = buildSet {
    if (!EMAIL.matches(email.trim())) add(LoginField.EMAIL)
    // An existing password is only checked for being there: the rules may have been different when it was chosen.
    val shortest = if (isSignUp) MIN_PASSWORD_LENGTH else 1
    if (password.length !in shortest..MAX_PASSWORD_LENGTH) add(LoginField.PASSWORD)
    if (isSignUp && displayName.trim().length !in 1..MAX_NAME_LENGTH) add(LoginField.DISPLAY_NAME)
}
