package com.driveview.ar.feature.auth.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.PrimaryButton
import com.driveview.ar.core.designsystem.ScreenLayout
import com.driveview.ar.core.designsystem.SecondaryButton
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(modifier: Modifier = Modifier, viewModel: LoginViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    ScreenLayout(stringResource(if (state.isSignUp) R.string.sign_up_title else R.string.login_title), modifier) {
        Text(stringResource(R.string.login_tagline))
        LoginFields(state, viewModel)
        state.error?.let { error ->
            Text(
                stringResource(error.message),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error
            )
        }
        if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        PrimaryButton(
            stringResource(if (state.isSignUp) R.string.sign_up_submit else R.string.login_sign_in),
            viewModel::onSubmit,
            enabled = !state.isLoading
        )
        SecondaryButton(
            stringResource(R.string.login_google),
            onClick = {
                scope.launch {
                    when (val result = GoogleSignIn.requestIdToken(context)) {
                        is GoogleSignIn.Result.Token -> viewModel.onGoogleToken(result.idToken)
                        GoogleSignIn.Result.Cancelled -> Unit
                        GoogleSignIn.Result.Failed -> viewModel.onGoogleFailed()
                    }
                }
            },
            enabled = !state.isLoading
        )
        TextButton(viewModel::onModeToggle, Modifier.fillMaxWidth(), enabled = !state.isLoading) {
            Text(stringResource(if (state.isSignUp) R.string.sign_up_to_login else R.string.login_to_sign_up))
        }
    }
}

@Composable
private fun LoginFields(state: LoginUiState, viewModel: LoginViewModel) {
    if (state.isSignUp) {
        LoginTextField(
            value = state.displayName,
            onValueChange = viewModel::onDisplayNameChange,
            label = R.string.login_name,
            error = R.string.login_name_invalid.takeIf { LoginField.DISPLAY_NAME in state.invalidFields }
        )
    }
    LoginTextField(
        value = state.email,
        onValueChange = viewModel::onEmailChange,
        label = R.string.login_email,
        error = R.string.login_email_invalid.takeIf { LoginField.EMAIL in state.invalidFields },
        keyboardType = KeyboardType.Email
    )
    val passwordError = if (state.isSignUp) R.string.sign_up_password_invalid else R.string.login_password_invalid
    LoginTextField(
        value = state.password,
        onValueChange = viewModel::onPasswordChange,
        label = R.string.login_password,
        error = passwordError.takeIf { LoginField.PASSWORD in state.invalidFields },
        keyboardType = KeyboardType.Password,
        onDone = viewModel::onSubmit
    )
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes error: Int?,
    keyboardType: KeyboardType = KeyboardType.Text,
    onDone: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        supportingText = error?.let { { Text(stringResource(it)) } },
        isError = error != null,
        visualTransformation = when (keyboardType) {
            KeyboardType.Password -> PasswordVisualTransformation()
            else -> VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        singleLine = true
    )
}

@get:StringRes
private val LoginError.message: Int
    get() = when (this) {
        LoginError.WRONG_CREDENTIALS -> R.string.error_wrong_credentials
        LoginError.EMAIL_TAKEN -> R.string.error_email_taken
        LoginError.EMAIL_HAS_PASSWORD -> R.string.error_email_has_password
        LoginError.TOO_MANY_ATTEMPTS -> R.string.error_too_many_attempts
        LoginError.GOOGLE_FAILED -> R.string.error_google
        LoginError.OFFLINE -> R.string.error_offline
        LoginError.UNEXPECTED -> R.string.error_unexpected
    }
