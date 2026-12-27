package com.driveview.ar.feature.listings.data

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert

/** A car from the last search. [position] is its place in the results. */
@Entity(tableName = "cars")
data class CarEntity(
    @PrimaryKey val id: String,
    val position: Int,
    val make: String,
    val model: String,
    val year: Int,
    val price: Int,
    val marketPrice: Int,
    val mileageKm: Int,
    val fuel: String,
    val imageUrl: String?,
    val modelUrl: String?
)

@Dao
interface CarDao {
    @Query("SELECT * FROM cars ORDER BY position")
    suspend fun getAll(): List<CarEntity>

    @Upsert
    suspend fun add(cars: List<CarEntity>)

    @Query("DELETE FROM cars")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(cars: List<CarEntity>) {
        deleteAll()
        add(cars)
    }
}
