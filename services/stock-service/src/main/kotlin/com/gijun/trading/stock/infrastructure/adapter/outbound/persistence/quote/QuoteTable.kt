package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.quote

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.stock.domain.quote.model.QuoteModel
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder
import org.jetbrains.exposed.v1.javatime.date

object QuoteTable : Table("quote") {
    val symbol = varchar("symbol", 8)
    val lastPrice = long("last_price")
    val lastTradeId = varchar("last_trade_id", 32)
    val dayOpen = long("day_open")
    val dayHigh = long("day_high")
    val dayLow = long("day_low")
    val dayVolume = long("day_volume")
    val tradingDate = date("trading_date")

    override val primaryKey = PrimaryKey(symbol)

    fun toModel(row: ResultRow): QuoteModel =
        QuoteModel(
            symbol = Symbol(row[symbol]),
            lastPrice = Price(row[lastPrice]),
            lastTradeId = TradeId(row[lastTradeId]),
            dayOpen = Price(row[dayOpen]),
            dayHigh = Price(row[dayHigh]),
            dayLow = Price(row[dayLow]),
            dayVolume = Quantity(row[dayVolume]),
            tradingDate = row[tradingDate],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: QuoteModel,
    ) {
        statement[symbol] = model.symbol.value
        assignQuote(statement, model)
    }

    fun assignQuote(
        statement: UpdateBuilder<*>,
        model: QuoteModel,
    ) {
        statement[lastPrice] = model.lastPrice.value
        statement[lastTradeId] = model.lastTradeId.value
        statement[dayOpen] = model.dayOpen.value
        statement[dayHigh] = model.dayHigh.value
        statement[dayLow] = model.dayLow.value
        statement[dayVolume] = model.dayVolume.value
        statement[tradingDate] = model.tradingDate
    }
}
