package com.driveview.ar.feature.listings

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.listings.domain.CarPage
import com.driveview.ar.feature.listings.domain.CarRepository
import com.driveview.ar.feature.listings.domain.CarSort
import com.driveview.ar.feature.listings.domain.GetCachedCarsUseCase
import com.driveview.ar.feature.listings.domain.GetPriceVerdictUseCase
import com.driveview.ar.feature.listings.domain.PriceVerdict
import com.driveview.ar.feature.listings.domain.SearchCarsUseCase
import com.driveview.ar.feature.listings.presentation.ListingsUiState
import com.driveview.ar.feature.listings.presentation.ListingsViewModel
import com.driveview.ar.feature.listings.presentation.Load
import com.driveview.ar.feature.search.InMemorySavedSearch
import com.driveview.ar.feature.search.domain.PriceHistogram
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SearchFilters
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
class ListingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val savedSearch = InMemorySavedSearch()
    private val repository = FakeCarRepository()

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun listings(test: suspend TestScope.(ListingsViewModel) -> Unit) = runTest(dispatcher) {
        val viewModel = ListingsViewModel(
            savedSearch,
            SearchCarsUseCase(repository),
            GetCachedCarsUseCase(repository),
            GetPriceVerdictUseCase()
        )
        advanceUntilIdle()
        test(viewModel)
    }

    private val ListingsViewModel.state: ListingsUiState get() = uiState.value
    private val ListingsViewModel.ids: List<String> get() = state.cars.map { it.car.id }

    @Test
    fun `the first page uses the saved filters and rates the prices`() {
        val filters = SearchFilters(arOnly = true)
        savedSearch.search.value = SavedSearch(filters, CarSort.PRICE_ASC)
        listings { viewModel ->
            assertEquals(listOf(SavedSearch(filters, CarSort.PRICE_ASC) to 1), repository.requests)
            assertEquals(listOf("1", "2"), viewModel.ids)
            assertEquals(PriceVerdict.GREAT, viewModel.state.cars.first().verdict)
            assertEquals(CarSort.PRICE_ASC, viewModel.state.sort)
            assertEquals(null, viewModel.state.loading)
        }
    }

    @Test
    fun `the next page is added once and without repeated cars`() = listings { viewModel ->
        repeat(2) { viewModel.onLoadMore() }
        assertEquals(Load.NEXT_PAGE, viewModel.state.loading)
        advanceUntilIdle()

        assertEquals(listOf("1", "2", "3"), viewModel.ids)
        assertFalse(viewModel.state.hasMore)
        viewModel.onLoadMore()
        advanceUntilIdle()
        assertEquals(listOf(1, 2), repository.requests.map { it.second })
    }

    @Test
    fun `a failed next page keeps the cars and can be repeated`() = listings { viewModel ->
        repository.isReachable = false
        viewModel.onLoadMore()
        advanceUntilIdle()
        assertEquals(Load.NEXT_PAGE, viewModel.state.failed)
        assertEquals(listOf("1", "2"), viewModel.ids)

        repository.isReachable = true
        viewModel.onLoadMore()
        advanceUntilIdle()
        assertEquals(null, viewModel.state.failed)
        assertEquals(listOf("1", "2", "3"), viewModel.ids)
    }

    @Test
    fun `an offline start shows the last results until the API is back`() {
        repository.isReachable = false
        repository.cache = listOf(demoCar("cached"))
        listings { viewModel ->
            assertEquals(listOf("cached"), viewModel.ids)
            assertTrue(viewModel.state.isCached)
            assertFalse(viewModel.state.hasMore)

            repository.isReachable = true
            viewModel.onRefresh()
            assertEquals(Load.REFRESH, viewModel.state.loading)
            advanceUntilIdle()
            assertEquals(listOf("1", "2"), viewModel.ids)
            assertFalse(viewModel.state.isCached)
        }
    }

    @Test
    fun `an offline start without earlier results is an error`() {
        repository.isReachable = false
        listings { viewModel ->
            assertEquals(Load.FIRST_PAGE, viewModel.state.failed)
            assertFalse(viewModel.state.isCached)
        }
    }

    @Test
    fun `a new order starts again and drops a page that is still loading`() = listings { viewModel ->
        viewModel.onLoadMore()
        advanceTimeBy(1)
        viewModel.onSortChange(CarSort.YEAR_DESC)
        advanceUntilIdle()

        assertEquals(CarSort.YEAR_DESC, viewModel.state.sort)
        assertEquals(listOf("1", "2"), viewModel.ids)
        assertEquals(SavedSearch(sort = CarSort.YEAR_DESC) to 1, repository.requests.last())
    }
}

/** Has three cars on two pages. The second page repeats a car of the first. */
private class FakeCarRepository : CarRepository {
    val requests = mutableListOf<Pair<SavedSearch, Int>>()
    var isReachable = true
    var cache = emptyList<Car>()

    override suspend fun search(search: SavedSearch, page: Int): ApiResult<CarPage> {
        requests += search to page
        delay(100)
        val ids = if (page == 1) listOf("1", "2") else listOf("2", "3")
        return when {
            isReachable -> ApiResult.Success(CarPage(ids.map { demoCar(it) }, total = 3, hasMore = page == 1))
            else -> ApiResult.Unreachable
        }
    }

    override suspend fun cachedCars() = cache

    override suspend fun count(filters: SearchFilters): ApiResult<Int> = ApiResult.Unreachable

    override suspend fun priceHistogram(filters: SearchFilters): ApiResult<PriceHistogram?> = ApiResult.Unreachable

    override suspend fun locations(): ApiResult<List<String>> = ApiResult.Unreachable
}
