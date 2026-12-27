package com.driveview.ar.feature.search.domain

import com.driveview.ar.feature.listings.domain.CarSort
import kotlinx.coroutines.flow.Flow

data class SavedSearch(val filters: SearchFilters = SearchFilters(), val sort: CarSort = CarSort.NEWEST)

/** The last search, shared by the search and listings screens and kept when the app is closed. */
interface SavedSearchRepository {
    val search: Flow<SavedSearch>

    suspend fun saveFilters(filters: SearchFilters)

    suspend fun saveSort(sort: CarSort)
}
