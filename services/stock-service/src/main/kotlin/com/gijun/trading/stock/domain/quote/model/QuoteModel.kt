package com.gijun.trading.stock.domain.quote.model

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class QuoteModel(
    val symbol: Symbol,
    val lastPrice: Price,
    val lastTradeId: TradeId,
    val dayOpen: Price,
    val dayHigh: Price,
    val dayLow: Price,
    val dayVolume: Quantity,
    val tradingDate: LocalDate,
) {
    init {
        require(lastTradeId.symbol() == symbol) { "다른 종목의 체결이다: $symbol / $lastTradeId" }
        require(dayLow <= dayOpen && dayOpen <= dayHigh) { "시가는 저가와 고가 사이여야 한다: $symbol $dayLow <= $dayOpen <= $dayHigh" }
        require(dayLow <= lastPrice && lastPrice <= dayHigh) { "현재가는 저가와 고가 사이여야 한다: $symbol $dayLow <= $lastPrice <= $dayHigh" }
        require(dayVolume.isPositive()) { "거래량은 0보다 커야 한다: $symbol $dayVolume" }
    }

    fun isBehind(tradeId: TradeId): Boolean = tradeId.sequence() > lastTradeId.sequence()

    fun applyTrade(
        tradeId: TradeId,
        price: Price,
        quantity: Quantity,
        executedAt: Instant,
        zone: ZoneId,
    ): QuoteModel {
        require(tradeId.symbol() == symbol) { "다른 종목의 체결이다: $symbol / $tradeId" }
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $tradeId $quantity" }
        if (!isBehind(tradeId)) return this
        val date = tradingDateOf(executedAt, zone)
        if (date.isAfter(tradingDate)) return opened(symbol, tradeId, price, quantity, executedAt, zone)
        return copy(
            lastPrice = price,
            lastTradeId = tradeId,
            dayHigh = maxOf(dayHigh, price),
            dayLow = minOf(dayLow, price),
            dayVolume = dayVolume + quantity,
        )
    }

    companion object {
        fun opened(
            symbol: Symbol,
            tradeId: TradeId,
            price: Price,
            quantity: Quantity,
            executedAt: Instant,
            zone: ZoneId,
        ): QuoteModel =
            QuoteModel(
                symbol = symbol,
                lastPrice = price,
                lastTradeId = tradeId,
                dayOpen = price,
                dayHigh = price,
                dayLow = price,
                dayVolume = quantity,
                tradingDate = tradingDateOf(executedAt, zone),
            )

        fun tradingDateOf(
            executedAt: Instant,
            zone: ZoneId,
        ): LocalDate = executedAt.atZone(zone).toLocalDate()
    }
}
