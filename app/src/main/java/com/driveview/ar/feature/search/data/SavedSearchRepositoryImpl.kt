package com.driveview.ar.feature.search.data

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert
import com.driveview.ar.feature.listings.domain.CarSort
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SavedSearchRepository
import com.driveview.ar.feature.search.domain.SearchFilters
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val FILTERS = "filters"
private const val SORT = "sort"

@Entity(tableName = "saved_values")
data class SavedValue(@PrimaryKey val name: String, val content: String)

@Dao
interface SavedValueDao {
    @Query("SELECT content FROM saved_values WHERE name = :name")
    fun observe(name: String): Flow<String?>

    @Upsert
    suspend fun save(value: SavedValue)
}

class SavedSearchRepositoryImpl @Inject constructor(private val dao: SavedValueDao) : SavedSearchRepository {
    override val search: Flow<SavedSearch> = combine(dao.observe(FILTERS), dao.observe(SORT)) { filters, sort ->
        SavedSearch(
            filters = filters?.let(::readFilters) ?: SearchFilters(),
            sort = CarSort.entries.find { it.name == sort } ?: CarSort.NEWEST
        )
    }.distinctUntilChanged()

    override suspend fun saveFilters(filters: SearchFilters) =
        dao.save(SavedValue(FILTERS, Json.encodeToString(SearchFilters.serializer(), filters)))

    override suspend fun saveSort(sort: CarSort) = dao.save(SavedValue(SORT, sort.name))
}

// Filters saved by an older version of the app may no longer be readable. Starting without filters is fine then.
private fun readFilters(json: String): SearchFilters? = try {
    Json.decodeFromString(SearchFilters.serializer(), json)
} catch (_: SerializationException) {
    null
}

@Module
@InstallIn(SingletonComponent::class)
interface SavedSearchModule {
    @Binds
    fun savedSearchRepository(repository: SavedSearchRepositoryImpl): SavedSearchRepository
}
