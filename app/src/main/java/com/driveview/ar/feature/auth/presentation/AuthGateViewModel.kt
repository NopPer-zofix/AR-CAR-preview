package com.driveview.ar.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveview.ar.feature.auth.domain.ObserveAuthStateUseCase
import com.driveview.ar.feature.auth.domain.SignOutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AuthGateViewModel @Inject constructor(
    observeAuthState: ObserveAuthStateUseCase,
    private val signOut: SignOutUseCase
) : ViewModel() {
    /** Null until the stored session has been read, so that a signed-in user never sees the login screen flash. */
    val isSignedIn: StateFlow<Boolean?> = observeAuthState().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onSignOut() {
        viewModelScope.launch { signOut() }
    }
}
