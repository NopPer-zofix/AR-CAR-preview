package com.driveview.ar.feature.listings.data

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.QueryMap

interface CarApi {
    @GET("cars")
    suspend fun search(
        @Query("bodyType") bodyTypes: List<String>,
        @Query("fuel") fuels: List<String>,
        @QueryMap filters: Map<String, String>
    ): CarPageDto

    @GET("cars/count")
    suspend fun count(
        @Query("bodyType") bodyTypes: List<String>,
        @Query("fuel") fuels: List<String>,
        @QueryMap filters: Map<String, String>
    ): CountDto

    @GET("cars/price-histogram")
    suspend fun priceHistogram(
        @Query("bodyType") bodyTypes: List<String>,
        @Query("fuel") fuels: List<String>,
        @QueryMap filters: Map<String, String>
    ): PriceHistogramDto

    @GET("cars/locations")
    suspend fun locations(): List<String>
}

@Serializable
class CarPageDto(val items: List<CarDto>, val page: Int, val pageSize: Int, val total: Int)

@Serializable
class CarDto(
    val id: String,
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

@Serializable
class CountDto(val count: Int)

/** [min] and [max] are null when no car matches. */
@Serializable
class PriceHistogramDto(val min: Int?, val max: Int?, val buckets: List<Int>)
