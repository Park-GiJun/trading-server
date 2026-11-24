package com.gijun.trading.stock.domain.candle.model

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import java.time.Instant
import java.time.temporal.ChronoUnit

data class CandleModel(
    val symbol: Symbol,
    val bucketStart: Instant,
    val open: Price,
    val high: Price,
    val low: Price,
    val close: Price,
    val volume: Quantity,
) {
    init {
        require(bucketStart == bucketStartOf(bucketStart)) { "bucketStart 는 분의 시작이어야 한다: $symbol $bucketStart" }
        require(low <= open && open <= high) { "시가는 저가와 고가 사이여야 한다: $symbol $low <= $open <= $high" }
        require(low <= close && close <= high) { "종가는 저가와 고가 사이여야 한다: $symbol $low <= $close <= $high" }
        require(volume.isPositive()) { "거래량은 0보다 커야 한다: $symbol $volume" }
    }

    fun covers(executedAt: Instant): Boolean = bucketStartOf(executedAt) == bucketStart

    fun add(
        price: Price,
        quantity: Quantity,
        executedAt: Instant,
    ): CandleModel {
        require(covers(executedAt)) { "다른 분의 체결이다: $symbol $bucketStart / $executedAt" }
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $symbol $quantity" }
        return copy(high = maxOf(high, price), low = minOf(low, price), close = price, volume = volume + quantity)
    }

    companion object {
        fun opened(
            symbol: Symbol,
            price: Price,
            quantity: Quantity,
            executedAt: Instant,
        ): CandleModel =
            CandleModel(
                symbol = symbol,
                bucketStart = bucketStartOf(executedAt),
                open = price,
                high = price,
                low = price,
                close = price,
                volume = quantity,
            )

        fun bucketStartOf(instant: Instant): Instant = instant.truncatedTo(ChronoUnit.MINUTES)
    }
}
