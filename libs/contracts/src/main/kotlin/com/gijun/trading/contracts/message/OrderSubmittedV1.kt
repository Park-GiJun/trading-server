package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId

data class OrderSubmittedV1(
    val orderId: OrderId,
    val userId: UserId,
    val symbol: Symbol,
    val side: Side,
    val type: OrderType,
    val price: Price,
    val quantity: Quantity,
) {
    init {
        require(quantity.isPositive()) { "주문 수량은 0보다 커야 한다: $quantity" }
    }
}
