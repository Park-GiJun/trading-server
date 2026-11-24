package com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.trade

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.engine.domain.trade.model.TradeModel
import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object TradeTable : Table("trade") {
    val tradeId = varchar("trade_id", 32)
    val symbol = varchar("symbol", 8)
    val sequence = long("sequence")
    val price = long("price")
    val quantity = long("quantity")
    val buyOrderId = varchar("buy_order_id", 36)
    val sellOrderId = varchar("sell_order_id", 36)
    val buyerUserId = varchar("buyer_user_id", 36)
    val sellerUserId = varchar("seller_user_id", 36)
    val makerSide = enumerationByName<Side>("maker_side", 8)
    val executedAt = instant("executed_at")

    override val primaryKey = PrimaryKey(tradeId)

    fun toModel(row: ResultRow): TradeModel =
        TradeModel(
            tradeId = TradeId(row[tradeId]),
            symbol = Symbol(row[symbol]),
            sequence = EngineSequence(row[sequence]),
            price = Price(row[price]),
            quantity = Quantity(row[quantity]),
            buyOrderId = OrderId(row[buyOrderId]),
            sellOrderId = OrderId(row[sellOrderId]),
            buyerUserId = UserId(row[buyerUserId]),
            sellerUserId = UserId(row[sellerUserId]),
            makerSide = row[makerSide],
            executedAt = row[executedAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: TradeModel,
    ) {
        statement[tradeId] = model.tradeId.value
        statement[symbol] = model.symbol.value
        statement[sequence] = model.sequence.value
        statement[price] = model.price.value
        statement[quantity] = model.quantity.value
        statement[buyOrderId] = model.buyOrderId.value
        statement[sellOrderId] = model.sellOrderId.value
        statement[buyerUserId] = model.buyerUserId.value
        statement[sellerUserId] = model.sellerUserId.value
        statement[makerSide] = model.makerSide
        statement[executedAt] = model.executedAt
    }
}
