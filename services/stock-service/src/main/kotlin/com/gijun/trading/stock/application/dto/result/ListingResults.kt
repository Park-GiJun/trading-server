package com.gijun.trading.stock.application.dto.result

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TickSize
import com.gijun.trading.stock.domain.listing.model.ListingModel
import java.time.Instant

data class ListingResult(
    val symbol: Symbol,
    val name: String,
    val tickSize: TickSize,
    val referencePrice: Price,
    val listedAt: Instant,
    val imagePath: String?,
) {
    companion object {
        fun from(model: ListingModel): ListingResult =
            ListingResult(
                symbol = model.symbol,
                name = model.name,
                tickSize = model.tickSize,
                referencePrice = model.referencePrice,
                listedAt = checkNotNull(model.listedAt) { "상장하지 않은 종목은 조회 결과로 내보내지 않는다: ${model.symbol}" },
                imagePath = model.imagePath,
            )
    }
}

data class ListRegisteredListingsResult(
    val listedSymbols: List<Symbol>,
)
