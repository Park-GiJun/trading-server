package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.UserId

data class HoldPlacedV1(
    val orderId: OrderId,
    val userId: UserId,
    val side: Side,
    val heldAmount: Amount?,
    val heldQuantity: Quantity?,
) {
    init {
        when (side) {
            Side.BUY -> {
                require(heldAmount != null) { "매수는 heldAmount 가 있어야 한다" }
                require(!heldAmount.isZero()) { "heldAmount 는 0보다 커야 한다: $heldAmount" }
                require(heldQuantity == null) { "매수는 heldQuantity 가 null 이어야 한다" }
            }

            Side.SELL -> {
                require(heldQuantity != null) { "매도는 heldQuantity 가 있어야 한다" }
                require(heldQuantity.isPositive()) { "heldQuantity 는 0보다 커야 한다: $heldQuantity" }
                require(heldAmount == null) { "매도는 heldAmount 가 null 이어야 한다" }
            }
        }
    }

    companion object {
        fun buy(
            orderId: OrderId,
            userId: UserId,
            heldAmount: Amount,
        ): HoldPlacedV1 = HoldPlacedV1(orderId, userId, Side.BUY, heldAmount, null)

        fun sell(
            orderId: OrderId,
            userId: UserId,
            heldQuantity: Quantity,
        ): HoldPlacedV1 = HoldPlacedV1(orderId, userId, Side.SELL, null, heldQuantity)
    }
}
