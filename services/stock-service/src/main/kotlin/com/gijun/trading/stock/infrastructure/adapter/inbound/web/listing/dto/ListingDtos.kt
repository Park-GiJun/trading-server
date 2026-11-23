package com.gijun.trading.stock.infrastructure.adapter.inbound.web.listing.dto

import com.gijun.trading.stock.application.dto.result.ListingResult
import java.time.Instant

data class ListingResponse(
    val symbol: String,
    val name: String,
    val tickSize: Long,
    val referencePrice: Long,
    val listedAt: Instant,
    val imagePath: String?,
) {
    companion object {
        fun from(result: ListingResult): ListingResponse =
            ListingResponse(
                symbol = result.symbol.value,
                name = result.name,
                tickSize = result.tickSize.value,
                referencePrice = result.referencePrice.value,
                listedAt = result.listedAt,
                imagePath = result.imagePath,
            )
    }
}
