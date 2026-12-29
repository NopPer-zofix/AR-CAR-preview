package com.driveview.ar.feature.cardetail

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.CarDetailsRepository
import com.driveview.ar.feature.cardetail.domain.FavouritesRepository
import com.driveview.ar.feature.cardetail.domain.GetCarDetailsUseCase
import com.driveview.ar.feature.cardetail.domain.GetViewedCarUseCase
import com.driveview.ar.feature.cardetail.domain.IsFavouriteUseCase
import com.driveview.ar.feature.cardetail.domain.ToggleFavouriteUseCase
import com.driveview.ar.feature.cardetail.presentation.CarDetailUiState
import com.driveview.ar.feature.cardetail.presentation.CarDetailViewModel
import com.driveview.ar.feature.listings.domain.GetPriceVerdictUseCase
import com.driveview.ar.feature.listings.domain.PriceVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CarDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private var answer: ApiResult<CarDetails> = ApiResult.Success(DEMO_CAR_DETAILS)
    private var viewed: CarDetails? = null
    private val requested = mutableListOf<String>()
    private val favourites = FakeFavourites()
    private val repository = object : CarDetailsRepository {
        override suspend fun find(id: String): ApiResult<CarDetails> {
            requested += id
            return answer
        }

        override suspend fun viewedBefore(id: String) = viewed
    }

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun createViewModel() = CarDetailViewModel(
        "1",
        GetCarDetailsUseCase(repository),
        GetViewedCarUseCase(repository),
        GetPriceVerdictUseCase(),
        IsFavouriteUseCase(favourites),
        ToggleFavouriteUseCase(favourites)
    )

    private val CarDetailViewModel.content get() = uiState.value as CarDetailUiState.Content

    @Test
    fun `the car is loaded and its price rated`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        assertEquals(CarDetailUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        val expected = CarDetailUiState.Content(DEMO_CAR_DETAILS, PriceVerdict.GREAT, isFavourite = false)
        assertEquals(expected, viewModel.uiState.value)
        assertEquals(listOf("1"), requested)
    }

    @Test
    fun `a removed car is not an error that can be retried`() = runTest(dispatcher) {
        answer = ApiResult.Rejected(status = 404)
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(CarDetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `other failures can be retried`() = runTest(dispatcher) {
        answer = ApiResult.Unreachable
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(CarDetailUiState.Failed, viewModel.uiState.value)

        answer = ApiResult.Success(DEMO_CAR_DETAILS.copy(price = 16_800))
        viewModel.onRetry()
        assertEquals(CarDetailUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(null, viewModel.content.verdict)
    }

    @Test
    fun `without a connection a viewed car is shown without its heart`() = runTest(dispatcher) {
        answer = ApiResult.Unreachable
        viewed = DEMO_CAR_DETAILS
        val viewModel = createViewModel()
        advanceUntilIdle()
        val expected = CarDetailUiState.Content(DEMO_CAR_DETAILS, PriceVerdict.GREAT, isCached = true)
        assertEquals(expected, viewModel.uiState.value)

        answer = ApiResult.Success(DEMO_CAR_DETAILS)
        viewModel.onRetry()
        advanceUntilIdle()
        assertFalse(viewModel.content.isCached)
        assertEquals(false, viewModel.content.isFavourite)
    }

    @Test
    fun `the page works when the favourites cannot be loaded`() = runTest(dispatcher) {
        favourites.isReachable = false
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(null, viewModel.content.isFavourite)
        viewModel.onFavouriteToggle()
        advanceUntilIdle()
        assertTrue(favourites.changes.isEmpty())
    }

    @Test
    fun `the heart changes at once and ignores a second tap while saving`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        repeat(2) { viewModel.onFavouriteToggle() }
        assertEquals(true, viewModel.content.isFavourite)
        advanceUntilIdle()
        assertEquals(listOf(true), favourites.changes)

        viewModel.onFavouriteToggle()
        advanceUntilIdle()
        assertEquals(false, viewModel.content.isFavourite)
        assertEquals(listOf(true, false), favourites.changes)
    }

    @Test
    fun `a heart that cannot be saved goes back with a message`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        favourites.isReachable = false
        viewModel.onFavouriteToggle()
        advanceUntilIdle()
        assertEquals(false, viewModel.content.isFavourite)
        assertTrue(viewModel.content.hasFavouriteFailed)

        favourites.isReachable = true
        viewModel.onFavouriteToggle()
        assertFalse(viewModel.content.hasFavouriteFailed)
    }
}

private class FakeFavourites : FavouritesRepository {
    var isReachable = true
    val changes = mutableListOf<Boolean>()

    override suspend fun isFavourite(carId: String): ApiResult<Boolean> =
        if (isReachable) ApiResult.Success(changes.lastOrNull() ?: false) else ApiResult.Unreachable

    override suspend fun setFavourite(carId: String, isFavourite: Boolean): ApiResult<Unit> {
        if (!isReachable) return ApiResult.Unreachable
        changes += isFavourite
        return ApiResult.Success(Unit)
    }
}
