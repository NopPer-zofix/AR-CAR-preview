package com.driveview.ar.feature.cardetail.domain

import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel

/** Values are null when the seller did not give them, or when this version of the app does not know them. */
data class CarDetails(
    val id: String,
    val make: String,
    val model: String,
    val year: Int,
    val price: Int,
    val marketPrice: Int,
    val mileageKm: Int,
    val fuel: Fuel?,
    val gearbox: Gearbox?,
    val powerKw: Int,
    val bodyType: BodyType?,
    val colour: String?,
    val owners: Int,
    val equipment: List<String>,
    val imageUrls: List<String>,
    val hasAr: Boolean,
    val dealer: Dealer
)

enum class Gearbox(val apiName: String) {
    MANUAL("manual"),
    AUTOMATIC("automatic")
}

data class Dealer(val name: String, val phone: String?, val email: String?, val address: String, val city: String)
