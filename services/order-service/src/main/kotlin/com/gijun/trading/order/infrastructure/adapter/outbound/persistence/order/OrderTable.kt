package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order

import com.gijun.trading.contracts.vo.HoldRejectReason
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.domain.order.enums.OrderStatus
import com.gijun.trading.order.domain.order.model.OrderModel
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object OrderTable : Table("orders") {
    val orderId = varchar("order_id", 36)
    val userId = varchar("user_id", 36)
    val idempotencyKey = varchar("idempotency_key", IdempotencyKey.MAX_LENGTH)
    val symbol = varchar("symbol", 8)
    val side = enumerationByName<Side>("side", 8)
    val type = enumerationByName<OrderType>("type", 8)
    val price = long("price")
    val quantity = long("quantity")
    val filledQuantity = long("filled_quantity")
    val cancelledQuantity = long("cancelled_quantity")
    val status = enumerationByName<OrderStatus>("status", 24)
    val rejectReason = enumerationByName<HoldRejectReason>("reject_reason", 32).nullable()
    val createdAt = instant("created_at")
    val updatedAt = instant("updated_at")

    override val primaryKey = PrimaryKey(orderId)

    fun toModel(row: ResultRow): OrderModel =
        OrderModel(
            orderId = OrderId(row[orderId]),
            userId = UserId(row[userId]),
            idempotencyKey = IdempotencyKey(row[idempotencyKey]),
            symbol = Symbol(row[symbol]),
            side = row[side],
            type = row[type],
            price = Price(row[price]),
            quantity = Quantity(row[quantity]),
            filledQuantity = Quantity(row[filledQuantity]),
            cancelledQuantity = Quantity(row[cancelledQuantity]),
            status = row[status],
            rejectReason = row[rejectReason],
            createdAt = row[createdAt],
            updatedAt = row[updatedAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: OrderModel,
    ) {
        statement[orderId] = model.orderId.value
        statement[userId] = model.userId.value
        statement[idempotencyKey] = model.idempotencyKey.value
        statement[symbol] = model.symbol.value
        statement[side] = model.side
        statement[type] = model.type
        statement[price] = model.price.value
        statement[quantity] = model.quantity.value
        statement[createdAt] = model.createdAt
        assignProgress(statement, model)
    }

    fun assignProgress(
        statement: UpdateBuilder<*>,
        model: OrderModel,
    ) {
        statement[filledQuantity] = model.filledQuantity.value
        statement[cancelledQuantity] = model.cancelledQuantity.value
        statement[status] = model.status
        statement[rejectReason] = model.rejectReason
        statement[updatedAt] = model.updatedAt
    }
}
