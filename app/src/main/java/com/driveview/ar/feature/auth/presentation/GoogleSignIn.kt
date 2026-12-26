package com.driveview.ar.feature.auth.presentation

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.driveview.ar.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

private const val TAG = "GoogleSignIn"

object GoogleSignIn {
    sealed interface Result {
        data class Token(val idToken: String) : Result

        data object Cancelled : Result

        data object Failed : Result
    }

    /** Shows Google's account picker. [context] must be an activity. */
    suspend fun requestIdToken(context: Context): Result {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isEmpty()) {
            Log.w(TAG, "GOOGLE_CLIENT_ID is missing from .env")
            return Result.Failed
        }
        val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val credential = CredentialManager.create(context).getCredential(context, request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                Result.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                Result.Failed
            }
        } catch (error: GetCredentialCancellationException) {
            // Google also reports a wrong SHA-1 or package name this way, so the reason is worth a log line.
            Log.i(TAG, "Sign-in was cancelled", error)
            Result.Cancelled
        } catch (error: GetCredentialException) {
            Log.w(TAG, "Sign-in failed", error)
            Result.Failed
        } catch (error: GoogleIdTokenParsingException) {
            Log.w(TAG, "Google sent an unreadable token", error)
            Result.Failed
        }
    }
}
