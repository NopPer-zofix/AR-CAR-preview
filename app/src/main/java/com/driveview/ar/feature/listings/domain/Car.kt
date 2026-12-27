package com.driveview.ar.feature.listings.domain

import com.driveview.ar.feature.search.domain.Fuel

data class Car(
    val id: String,
    val make: String,
    val model: String,
    val year: Int,
    val price: Int,
    val marketPrice: Int,
    val mileageKm: Int,
    /** Null when the API knows a fuel that this version of the app does not. */
    val fuel: Fuel?,
    val imageUrl: String?,
    val hasAr: Boolean
)

data class CarPage(val cars: List<Car>, val total: Int, val hasMore: Boolean)

enum class CarSort(val apiName: String) {
    NEWEST("newest"),
    PRICE_ASC("priceAsc"),
    PRICE_DESC("priceDesc"),
    MILEAGE_ASC("mileageAsc"),
    YEAR_DESC("yearDesc")
}
