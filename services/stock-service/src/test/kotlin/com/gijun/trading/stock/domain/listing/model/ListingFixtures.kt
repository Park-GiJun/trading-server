package com.gijun.trading.stock.domain.listing.model

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import java.time.Instant

object ListingFixtures {
    val LISTED_AT: Instant = Instant.parse("2026-11-22T03:00:00.123456Z")

    fun registered(
        symbol: String = "TRDA",
        name: String = "트레이드에이",
        tickSize: Long = 10,
        referencePrice: Long = 12_340,
    ): ListingModel =
        ListingModel(
            symbol = Symbol(symbol),
            name = name,
            tickSize = tickSize,
            referencePrice = referencePrice,
            status = ListingStatus.REGISTERED,
            listedAt = null,
        )

    fun listed(
        symbol: String = "TRDA",
        listedAt: Instant = LISTED_AT,
    ): ListingModel = registered(symbol = symbol).list(listedAt)
}
