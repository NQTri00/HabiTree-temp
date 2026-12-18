package com.mamxanh.app.core.components.design

import org.junit.Assert.assertEquals
import org.junit.Test

class BioCoinFormatTest {
    @Test
    fun belowThresholdRendersFullDigits() {
        assertEquals("0", formatCompactCoins(0))
        assertEquals("200", formatCompactCoins(200))
        assertEquals("4500", formatCompactCoins(4500))
        assertEquals("99999", formatCompactCoins(99_999))
    }

    @Test
    fun thresholdAndAboveUseCommaDecimalsWithSuffix() {
        assertEquals("100,00k", formatCompactCoins(100_000))
        assertEquals("125,40k", formatCompactCoins(125_400))
        assertEquals("999,99k", formatCompactCoins(999_990))
        assertEquals("1,00M", formatCompactCoins(1_000_000))
        assertEquals("100,00M", formatCompactCoins(100_000_000))
        assertEquals("1,50B", formatCompactCoins(1_500_000_000L))
        assertEquals("2,25T", formatCompactCoins(2_250_000_000_000L))
    }

    @Test
    fun negativeValuesPreserveSign() {
        assertEquals("-500", formatCompactCoins(-500))
        assertEquals("-1,25M", formatCompactCoins(-1_250_000))
    }
}
