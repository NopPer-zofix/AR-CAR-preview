package com.driveview.ar.feature.listings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.driveview.ar.core.designsystem.DriveViewTheme
import com.driveview.ar.feature.listings.domain.CarSort
import com.driveview.ar.feature.listings.domain.PriceVerdict
import com.driveview.ar.feature.listings.presentation.ListedCar
import com.driveview.ar.feature.listings.presentation.ListingsActions
import com.driveview.ar.feature.listings.presentation.ListingsContent
import com.driveview.ar.feature.listings.presentation.ListingsUiState
import com.driveview.ar.feature.listings.presentation.Load
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ListingsContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val content = ListingsUiState(
        cars = listOf(ListedCar(demoCar("1"), PriceVerdict.GREAT)),
        total = 1,
        loading = null
    )

    private fun show(state: ListingsUiState) = compose.setContent {
        DriveViewTheme {
            ListingsContent(
                state,
                ListingsActions(
                    onRefresh = { calls += "refresh" },
                    onLoadMore = { calls += "more" },
                    onSortChange = { calls += it.name },
                    onEditFilters = { calls += "filters" },
                    onOpenCar = { calls += "open $it" }
                )
            )
        }
    }

    @Test
    fun `loading shows a progress bar`() {
        show(ListingsUiState())
        compose.onNodeWithContentDescription("Loading cars").assertIsDisplayed()
    }

    @Test
    fun `an empty result leads back to the filters`() {
        show(ListingsUiState(loading = null))
        compose.onNodeWithText("No cars match your filters.").assertIsDisplayed()
        compose.onNodeWithText("Change filters").performClick()
        assertEquals(listOf("filters"), calls)
    }

    @Test
    fun `an error can be retried`() {
        show(ListingsUiState(loading = null, failed = Load.FIRST_PAGE))
        compose.onNodeWithText("Try again").performClick()
        assertEquals(listOf("refresh"), calls)
    }

    @Test
    fun `a car shows its facts and badges and can be opened`() {
        show(content)
        listOf("1 car · Newest first", "€14,900", "2021 · 38,000 km · Hybrid", "AR", "Great price").forEach {
            compose.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed()
        }
        compose.onNodeWithText("Toyota Corolla 1").performClick()
        assertEquals(listOf("open 1"), calls)
    }

    @Test
    fun `cached cars come with an explanation`() {
        show(content.copy(isCached = true, failed = Load.FIRST_PAGE))
        compose.onNodeWithText("Cannot reach the server.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Toyota Corolla 1").assertIsDisplayed()
    }

    @Test
    fun `reaching the end asks for the next page`() {
        show(content.copy(hasMore = true))
        compose.waitForIdle()
        assertEquals(listOf("more"), calls)
    }

    @Test
    fun `an order can be chosen in the sheet`() {
        show(content)
        compose.onNodeWithText("Sort and filter").performClick()
        compose.onNodeWithText("Lowest price").performClick()
        assertEquals(listOf(CarSort.PRICE_ASC.name), calls)
    }
}
