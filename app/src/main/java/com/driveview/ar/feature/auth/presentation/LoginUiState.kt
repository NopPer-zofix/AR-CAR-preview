package com.driveview.ar.feature.auth.presentation

data class LoginUiState(
    val isSignUp: Boolean = false,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val invalidFields: Set<LoginField> = emptySet(),
    val error: LoginError? = null,
    val isLoading: Boolean = false
)

/** [apiName] is the name the API uses for the field in its error answers. */
enum class LoginField(val apiName: String) {
    DISPLAY_NAME("displayName"),
    EMAIL("email"),
    PASSWORD("password")
}

enum class LoginError {
    WRONG_CREDENTIALS,
    EMAIL_TAKEN,
    EMAIL_HAS_PASSWORD,
    TOO_MANY_ATTEMPTS,
    GOOGLE_FAILED,
    OFFLINE,
    UNEXPECTED
}
