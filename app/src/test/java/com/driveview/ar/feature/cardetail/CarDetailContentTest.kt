package com.driveview.ar.feature.cardetail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.driveview.ar.core.designsystem.DriveViewTheme
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.presentation.CarDetailActions
import com.driveview.ar.feature.cardetail.presentation.CarDetailContent
import com.driveview.ar.feature.cardetail.presentation.CarDetailUiState
import com.driveview.ar.feature.listings.domain.PriceVerdict
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarDetailContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: CarDetailUiState) = compose.setContent {
        DriveViewTheme {
            CarDetailContent(
                state,
                CarDetailActions(
                    onBack = { calls += "back" },
                    onViewInAr = { calls += "ar" },
                    onRetry = { calls += "retry" },
                    onFavouriteToggle = { calls += "favourite" }
                )
            )
        }
    }

    private fun show(car: CarDetails, verdict: PriceVerdict? = null) = show(CarDetailUiState.Content(car, verdict))

    private fun countOf(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true)
        .fetchSemanticsNodes().size

    @Test
    fun `loading shows a progress bar and can be left`() {
        show(CarDetailUiState.Loading)
        compose.onNodeWithContentDescription("Loading the car").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf("back"), calls)
    }

    @Test
    fun `a failure can be retried`() {
        show(CarDetailUiState.Failed)
        compose.onNodeWithText("Try again").performClick()
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun `a removed car is explained`() {
        show(CarDetailUiState.NotFound)
        compose.onNodeWithText("This car is no longer available.").assertIsDisplayed()
        assertEquals(0, countOf("Try again"))
    }

    @Test
    fun `the page shows price, facts, equipment and dealer`() {
        show(DEMO_CAR_DETAILS, PriceVerdict.GREAT)
        listOf(
            "Toyota Corolla",
            "€14,900",
            "Great price",
            "€1,900 below the market price of €16,800",
            "38,000 km",
            "Automatic",
            "90 kW (122 hp)",
            "Hatchback",
            "• Bluetooth",
            "Demo Motors",
            "1 Demo Street, Nicosia",
            "demo@example.com"
        ).forEach { compose.onNodeWithText(it, useUnmergedTree = true).performScrollTo().assertIsDisplayed() }

        // The bar at the bottom does not scroll away.
        compose.onNodeWithText("View in AR").assertIsDisplayed().performClick()
        assertEquals(listOf("ar"), calls)
    }

    @Test
    fun `missing values are named and AR is hidden without a model`() {
        show(
            DEMO_CAR_DETAILS.copy(
                fuel = null,
                gearbox = null,
                colour = null,
                equipment = emptyList(),
                marketPrice = 14_000,
                hasAr = false
            )
        )
        assertEquals(4, countOf("Not provided"))
        assertEquals(1, countOf("€900 above the market price of €14,000"))
        assertEquals(0, countOf("View in AR"))
    }

    @Test
    fun `a favourite has its heart switched on`() {
        show(CarDetailUiState.Content(DEMO_CAR_DETAILS, verdict = null, isFavourite = true))
        compose.onNodeWithContentDescription("Favourite").assertIsOn().performClick()
        assertEquals(listOf("favourite"), calls)
    }

    @Test
    fun `a car kept from before comes with an explanation`() {
        show(CarDetailUiState.Content(DEMO_CAR_DETAILS, verdict = null, isCached = true))
        compose.onNodeWithText("Cannot reach the server.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(listOf("retry"), calls)
    }
}
