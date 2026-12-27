package com.driveview.ar.feature.listings.domain

import javax.inject.Inject

// Percent below the market price. Assumed in the roadmap; to be confirmed with the supervisor.
private const val GREAT_PERCENT = 10
private const val GOOD_PERCENT = 3
private const val WHOLE = 100

enum class PriceVerdict {
    GREAT,
    GOOD
}

class GetPriceVerdictUseCase @Inject constructor() {
    /** Null means that the price is nothing special. */
    operator fun invoke(price: Int, marketPrice: Int): PriceVerdict? {
        // Whole numbers keep a price of exactly 10 percent below the market on the right side of the limit.
        val saved = (marketPrice.toLong() - price) * WHOLE
        return when {
            marketPrice <= 0 -> null
            saved >= marketPrice.toLong() * GREAT_PERCENT -> PriceVerdict.GREAT
            saved >= marketPrice.toLong() * GOOD_PERCENT -> PriceVerdict.GOOD
            else -> null
        }
    }
}
