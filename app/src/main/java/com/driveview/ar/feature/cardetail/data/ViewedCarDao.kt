package com.driveview.ar.feature.cardetail.data

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert

/** A car page that was opened before. [json] is the API's answer, so new facts need no new columns. */
@Entity(tableName = "viewed_cars")
data class ViewedCar(@PrimaryKey val id: String, val json: String, val viewedAtMillis: Long)

@Dao
interface ViewedCarDao {
    @Query("SELECT * FROM viewed_cars WHERE id = :id")
    suspend fun find(id: String): ViewedCar?

    @Upsert
    suspend fun save(car: ViewedCar)

    @Query("DELETE FROM viewed_cars WHERE id = :id")
    suspend fun delete(id: String)

    @Query(
        """
        DELETE FROM viewed_cars WHERE id NOT IN
        (SELECT id FROM viewed_cars ORDER BY viewedAtMillis DESC LIMIT :count)
        """
    )
    suspend fun keepLatest(count: Int)
}
