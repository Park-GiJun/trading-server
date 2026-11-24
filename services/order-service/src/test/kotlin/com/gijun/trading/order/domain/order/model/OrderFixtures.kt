package com.gijun.trading.order.domain.order.model

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import java.time.Instant

object OrderFixtures {
    val ORDER = OrderId("11111111-2222-4333-8444-555555555555")
    val OTHER_ORDER = OrderId("99999999-8888-4777-8666-555555555555")
    val USER = UserId("3f2b8c1e-5a47-4d09-9e1b-6c7d8e9f0a1b")
    val SYMBOL = Symbol("TRDA")
    val NOW: Instant = Instant.parse("2026-11-22T03:00:00.123456Z")
    val LATER: Instant = NOW.plusSeconds(5)

    fun pending(
        orderId: OrderId = ORDER,
        idempotencyKey: String = "key-1",
        side: Side = Side.BUY,
        type: OrderType = OrderType.LIMIT,
        price: Long = 12_340,
        quantity: Long = 10,
    ): OrderModel =
        OrderModel.place(
            orderId = orderId,
            userId = USER,
            idempotencyKey = IdempotencyKey(idempotencyKey),
            symbol = SYMBOL,
            side = side,
            type = type,
            price = Price(price),
            quantity = Quantity(quantity),
            now = NOW,
        )

    fun open(
        orderId: OrderId = ORDER,
        idempotencyKey: String = "key-1",
        quantity: Long = 10,
    ): OrderModel = pending(orderId = orderId, idempotencyKey = idempotencyKey, quantity = quantity).holdPlaced(NOW)
}
