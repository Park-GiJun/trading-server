package com.gijun.trading.order.domain.order.model

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.order.domain.order.enums.OrderEventType
import com.gijun.trading.order.domain.order.vo.OrderEventSeq
import java.time.Instant

data class OrderEventModel(
    val orderId: OrderId,
    val seq: OrderEventSeq,
    val eventType: OrderEventType,
    val refId: String,
    val occurredAt: Instant,
) {
    init {
        when (eventType) {
            OrderEventType.TRADE_EXECUTED -> TradeId(refId)
            else -> require(refId == orderId.value) { "$eventType 의 refId 는 orderId 여야 한다: $refId / $orderId" }
        }
    }

    companion object {
        fun placed(order: OrderModel): OrderEventModel = of(order.orderId, OrderEventSeq.FIRST, OrderEventType.PLACED, order.createdAt)

        fun holdPlaced(
            orderId: OrderId,
            seq: OrderEventSeq,
            now: Instant,
        ): OrderEventModel = of(orderId, seq, OrderEventType.HOLD_PLACED, now)

        fun holdRejected(
            orderId: OrderId,
            seq: OrderEventSeq,
            now: Instant,
        ): OrderEventModel = of(orderId, seq, OrderEventType.HOLD_REJECTED, now)

        fun tradeExecuted(
            orderId: OrderId,
            seq: OrderEventSeq,
            tradeId: TradeId,
            now: Instant,
        ): OrderEventModel =
            OrderEventModel(
                orderId = orderId,
                seq = seq,
                eventType = OrderEventType.TRADE_EXECUTED,
                refId = tradeId.value,
                occurredAt = now,
            )

        fun cancelRequested(
            orderId: OrderId,
            seq: OrderEventSeq,
            now: Instant,
        ): OrderEventModel = of(orderId, seq, OrderEventType.CANCEL_REQUESTED, now)

        fun orderCancelled(
            orderId: OrderId,
            seq: OrderEventSeq,
            now: Instant,
        ): OrderEventModel = of(orderId, seq, OrderEventType.ORDER_CANCELLED, now)

        private fun of(
            orderId: OrderId,
            seq: OrderEventSeq,
            eventType: OrderEventType,
            now: Instant,
        ): OrderEventModel = OrderEventModel(orderId = orderId, seq = seq, eventType = eventType, refId = orderId.value, occurredAt = now)
    }
}
