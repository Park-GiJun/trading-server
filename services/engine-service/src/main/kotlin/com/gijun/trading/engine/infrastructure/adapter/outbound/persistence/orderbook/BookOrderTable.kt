package com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.orderbook

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.engine.domain.orderbook.enums.BookOrderStatus
import com.gijun.trading.engine.domain.orderbook.model.BookOrderModel
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object BookOrderTable : Table("book_order") {
    val orderId = varchar("order_id", 36)
    val symbol = varchar("symbol", 8)
    val userId = varchar("user_id", 36)
    val side = enumerationByName<Side>("side", 8)
    val price = long("price")
    val quantity = long("quantity")
    val remainingQuantity = long("remaining_quantity")
    val cancelledQuantity = long("cancelled_quantity")
    val sequence = long("sequence")
    val status = enumerationByName<BookOrderStatus>("status", 16)

    override val primaryKey = PrimaryKey(orderId)

    fun toModel(row: ResultRow): BookOrderModel =
        BookOrderModel(
            orderId = OrderId(row[orderId]),
            symbol = Symbol(row[symbol]),
            userId = UserId(row[userId]),
            side = row[side],
            price = Price(row[price]),
            quantity = Quantity(row[quantity]),
            remainingQuantity = Quantity(row[remainingQuantity]),
            cancelledQuantity = Quantity(row[cancelledQuantity]),
            sequence = EngineSequence(row[sequence]),
            status = row[status],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: BookOrderModel,
    ) {
        statement[orderId] = model.orderId.value
        statement[symbol] = model.symbol.value
        statement[userId] = model.userId.value
        statement[side] = model.side
        statement[price] = model.price.value
        statement[quantity] = model.quantity.value
        statement[sequence] = model.sequence.value
        assignProgress(statement, model)
    }

    fun assignProgress(
        statement: UpdateBuilder<*>,
        model: BookOrderModel,
    ) {
        statement[remainingQuantity] = model.remainingQuantity.value
        statement[cancelledQuantity] = model.cancelledQuantity.value
        statement[status] = model.status
    }
}
