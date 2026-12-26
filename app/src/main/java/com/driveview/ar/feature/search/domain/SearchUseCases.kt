package com.driveview.ar.feature.search.domain

import com.driveview.ar.core.network.ApiResult
import com.driveview.ar.feature.listings.domain.CarRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest

private const val DEBOUNCE_MILLIS = 300L

class ObserveMatchCountUseCase @Inject constructor(private val repository: CarRepository) {
    operator fun invoke(filters: Flow<SearchFilters>): Flow<ApiResult<Int>> =
        filters.mapLatestDebounced(repository::count)
}

/** Has a null value when no car matches. The price filter is ignored, so that the chart shows what it hides. */
class ObservePriceHistogramUseCase @Inject constructor(private val repository: CarRepository) {
    operator fun invoke(filters: Flow<SearchFilters>): Flow<ApiResult<PriceHistogram?>> =
        filters.mapLatestDebounced(repository::priceHistogram)
}

class GetLocationsUseCase @Inject constructor(private val repository: CarRepository) {
    suspend operator fun invoke(): ApiResult<List<String>> = repository.locations()
}

// A new value cancels both the wait and a request that is still running, so an old answer never arrives late.
@OptIn(ExperimentalCoroutinesApi::class)
private fun <T, R> Flow<T>.mapLatestDebounced(transform: suspend (T) -> R): Flow<R> = mapLatest {
    delay(DEBOUNCE_MILLIS)
    transform(it)
}
