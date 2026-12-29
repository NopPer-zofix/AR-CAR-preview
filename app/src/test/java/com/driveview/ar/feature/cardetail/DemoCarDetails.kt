package com.driveview.ar.feature.cardetail

import com.driveview.ar.feature.cardetail.domain.CarDetails
import com.driveview.ar.feature.cardetail.domain.Dealer
import com.driveview.ar.feature.cardetail.domain.Gearbox
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel

val DEMO_CAR_DETAILS = CarDetails(
    id = "1",
    make = "Toyota",
    model = "Corolla",
    year = 2021,
    price = 14_900,
    marketPrice = 16_800,
    mileageKm = 38_000,
    fuel = Fuel.HYBRID,
    gearbox = Gearbox.AUTOMATIC,
    powerKw = 90,
    bodyType = BodyType.HATCHBACK,
    colour = "Red",
    owners = 1,
    equipment = listOf("Bluetooth"),
    imageUrls = emptyList(),
    hasAr = true,
    dealer = Dealer("Demo Motors", "+357 00 000001", "demo@example.com", "1 Demo Street", "Nicosia")
)
