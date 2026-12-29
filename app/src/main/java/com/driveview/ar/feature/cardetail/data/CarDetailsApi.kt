package com.driveview.ar.feature.cardetail.data

import com.driveview.ar.BuildConfig
import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.Dealer
import com.driveview.ar.feature.cardetail.domain.Gearbox
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path

interface CarDetailsApi {
    @GET("cars/{id}")
    suspend fun find(@Path("id") id: String): CarDetailsDto
}

@Serializable
class CarDetailsDto(
    val id: String,
    val make: String,
    val model: String,
    val year: Int,
    val price: Int,
    val marketPrice: Int,
    val mileageKm: Int,
    val fuel: String,
    val gearbox: String,
    val powerKw: Int,
    val bodyType: String,
    val colour: String,
    val owners: Int,
    val equipment: List<String>,
    val images: List<String>,
    val modelUrl: String?,
    val dealer: DealerDto
)

@Serializable
class DealerDto(val name: String, val phone: String, val email: String, val address: String, val city: String)

internal fun CarDetailsDto.toCarDetails() = CarDetails(
    id = id,
    make = make,
    model = model,
    year = year,
    price = price,
    marketPrice = marketPrice,
    mileageKm = mileageKm,
    fuel = Fuel.entries.find { it.apiName == fuel },
    gearbox = Gearbox.entries.find { it.apiName == gearbox },
    powerKw = powerKw,
    bodyType = BodyType.entries.find { it.apiName == bodyType },
    colour = colour.ifBlank { null },
    owners = owners,
    equipment = equipment,
    // The API sends addresses relative to itself.
    imageUrls = images.map { BuildConfig.API_BASE_URL + it },
    hasAr = modelUrl != null,
    dealer = Dealer(
        name = dealer.name,
        phone = dealer.phone.ifBlank { null },
        email = dealer.email.ifBlank { null },
        address = dealer.address,
        city = dealer.city
    )
)
