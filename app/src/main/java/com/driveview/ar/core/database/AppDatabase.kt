package com.driveview.ar.core.database

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.driveview.ar.feature.cardetail.data.ViewedCar
import com.driveview.ar.feature.cardetail.data.ViewedCarDao
import com.driveview.ar.feature.listings.data.CarDao
import com.driveview.ar.feature.listings.data.CarEntity
import com.driveview.ar.feature.search.data.SavedValue
import com.driveview.ar.feature.search.data.SavedValueDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Holds only copies and conveniences, so it may be emptied at any time. Raise the version after changing a table. */
@Database(entities = [CarEntity::class, SavedValue::class, ViewedCar::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun carDao(): CarDao

    abstract fun savedValueDao(): SavedValueDao

    abstract fun viewedCarDao(): ViewedCarDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder<AppDatabase>(context, "driveview.db")
            .setDriver(AndroidSQLiteDriver())
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun carDao(database: AppDatabase): CarDao = database.carDao()

    @Provides
    fun savedValueDao(database: AppDatabase): SavedValueDao = database.savedValueDao()

    @Provides
    fun viewedCarDao(database: AppDatabase): ViewedCarDao = database.viewedCarDao()
}
