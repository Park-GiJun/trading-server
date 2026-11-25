package com.gijun.trading.order.infrastructure.adapter.inbound.web.order.dto

import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.application.dto.command.PlaceOrderCommand
import com.gijun.trading.order.application.dto.result.PlaceOrderResult
import com.gijun.trading.order.domain.order.enums.OrderStatus
import com.gijun.trading.order.domain.order.vo.IdempotencyKey

data class PlaceOrderRequest(
    val symbol: String,
    val side: Side,
    val type: OrderType,
    val price: Long,
    val quantity: Long,
) {
    fun toCommand(
        userId: UserId,
        idempotencyKey: IdempotencyKey,
    ): PlaceOrderCommand =
        PlaceOrderCommand(
            userId = userId,
            idempotencyKey = idempotencyKey,
            symbol = Symbol(symbol),
            side = side,
            type = type,
            price = Price(price),
            quantity = Quantity(quantity),
        )
}

data class PlaceOrderResponse(
    val orderId: String,
    val status: OrderStatus,
) {
    companion object {
        fun from(result: PlaceOrderResult): PlaceOrderResponse = PlaceOrderResponse(orderId = result.orderId.value, status = result.status)
    }
}
