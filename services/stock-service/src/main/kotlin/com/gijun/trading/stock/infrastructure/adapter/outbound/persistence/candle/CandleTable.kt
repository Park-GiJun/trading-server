package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.candle

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.infrastructure.persistence.instant
import com.gijun.trading.stock.domain.candle.model.CandleModel
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object CandleTable : Table("candle_1m") {
    val symbol = varchar("symbol", 8)
    val bucketStart = instant("bucket_start")
    val open = long("open")
    val high = long("high")
    val low = long("low")
    val close = long("close")
    val volume = long("volume")

    override val primaryKey = PrimaryKey(symbol, bucketStart)

    fun toModel(row: ResultRow): CandleModel =
        CandleModel(
            symbol = Symbol(row[symbol]),
            bucketStart = row[bucketStart],
            open = Price(row[open]),
            high = Price(row[high]),
            low = Price(row[low]),
            close = Price(row[close]),
            volume = Quantity(row[volume]),
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: CandleModel,
    ) {
        statement[symbol] = model.symbol.value
        statement[bucketStart] = model.bucketStart
        statement[open] = model.open.value
        assignProgress(statement, model)
    }

    fun assignProgress(
        statement: UpdateBuilder<*>,
        model: CandleModel,
    ) {
        statement[high] = model.high.value
        statement[low] = model.low.value
        statement[close] = model.close.value
        statement[volume] = model.volume.value
    }
}
