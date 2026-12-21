package com.driveview.ar.feature.auth

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.driveview.ar.R
import com.driveview.ar.core.designsystem.PrimaryButton
import com.driveview.ar.core.designsystem.ScreenLayout

@Composable
fun LoginScreen(onSignIn: () -> Unit) {
    ScreenLayout(stringResource(R.string.login_title)) {
        Text(stringResource(R.string.login_tagline))
        PrimaryButton(stringResource(R.string.login_sign_in), onSignIn)
    }
}
