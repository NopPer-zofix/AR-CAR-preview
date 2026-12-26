package com.driveview.ar.feature.search.presentation

import com.driveview.ar.feature.search.domain.PriceHistogram
import com.driveview.ar.feature.search.domain.SearchFilters

data class SearchUiState(
    val filters: SearchFilters = SearchFilters(),
    /** Null until the first answer and after a failure. While [isLoading], it still belongs to the old filters. */
    val matchCount: Int? = null,
    val isLoading: Boolean = true,
    /** Null when no car matches or nothing has been loaded yet. */
    val histogram: PriceHistogram? = null,
    val locations: List<String> = emptyList(),
    val hasFailed: Boolean = false
) {
    val hasNoMatch: Boolean get() = matchCount == 0 && !isLoading
}
