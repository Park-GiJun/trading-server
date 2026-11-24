package com.gijun.trading.order.domain.order.model

import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.HoldRejectReason
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.domain.order.enums.OrderStatus
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import com.gijun.trading.order.shared.domain.exception.InvalidOrderException
import com.gijun.trading.order.shared.domain.exception.OrderNotCancellableException
import java.time.Instant

data class OrderModel(
    val orderId: OrderId,
    val userId: UserId,
    val idempotencyKey: IdempotencyKey,
    val symbol: Symbol,
    val side: Side,
    val type: OrderType,
    val price: Price,
    val quantity: Quantity,
    val filledQuantity: Quantity,
    val cancelledQuantity: Quantity,
    val status: OrderStatus,
    val rejectReason: HoldRejectReason?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    init {
        require(quantity.isPositive()) { "주문 수량은 0보다 커야 한다: $orderId $quantity" }
        require(filledQuantity + cancelledQuantity <= quantity) {
            "체결 수량과 취소 수량의 합은 주문 수량을 넘을 수 없다: $orderId $filledQuantity + $cancelledQuantity > $quantity"
        }
        require((status == OrderStatus.REJECTED) == (rejectReason != null)) { "REJECTED 주문만 거절 사유가 있다: $orderId $status" }
        require(!updatedAt.isBefore(createdAt)) { "updatedAt 은 createdAt 보다 앞설 수 없다: $orderId" }
        require(statusMatchesQuantities()) {
            "상태가 수량과 맞지 않다: $orderId $status filled=$filledQuantity cancelled=$cancelledQuantity quantity=$quantity"
        }
    }

    fun remainingQuantity(): Quantity = quantity - filledQuantity - cancelledQuantity

    fun isTerminal(): Boolean = status.isTerminal()

    fun isCancellable(): Boolean = status.isCancellable()

    fun hasSameRequest(
        symbol: Symbol,
        side: Side,
        type: OrderType,
        price: Price,
        quantity: Quantity,
    ): Boolean = this.symbol == symbol && this.side == side && this.type == type && this.price == price && this.quantity == quantity

    fun holdPlaced(now: Instant): OrderModel {
        check(status == OrderStatus.PENDING) { "PENDING 주문만 OPEN 이 될 수 있다: $orderId $status" }
        return copy(status = OrderStatus.OPEN, updatedAt = now)
    }

    fun reject(
        reason: HoldRejectReason,
        now: Instant,
    ): OrderModel {
        check(status == OrderStatus.PENDING) { "PENDING 주문만 거절할 수 있다: $orderId $status" }
        return copy(status = OrderStatus.REJECTED, rejectReason = reason, updatedAt = now)
    }

    fun requestCancel(now: Instant): OrderModel {
        if (!isCancellable()) throw OrderNotCancellableException(orderId.value, status.name)
        return copy(status = OrderStatus.CANCEL_REQUESTED, updatedAt = now)
    }

    fun applyTrade(
        quantity: Quantity,
        now: Instant,
    ): OrderModel {
        check(status == OrderStatus.OPEN || status == OrderStatus.PARTIALLY_FILLED || status == OrderStatus.CANCEL_REQUESTED) {
            "체결을 받을 수 없는 상태다: $orderId $status"
        }
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $orderId $quantity" }
        require(quantity <= remainingQuantity()) { "남은 수량보다 많이 체결할 수 없다: $orderId ${remainingQuantity()} < $quantity" }
        val filled = filledQuantity + quantity
        val next =
            when (status) {
                OrderStatus.CANCEL_REQUESTED -> closedOrWaiting(filled, cancelledQuantity)
                else -> if (filled == this.quantity) OrderStatus.FILLED else OrderStatus.PARTIALLY_FILLED
            }
        return copy(filledQuantity = filled, status = next, updatedAt = now)
    }

    fun applyCancelled(
        cancelledQuantity: Quantity,
        filledQuantityAtCancel: Quantity,
        now: Instant,
    ): OrderModel {
        check(status == OrderStatus.CANCEL_REQUESTED) { "CANCEL_REQUESTED 주문만 취소를 받을 수 있다: $orderId $status" }
        check(this.cancelledQuantity.isZero()) { "취소는 주문마다 한 번만 반영한다: $orderId ${this.cancelledQuantity}" }
        require(cancelledQuantity.isPositive()) { "취소 수량은 0보다 커야 한다: $orderId $cancelledQuantity" }
        require(filledQuantityAtCancel + cancelledQuantity == quantity) {
            "엔진의 체결 수량과 취소 수량의 합이 주문 수량과 다르다: $orderId $filledQuantityAtCancel + $cancelledQuantity != $quantity"
        }
        require(filledQuantity <= filledQuantityAtCancel) {
            "로컬 체결 수량이 엔진의 취소 시점 체결 수량보다 클 수 없다: $orderId $filledQuantity > $filledQuantityAtCancel"
        }
        return copy(
            cancelledQuantity = cancelledQuantity,
            status = closedOrWaiting(filledQuantity, cancelledQuantity),
            updatedAt = now,
        )
    }

    private fun closedOrWaiting(
        filled: Quantity,
        cancelled: Quantity,
    ): OrderStatus =
        when {
            filled + cancelled < quantity -> OrderStatus.CANCEL_REQUESTED
            cancelled.isPositive() -> OrderStatus.CANCELLED
            else -> OrderStatus.FILLED
        }

    private fun statusMatchesQuantities(): Boolean =
        when (status) {
            OrderStatus.PENDING, OrderStatus.REJECTED, OrderStatus.OPEN -> filledQuantity.isZero() && cancelledQuantity.isZero()
            OrderStatus.PARTIALLY_FILLED -> filledQuantity.isPositive() && filledQuantity < quantity && cancelledQuantity.isZero()
            OrderStatus.FILLED -> filledQuantity == quantity
            OrderStatus.CANCEL_REQUESTED -> filledQuantity + cancelledQuantity < quantity
            OrderStatus.CANCELLED -> filledQuantity + cancelledQuantity == quantity && cancelledQuantity.isPositive()
        }

    companion object {
        val MAX_ORDER_AMOUNT = Amount(10_000_000_000_000)

        fun place(
            orderId: OrderId,
            userId: UserId,
            idempotencyKey: IdempotencyKey,
            symbol: Symbol,
            side: Side,
            type: OrderType,
            price: Price,
            quantity: Quantity,
            now: Instant,
        ): OrderModel {
            if (type != OrderType.LIMIT) throw InvalidOrderException("지정가(LIMIT) 주문만 받는다: $type")
            if (!quantity.isPositive()) throw InvalidOrderException("주문 수량은 0보다 커야 한다: $quantity")
            if (!price.isOnTick()) throw InvalidOrderException("가격은 호가 단위 ${price.tickSize()}원의 배수여야 한다: $price")
            val amount =
                try {
                    price * quantity
                } catch (e: ArithmeticException) {
                    throw InvalidOrderException("주문 금액이 너무 크다: $price x $quantity", e)
                }
            if (amount > MAX_ORDER_AMOUNT) throw InvalidOrderException("주문 금액은 ${MAX_ORDER_AMOUNT}원을 넘을 수 없다: $amount")
            return OrderModel(
                orderId = orderId,
                userId = userId,
                idempotencyKey = idempotencyKey,
                symbol = symbol,
                side = side,
                type = type,
                price = price,
                quantity = quantity,
                filledQuantity = Quantity.ZERO,
                cancelledQuantity = Quantity.ZERO,
                status = OrderStatus.PENDING,
                rejectReason = null,
                createdAt = now,
                updatedAt = now,
            )
        }
    }
}
