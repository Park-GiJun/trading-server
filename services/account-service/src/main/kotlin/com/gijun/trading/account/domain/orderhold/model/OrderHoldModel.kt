package com.gijun.trading.account.domain.orderhold.model

import com.gijun.trading.account.domain.orderhold.enums.OrderHoldStatus
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId

data class OrderHoldModel(
    val orderId: OrderId,
    val userId: UserId,
    val symbol: Symbol,
    val side: Side,
    val limitPrice: Price,
    val heldQuantity: Quantity,
    val remainingQuantity: Quantity,
    val cancelledQuantity: Quantity,
    val heldAmount: Amount,
    val status: OrderHoldStatus,
) {
    init {
        require(heldQuantity.isPositive()) { "묶은 수량은 0보다 커야 한다: $orderId $heldQuantity" }
        require(remainingQuantity + cancelledQuantity <= heldQuantity) {
            "남은 수량과 취소 수량의 합은 묶은 수량을 넘을 수 없다: $orderId $remainingQuantity + $cancelledQuantity > $heldQuantity"
        }
        require(heldAmount == heldAmountOf(side, limitPrice, remainingQuantity)) {
            "묶인 대금이 맞지 않다: $orderId $side $heldAmount / $limitPrice x $remainingQuantity"
        }
        require(status == statusOf(remainingQuantity, cancelledQuantity)) {
            "상태가 수량과 맞지 않다: $orderId $status remaining=$remainingQuantity cancelled=$cancelledQuantity"
        }
    }

    fun filledQuantity(): Quantity = heldQuantity - remainingQuantity - cancelledQuantity

    fun isHeld(): Boolean = status == OrderHoldStatus.HELD

    fun applyTrade(quantity: Quantity): OrderHoldModel {
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $orderId $quantity" }
        require(quantity <= remainingQuantity) { "남은 수량보다 많이 체결할 수 없다: $orderId $remainingQuantity < $quantity" }
        return reduced(remaining = remainingQuantity - quantity, cancelled = cancelledQuantity)
    }

    fun applyCancel(quantity: Quantity): OrderHoldModel {
        require(quantity.isPositive()) { "취소 수량은 0보다 커야 한다: $orderId $quantity" }
        require(quantity <= remainingQuantity) { "남은 수량보다 많이 취소할 수 없다: $orderId $remainingQuantity < $quantity" }
        return reduced(remaining = remainingQuantity - quantity, cancelled = cancelledQuantity + quantity)
    }

    fun releasedAmount(quantity: Quantity): Amount = heldAmountOf(side, limitPrice, quantity)

    private fun reduced(
        remaining: Quantity,
        cancelled: Quantity,
    ): OrderHoldModel =
        copy(
            remainingQuantity = remaining,
            cancelledQuantity = cancelled,
            heldAmount = heldAmountOf(side, limitPrice, remaining),
            status = statusOf(remaining, cancelled),
        )

    companion object {
        fun place(
            orderId: OrderId,
            userId: UserId,
            symbol: Symbol,
            side: Side,
            limitPrice: Price,
            quantity: Quantity,
        ): OrderHoldModel =
            OrderHoldModel(
                orderId = orderId,
                userId = userId,
                symbol = symbol,
                side = side,
                limitPrice = limitPrice,
                heldQuantity = quantity,
                remainingQuantity = quantity,
                cancelledQuantity = Quantity.ZERO,
                heldAmount = heldAmountOf(side, limitPrice, quantity),
                status = OrderHoldStatus.HELD,
            )

        private fun heldAmountOf(
            side: Side,
            limitPrice: Price,
            quantity: Quantity,
        ): Amount =
            when (side) {
                Side.BUY -> limitPrice * quantity
                Side.SELL -> Amount.ZERO
            }

        private fun statusOf(
            remaining: Quantity,
            cancelled: Quantity,
        ): OrderHoldStatus =
            when {
                remaining.isPositive() -> OrderHoldStatus.HELD
                cancelled.isPositive() -> OrderHoldStatus.RELEASED
                else -> OrderHoldStatus.SETTLED
            }
    }
}
