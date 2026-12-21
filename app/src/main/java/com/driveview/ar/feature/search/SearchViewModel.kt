package com.driveview.ar.feature.search

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class BodyType { SEDAN, HATCHBACK, SUV, ESTATE }

data class SearchUiState(val bodyTypes: Set<BodyType> = emptySet())

@HiltViewModel
class SearchViewModel @Inject constructor() : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    fun onBodyTypeToggle(bodyType: BodyType) {
        _uiState.update { state ->
            val selected = state.bodyTypes
            state.copy(bodyTypes = if (bodyType in selected) selected - bodyType else selected + bodyType)
        }
    }
}
