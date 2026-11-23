package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId

data class OrderCancelledV1(
    val orderId: OrderId,
    val userId: UserId,
    val symbol: Symbol,
    val side: Side,
    val cancelledQuantity: Quantity,
    val filledQuantity: Quantity,
    val sequence: EngineSequence,
) {
    init {
        require(cancelledQuantity.isPositive()) { "취소 수량은 0보다 커야 한다: $cancelledQuantity" }
    }
}
