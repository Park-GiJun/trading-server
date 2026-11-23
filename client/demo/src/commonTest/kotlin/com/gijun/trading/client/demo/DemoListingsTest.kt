package com.gijun.trading.client.demo

import com.gijun.trading.client.demo.DemoListings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DemoListingsTest {
    private val symbol = Regex("[A-Z0-9]{2,8}")

    @Test
    fun 종목은_50개이고_코드와_이름이_겹치지_않는다() {
        assertEquals(50, DemoListings.ALL.size)
        assertEquals(50, DemoListings.ALL.map { it.symbol }.toSet().size)
        assertEquals(50, DemoListings.ALL.map { it.name }.toSet().size)
    }

    @Test
    fun 코드는_대문자_영숫자이고_기준가는_호가_단위의_배수다() {
        DemoListings.ALL.forEach { listing ->
            assertTrue(symbol.matches(listing.symbol), listing.symbol)
            assertTrue(listing.name.isNotBlank(), listing.symbol)
            assertTrue(listing.tickSize in setOf(10L, 50L, 100L), listing.symbol)
            assertTrue(listing.referencePrice > 0 && listing.referencePrice % listing.tickSize == 0L, listing.symbol)
            assertEquals("/listings/${listing.symbol}.webp", listing.imagePath)
        }
    }
}
