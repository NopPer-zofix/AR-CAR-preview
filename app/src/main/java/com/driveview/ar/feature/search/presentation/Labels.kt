package com.driveview.ar.feature.search.presentation

import androidx.annotation.StringRes
import com.driveview.ar.R
import com.driveview.ar.feature.search.domain.BodyType
import com.driveview.ar.feature.search.domain.Fuel

@get:StringRes
internal val BodyType.label: Int
    get() = when (this) {
        BodyType.SEDAN -> R.string.body_sedan
        BodyType.HATCHBACK -> R.string.body_hatchback
        BodyType.SUV -> R.string.body_suv
        BodyType.ESTATE -> R.string.body_estate
    }

@get:StringRes
internal val Fuel.label: Int
    get() = when (this) {
        Fuel.PETROL -> R.string.fuel_petrol
        Fuel.DIESEL -> R.string.fuel_diesel
        Fuel.HYBRID -> R.string.fuel_hybrid
        Fuel.ELECTRIC -> R.string.fuel_electric
    }
