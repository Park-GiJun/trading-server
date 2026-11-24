package com.gijun.trading.engine.domain

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.engine.domain.orderbook.model.BookOrderModel
import com.gijun.trading.engine.domain.orderbook.model.OrderBookModel
import java.time.Instant

object EngineFixtures {
    val SYMBOL = Symbol("TRDA")
    val NOW: Instant = Instant.parse("2026-11-22T03:00:00.123456Z")

    fun orderId(number: Int): OrderId = OrderId("00000000-0000-4000-8000-" + number.toString().padStart(12, '0'))

    fun userId(number: Int): UserId = UserId("user-$number")

    fun order(
        number: Int,
        side: Side,
        price: Long,
        quantity: Long,
        user: Int = number,
        symbol: Symbol = SYMBOL,
    ): BookOrderModel =
        BookOrderModel.arrived(
            orderId = orderId(number),
            symbol = symbol,
            userId = userId(user),
            side = side,
            price = Price(price),
            quantity = Quantity(quantity),
            sequence = EngineSequence(number.toLong()),
        )

    fun buy(
        number: Int,
        price: Long,
        quantity: Long,
        user: Int = number,
    ): BookOrderModel = order(number, Side.BUY, price, quantity, user)

    fun sell(
        number: Int,
        price: Long,
        quantity: Long,
        user: Int = number,
    ): BookOrderModel = order(number, Side.SELL, price, quantity, user)

    fun book(vararg orders: BookOrderModel): OrderBookModel = OrderBookModel.restore(SYMBOL, orders.toList())
}
