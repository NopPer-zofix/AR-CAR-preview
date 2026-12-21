package com.driveview.ar.feature.search

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchViewModelTest {
    private val viewModel = SearchViewModel()

    @Test
    fun `toggling a body type selects and then clears it`() {
        viewModel.onBodyTypeToggle(BodyType.SUV)
        viewModel.onBodyTypeToggle(BodyType.SEDAN)
        assertEquals(setOf(BodyType.SUV, BodyType.SEDAN), viewModel.uiState.value.bodyTypes)

        viewModel.onBodyTypeToggle(BodyType.SUV)
        assertEquals(setOf(BodyType.SEDAN), viewModel.uiState.value.bodyTypes)
    }
}
