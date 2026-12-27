package com.driveview.ar.feature.search

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.listings.domain.CarRepository
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel
import com.driveview.ar.feature.search.domain.GetLocationsUseCase
import com.driveview.ar.feature.search.domain.ObserveMatchCountUseCase
import com.driveview.ar.feature.search.domain.ObservePriceHistogramUseCase
import com.driveview.ar.feature.search.domain.PriceHistogram
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SearchFilters
import com.driveview.ar.feature.search.presentation.SearchViewModel
import com.driveview.ar.feature.search.presentation.isSelected
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeCarRepository()
    private val savedSearch = InMemorySavedSearch()

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun search(test: suspend TestScope.(SearchViewModel) -> Unit) = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        repository.counted.clear()
        repository.charted.clear()
        test(viewModel)
    }

    private fun createViewModel() = SearchViewModel(
        savedSearch,
        ObserveMatchCountUseCase(repository),
        ObservePriceHistogramUseCase(repository),
        GetLocationsUseCase(repository)
    )

    @Test
    fun `the first load shows all cars`() = search { viewModel ->
        val state = viewModel.uiState.value
        assertEquals(30, state.matchCount)
        assertEquals(HISTOGRAM, state.histogram)
        assertEquals(listOf("Larnaca", "Nicosia"), state.locations)
        assertFalse(state.isLoading)
    }

    @Test
    fun `quick changes lead to one request with the last filters`() = search { viewModel ->
        viewModel.onBodyTypeToggle(BodyType.SUV)
        advanceTimeBy(200)
        viewModel.onFuelToggle(Fuel.HYBRID)
        viewModel.onBodyTypeToggle(BodyType.SEDAN)
        viewModel.onBodyTypeToggle(BodyType.SUV)
        assertTrue(viewModel.uiState.value.isLoading)
        advanceUntilIdle()

        val expected = SearchFilters(bodyTypes = setOf(BodyType.SEDAN), fuels = setOf(Fuel.HYBRID))
        assertEquals(listOf(expected), repository.counted)
        assertEquals(expected, viewModel.uiState.value.filters)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `a slow old answer does not replace a newer one`() = search { viewModel ->
        repository.answerAfterMillis = 1_000
        repository.count = ApiResult.Success(5)
        viewModel.onArOnlyChange(true)
        advanceTimeBy(400)

        repository.count = ApiResult.Success(9)
        viewModel.onArOnlyChange(false)
        advanceTimeBy(1_000)
        assertEquals(30, viewModel.uiState.value.matchCount)
        advanceUntilIdle()
        assertEquals(9, viewModel.uiState.value.matchCount)
    }

    @Test
    fun `the price slider sets limits only away from its ends and keeps the chart`() = search { viewModel ->
        viewModel.onPriceChange(15_049f..50_000f)
        assertEquals(15_000, viewModel.uiState.value.filters.priceMin)
        assertEquals(null, viewModel.uiState.value.filters.priceMax)

        viewModel.onPriceChange(10_000f..20_010f)
        assertEquals(null, viewModel.uiState.value.filters.priceMin)
        assertEquals(20_000, viewModel.uiState.value.filters.priceMax)
        advanceUntilIdle()
        assertEquals(1, repository.counted.size)
        assertEquals(0, repository.charted.size)
    }

    @Test
    fun `moving one end of the slider leaves the other without a limit`() {
        repository.histogram = PriceHistogram(min = 12_750, max = 49_930, buckets = listOf(1, 1))
        search { viewModel ->
            viewModel.onPriceChange(12_750f..30_000f)
            assertEquals(SearchFilters(priceMax = 30_000), viewModel.uiState.value.filters)
            viewModel.onPriceChange(20_000f..49_930f)
            assertEquals(SearchFilters(priceMin = 20_000), viewModel.uiState.value.filters)
        }
    }

    @Test
    fun `filters survive closing the app and can be cleared`() = search { viewModel ->
        viewModel.onLocationToggle("Nicosia")
        viewModel.onArOnlyChange(true)
        val filters = SearchFilters(location = "Nicosia", arOnly = true)
        advanceUntilIdle()
        assertEquals(filters, filtersAfterRestart())

        viewModel.onLocationToggle("Nicosia")
        assertEquals(null, viewModel.uiState.value.filters.location)
        viewModel.onClear()
        advanceUntilIdle()
        assertEquals(SearchFilters(), filtersAfterRestart())
    }

    private fun TestScope.filtersAfterRestart(): SearchFilters {
        val viewModel = createViewModel()
        advanceUntilIdle()
        return viewModel.uiState.value.filters
    }

    @Test
    fun `a failure can be retried`() = search { viewModel ->
        repository.count = ApiResult.Unreachable
        viewModel.onArOnlyChange(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasFailed)
        assertEquals(null, viewModel.uiState.value.matchCount)

        repository.count = ApiResult.Success(3)
        viewModel.onRetry()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.hasFailed)
        assertEquals(3, viewModel.uiState.value.matchCount)
    }

    @Test
    fun `bars inside the chosen prices are highlighted`() {
        assertEquals(listOf(false, true, true, false), (0..3).map { HISTOGRAM.isSelected(it, 20_000..40_000) })
    }
}

private val HISTOGRAM = PriceHistogram(min = 10_000, max = 50_000, buckets = listOf(3, 9, 6, 12))

private class FakeCarRepository : CarRepository {
    var count: ApiResult<Int> = ApiResult.Success(30)
    var histogram = HISTOGRAM
    var answerAfterMillis = 0L
    val counted = mutableListOf<SearchFilters>()
    val charted = mutableListOf<SearchFilters>()

    override suspend fun count(filters: SearchFilters): ApiResult<Int> {
        counted += filters
        val answer = count
        delay(answerAfterMillis)
        return answer
    }

    override suspend fun priceHistogram(filters: SearchFilters): ApiResult<PriceHistogram?> {
        charted += filters
        return ApiResult.Success(histogram)
    }

    override suspend fun search(search: SavedSearch, page: Int) = ApiResult.Unreachable

    override suspend fun cachedCars() = emptyList<Car>()

    override suspend fun locations() = ApiResult.Success(listOf("Larnaca", "Nicosia"))
}
