package com.gijun.trading.stock.domain.listing.model

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TickSize
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import java.time.Instant

object ListingFixtures {
    val LISTED_AT: Instant = Instant.parse("2026-11-22T03:00:00.123456Z")

    fun registered(
        symbol: String = "TRDA",
        name: String = "트레이드에이",
        tickSize: Long = 10,
        referencePrice: Long = 12_340,
        imagePath: String? = null,
    ): ListingModel =
        ListingModel(
            symbol = Symbol(symbol),
            name = name,
            tickSize = TickSize(tickSize),
            referencePrice = Price(referencePrice),
            status = ListingStatus.REGISTERED,
            listedAt = null,
            imagePath = imagePath,
        )

    fun listed(
        symbol: String = "TRDA",
        listedAt: Instant = LISTED_AT,
        imagePath: String? = null,
    ): ListingModel = registered(symbol = symbol, imagePath = imagePath).list(listedAt)
}
