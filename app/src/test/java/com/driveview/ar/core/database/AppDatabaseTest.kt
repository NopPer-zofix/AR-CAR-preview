package com.driveview.ar.core.database

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.driveview.ar.feature.cardetail.data.ViewedCar
import com.driveview.ar.feature.listings.data.CarEntity
import com.driveview.ar.feature.listings.domain.CarSort
import com.driveview.ar.feature.search.data.SavedSearchRepositoryImpl
import com.driveview.ar.feature.search.data.SavedValue
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.SavedSearch
import com.driveview.ar.feature.search.domain.SearchFilters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AppDatabaseTest {
    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>(RuntimeEnvironment.getApplication())
        .setDriver(AndroidSQLiteDriver())
        .build()

    @After
    fun close() = database.close()

    private fun car(id: String, position: Int) = CarEntity(
        id = id,
        position = position,
        make = "Toyota",
        model = "Corolla",
        year = 2021,
        price = 14_900,
        marketPrice = 16_800,
        mileageKm = 38_000,
        fuel = "hybrid",
        imageUrl = null,
        modelUrl = null
    )

    @Test
    fun `cars keep their order and are replaced together`() = runTest {
        val dao = database.carDao()
        dao.replaceAll(listOf(car("b", 0), car("c", 1)))
        dao.add(listOf(car("a", 2)))
        assertEquals(listOf("b", "c", "a"), dao.getAll().map { it.id })

        dao.replaceAll(listOf(car("d", 0)))
        assertEquals(listOf(car("d", 0)), dao.getAll())
    }

    @Test
    fun `the last search is remembered`() = runTest {
        val repository = SavedSearchRepositoryImpl(database.savedValueDao())
        assertEquals(SavedSearch(), repository.search.first())

        val filters = SearchFilters(bodyTypes = setOf(BodyType.SUV), priceMax = 20_000, location = "Paphos")
        repository.saveFilters(filters)
        repository.saveSort(CarSort.MILEAGE_ASC)
        assertEquals(SavedSearch(filters, CarSort.MILEAGE_ASC), repository.search.first())
    }

    @Test
    fun `filters that cannot be read are ignored`() = runTest {
        database.savedValueDao().save(SavedValue("filters", """{"fuels": ["STEAM"]}"""))
        val repository = SavedSearchRepositoryImpl(database.savedValueDao())
        assertEquals(SavedSearch(), repository.search.first())
    }

    @Test
    fun `only the latest viewed cars are kept`() = runTest {
        val dao = database.viewedCarDao()
        listOf("old" to 1L, "new" to 3L, "middle" to 2L).forEach { (id, time) -> dao.save(ViewedCar(id, "{}", time)) }
        dao.keepLatest(2)
        assertEquals(listOf(null, "middle", "new"), listOf("old", "middle", "new").map { dao.find(it)?.id })

        dao.delete("new")
        assertEquals(null, dao.find("new"))
    }
}
