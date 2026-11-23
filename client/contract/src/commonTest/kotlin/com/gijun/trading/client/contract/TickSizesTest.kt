package com.gijun.trading.client.contract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TickSizesTest {
    @Test
    fun tickSizeFollowsPriceBandOfAdr0010() {
        listOf(
            1L to 1L,
            1_999L to 1L,
            2_000L to 5L,
            4_999L to 5L,
            5_000L to 10L,
            19_999L to 10L,
            20_000L to 50L,
            49_999L to 50L,
            50_000L to 100L,
            199_999L to 100L,
            200_000L to 500L,
            499_999L to 500L,
            500_000L to 1_000L,
        ).forEach { (price, tick) -> assertEquals(tick, TickSizes.of(price), "$price") }
    }

    @Test
    fun zeroOrNegativePriceHasNoTickSize() {
        assertFailsWith<IllegalArgumentException> { TickSizes.of(0) }
        assertFailsWith<IllegalArgumentException> { TickSizes.of(-10) }
    }

    @Test
    fun onTickMeansMultipleOfItsBand() {
        assertTrue(TickSizes.isOnTick(1_999))
        assertTrue(TickSizes.isOnTick(2_005))
        assertFalse(TickSizes.isOnTick(2_001))
        assertTrue(TickSizes.isOnTick(72_300))
        assertFalse(TickSizes.isOnTick(72_350))
        assertFalse(TickSizes.isOnTick(0))
        assertFalse(TickSizes.isOnTick(-5))
    }

    @Test
    fun snapRoundsDownToItsBandAndStaysPositive() {
        assertEquals(72_300, TickSizes.snap(72_399))
        assertEquals(2_000, TickSizes.snap(2_004))
        assertEquals(1_999, TickSizes.snap(1_999))
        assertEquals(1, TickSizes.snap(0))
        assertEquals(1, TickSizes.snap(-100))
    }

    @Test
    fun upAndDownCrossBandBoundaries() {
        assertEquals(2_000, TickSizes.up(1_999))
        assertEquals(2_005, TickSizes.up(2_000))
        assertEquals(1_999, TickSizes.down(2_000))
        assertEquals(19_990, TickSizes.down(20_000))
        assertEquals(20_050, TickSizes.up(20_000))
        assertEquals(499_500, TickSizes.down(500_000))
        assertEquals(1, TickSizes.down(1))
    }

    @Test
    fun stepMovesThatManyTicksAndKeepsPricesOnTick() {
        assertEquals(2_010, TickSizes.step(1_998, 4))
        assertEquals(1_998, TickSizes.step(2_005, -3))
        assertEquals(72_300, TickSizes.step(72_300, 0))
        (1L..30_000L step 7L).forEach { price ->
            assertTrue(TickSizes.isOnTick(TickSizes.step(price, 3)), "$price")
            assertTrue(TickSizes.isOnTick(TickSizes.step(price, -3)), "$price")
        }
    }
}
