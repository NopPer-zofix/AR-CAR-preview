package com.driveview.ar.feature.search.domain

import kotlinx.serialization.Serializable

/** An empty set or a null means that the filter is not used. */
@Serializable
data class SearchFilters(
    val bodyTypes: Set<BodyType> = emptySet(),
    val fuels: Set<Fuel> = emptySet(),
    val priceMin: Int? = null,
    val priceMax: Int? = null,
    val location: String? = null,
    val arOnly: Boolean = false
)

enum class BodyType(val apiName: String) {
    SEDAN("sedan"),
    HATCHBACK("hatchback"),
    SUV("suv"),
    ESTATE("estate")
}

enum class Fuel(val apiName: String) {
    PETROL("petrol"),
    DIESEL("diesel"),
    HYBRID("hybrid"),
    ELECTRIC("electric")
}

/** Number of cars in equal price steps from [min] to [max]. */
data class PriceHistogram(val min: Int, val max: Int, val buckets: List<Int>)
