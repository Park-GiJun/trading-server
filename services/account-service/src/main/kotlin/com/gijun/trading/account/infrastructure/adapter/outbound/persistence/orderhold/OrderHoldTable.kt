package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.orderhold

import com.gijun.trading.account.domain.orderhold.enums.OrderHoldStatus
import com.gijun.trading.account.domain.orderhold.model.OrderHoldModel
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object OrderHoldTable : Table("order_hold") {
    val orderId = varchar("order_id", 36)
    val userId = varchar("user_id", 36)
    val symbol = varchar("symbol", 8)
    val side = enumerationByName<Side>("side", 8)
    val limitPrice = long("limit_price")
    val heldQuantity = long("held_quantity")
    val remainingQuantity = long("remaining_quantity")
    val cancelledQuantity = long("cancelled_quantity")
    val heldAmount = long("held_amount")
    val status = enumerationByName<OrderHoldStatus>("status", 16)

    override val primaryKey = PrimaryKey(orderId)

    fun toModel(row: ResultRow): OrderHoldModel =
        OrderHoldModel(
            orderId = OrderId(row[orderId]),
            userId = UserId(row[userId]),
            symbol = Symbol(row[symbol]),
            side = row[side],
            limitPrice = Price(row[limitPrice]),
            heldQuantity = Quantity(row[heldQuantity]),
            remainingQuantity = Quantity(row[remainingQuantity]),
            cancelledQuantity = Quantity(row[cancelledQuantity]),
            heldAmount = Amount(row[heldAmount]),
            status = row[status],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: OrderHoldModel,
    ) {
        statement[orderId] = model.orderId.value
        statement[userId] = model.userId.value
        statement[symbol] = model.symbol.value
        statement[side] = model.side
        statement[limitPrice] = model.limitPrice.value
        statement[heldQuantity] = model.heldQuantity.value
        assignProgress(statement, model)
    }

    fun assignProgress(
        statement: UpdateBuilder<*>,
        model: OrderHoldModel,
    ) {
        statement[remainingQuantity] = model.remainingQuantity.value
        statement[cancelledQuantity] = model.cancelledQuantity.value
        statement[heldAmount] = model.heldAmount.value
        statement[status] = model.status
    }
}
