package com.driveview.ar.feature.listings

import com.driveview.ar.feature.listings.domain.GetPriceVerdictUseCase
import com.driveview.ar.feature.listings.domain.PriceVerdict
import org.junit.Assert.assertEquals
import org.junit.Test

class PriceVerdictTest {
    @Test
    fun `the limits themselves count`() {
        val verdicts = listOf(8_999, 9_000, 9_001, 9_700, 9_701, 12_000).map {
            GetPriceVerdictUseCase()(price = it, marketPrice = 10_000)
        }
        val great = PriceVerdict.GREAT
        val good = PriceVerdict.GOOD
        assertEquals(listOf(great, great, good, good, null, null), verdicts)
    }

    @Test
    fun `without a market price there is no verdict`() {
        assertEquals(null, GetPriceVerdictUseCase()(price = 0, marketPrice = 0))
    }
}
