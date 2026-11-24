package com.gijun.trading.engine.domain.orderbook.model

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.engine.domain.orderbook.enums.BookOrderStatus

data class BookOrderModel(
    val orderId: OrderId,
    val symbol: Symbol,
    val userId: UserId,
    val side: Side,
    val price: Price,
    val quantity: Quantity,
    val remainingQuantity: Quantity,
    val cancelledQuantity: Quantity,
    val sequence: EngineSequence,
    val status: BookOrderStatus,
) {
    init {
        require(quantity.isPositive()) { "주문 수량은 0보다 커야 한다: $orderId $quantity" }
        require(remainingQuantity + cancelledQuantity <= quantity) {
            "남은 수량과 취소 수량의 합은 주문 수량을 넘을 수 없다: $orderId $remainingQuantity + $cancelledQuantity > $quantity"
        }
        require(remainingQuantity.isZero() || cancelledQuantity.isZero()) {
            "취소는 남은 수량 전부에 걸린다: $orderId remaining=$remainingQuantity cancelled=$cancelledQuantity"
        }
        require(status == statusOf(remainingQuantity, cancelledQuantity)) {
            "상태가 수량과 맞지 않다: $orderId $status remaining=$remainingQuantity cancelled=$cancelledQuantity"
        }
    }

    fun filledQuantity(): Quantity = quantity - remainingQuantity - cancelledQuantity

    fun isOpen(): Boolean = status == BookOrderStatus.OPEN

    fun crosses(maker: BookOrderModel): Boolean =
        when (side) {
            Side.BUY -> maker.side == Side.SELL && price >= maker.price
            Side.SELL -> maker.side == Side.BUY && price <= maker.price
        }

    fun fill(quantity: Quantity): BookOrderModel {
        check(isOpen()) { "OPEN 주문만 체결할 수 있다: $orderId $status" }
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $orderId $quantity" }
        require(quantity <= remainingQuantity) { "남은 수량보다 많이 체결할 수 없다: $orderId $remainingQuantity < $quantity" }
        val remaining = remainingQuantity - quantity
        return copy(remainingQuantity = remaining, status = statusOf(remaining, cancelledQuantity))
    }

    fun cancel(): BookOrderModel {
        check(isOpen()) { "OPEN 주문만 취소할 수 있다: $orderId $status" }
        return copy(remainingQuantity = Quantity.ZERO, cancelledQuantity = remainingQuantity, status = BookOrderStatus.CANCELLED)
    }

    companion object {
        fun arrived(
            orderId: OrderId,
            symbol: Symbol,
            userId: UserId,
            side: Side,
            price: Price,
            quantity: Quantity,
            sequence: EngineSequence,
        ): BookOrderModel =
            BookOrderModel(
                orderId = orderId,
                symbol = symbol,
                userId = userId,
                side = side,
                price = price,
                quantity = quantity,
                remainingQuantity = quantity,
                cancelledQuantity = Quantity.ZERO,
                sequence = sequence,
                status = BookOrderStatus.OPEN,
            )

        private fun statusOf(
            remaining: Quantity,
            cancelled: Quantity,
        ): BookOrderStatus =
            when {
                remaining.isPositive() -> BookOrderStatus.OPEN
                cancelled.isPositive() -> BookOrderStatus.CANCELLED
                else -> BookOrderStatus.FILLED
            }
    }
}
