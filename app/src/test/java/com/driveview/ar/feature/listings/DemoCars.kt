package com.driveview.ar.feature.listings

import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.search.domain.Fuel

fun demoCar(id: String, price: Int = 14_900) = Car(
    id = id,
    make = "Toyota",
    model = "Corolla $id",
    year = 2021,
    price = price,
    marketPrice = 16_800,
    mileageKm = 38_000,
    fuel = Fuel.HYBRID,
    imageUrl = null,
    hasAr = true
)
