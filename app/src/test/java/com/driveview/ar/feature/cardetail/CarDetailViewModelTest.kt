package com.driveview.ar.feature.cardetail

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.CarDetailsRepository
import com.driveview.ar.feature.cardetail.domain.GetCarDetailsUseCase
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CarDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private var answer: ApiResult<CarDetails> = ApiResult.Success(DEMO_CAR_DETAILS)
    private val requested = mutableListOf<String>()
    private val repository = object : CarDetailsRepository {
        override suspend fun find(id: String): ApiResult<CarDetails> {
            requested += id
            return answer
        }
    }

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun createViewModel() = CarDetailViewModel("1", GetCarDetailsUseCase(repository), GetPriceVerdictUseCase())

    @Test
    fun `the car is loaded and its price rated`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        assertEquals(CarDetailUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals(CarDetailUiState.Content(DEMO_CAR_DETAILS, PriceVerdict.GREAT), viewModel.uiState.value)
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
        assertEquals(null, (viewModel.uiState.value as CarDetailUiState.Content).verdict)
    }
}
