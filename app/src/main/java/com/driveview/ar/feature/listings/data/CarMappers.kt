package com.driveview.ar.feature.listings.data

import com.driveview.ar.BuildConfig
import com.driveview.ar.feature.listings.domain.Car
import com.driveview.ar.feature.search.domain.Fuel

internal fun CarDto.toEntity(position: Int) = CarEntity(
    id = id,
    position = position,
    make = make,
    model = model,
    year = year,
    price = price,
    marketPrice = marketPrice,
    mileageKm = mileageKm,
    fuel = fuel,
    imageUrl = imageUrl,
    modelUrl = modelUrl
)

internal fun CarEntity.toCar() = Car(
    id = id,
    make = make,
    model = model,
    year = year,
    price = price,
    marketPrice = marketPrice,
    mileageKm = mileageKm,
    fuel = Fuel.entries.find { it.apiName == fuel },
    // The API sends addresses relative to itself.
    imageUrl = imageUrl?.let { BuildConfig.API_BASE_URL + it },
    hasAr = modelUrl != null
)
