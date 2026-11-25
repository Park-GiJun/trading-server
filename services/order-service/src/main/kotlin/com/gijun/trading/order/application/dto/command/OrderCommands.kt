package com.gijun.trading.order.application.dto.command

import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.domain.order.vo.IdempotencyKey

data class PlaceOrderCommand(
    val userId: UserId,
    val idempotencyKey: IdempotencyKey,
    val symbol: Symbol,
    val side: Side,
    val type: OrderType,
    val price: Price,
    val quantity: Quantity,
)
