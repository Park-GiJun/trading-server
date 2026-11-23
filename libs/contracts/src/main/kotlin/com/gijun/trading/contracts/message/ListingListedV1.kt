package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TickSize
import java.time.Instant

data class ListingListedV1(
    val symbol: Symbol,
    val name: String,
    val tickSize: TickSize,
    val referencePrice: Price,
    val listedAt: Instant,
) {
    init {
        require(name.isNotBlank()) { "name 은 비어 있을 수 없다" }
        require(referencePrice.isOnTick(tickSize)) { "referencePrice 는 tickSize 의 배수여야 한다: $referencePrice / $tickSize" }
    }
}
