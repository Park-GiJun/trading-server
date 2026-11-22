package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.Symbol
import java.time.Instant

data class ListingListedV1(
    val symbol: Symbol,
    val name: String,
    val tickSize: Long,
    val referencePrice: Long,
    val listedAt: Instant,
) {
    init {
        require(name.isNotBlank()) { "name 은 비어 있을 수 없다" }
        require(tickSize > 0) { "tickSize 는 0보다 커야 한다: $tickSize" }
        require(referencePrice > 0) { "referencePrice 는 0보다 커야 한다: $referencePrice" }
        require(referencePrice % tickSize == 0L) { "referencePrice 는 tickSize 의 배수여야 한다: $referencePrice / $tickSize" }
    }

    companion object {
        private const val EVENT_ID_PREFIX = "listing-listed:"

        fun eventIdOf(symbol: Symbol): String = EVENT_ID_PREFIX + symbol.value
    }
}
