package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import java.time.Instant

data class ListingListedV1(
    val symbol: Symbol,
    val name: String,
    val referencePrice: Price,
    val listedAt: Instant,
) {
    init {
        require(name.isNotBlank()) { "name 은 비어 있을 수 없다" }
        require(referencePrice.isOnTick()) { "referencePrice 는 그 가격대 호가 단위의 배수여야 한다: $referencePrice / ${referencePrice.tickSize()}" }
    }
}
