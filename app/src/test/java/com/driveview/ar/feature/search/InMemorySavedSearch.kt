package com.driveview.ar.feature.search

import com.driveview.ar.feature.listings.domain.CarSort
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SavedSearchRepository
import com.driveview.ar.feature.search.domain.SearchFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class InMemorySavedSearch : SavedSearchRepository {
    override val search = MutableStateFlow(SavedSearch())

    override suspend fun saveFilters(filters: SearchFilters) = search.update { it.copy(filters = filters) }

    override suspend fun saveSort(sort: CarSort) = search.update { it.copy(sort = sort) }
}
