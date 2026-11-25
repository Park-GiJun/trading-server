package com.gijun.trading.order.infrastructure.adapter.outbound.message.order

import com.gijun.trading.contracts.ContractJson
import com.gijun.trading.contracts.EventEnvelope
import com.gijun.trading.contracts.EventIds
import com.gijun.trading.contracts.TradingTopics
import com.gijun.trading.contracts.message.OrderPlacedV1
import com.gijun.trading.order.application.port.outbound.message.OrderCommandMessagePort
import com.gijun.trading.order.domain.order.model.OrderModel
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxAppender
import org.springframework.stereotype.Component

@Component
class OrderCommandMessageAdapter(
    private val outbox: OutboxAppender,
) : OrderCommandMessagePort {
    override suspend fun appendPlaced(order: OrderModel) {
        val envelope =
            EventEnvelope.forTopic(
                topic = TradingTopics.ORDER_PLACED_V1,
                eventId = EventIds.orderPlaced(order.orderId),
                occurredAt = order.createdAt,
                producer = PRODUCER,
                payload =
                    OrderPlacedV1(
                        orderId = order.orderId,
                        userId = order.userId,
                        symbol = order.symbol,
                        side = order.side,
                        type = order.type,
                        price = order.price,
                        quantity = order.quantity,
                    ),
            )
        outbox.append(
            topic = TradingTopics.ORDER_PLACED_V1,
            key = order.userId.value,
            payload = ContractJson.write(envelope),
        )
    }

    private companion object {
        const val PRODUCER = "order-service"
    }
}
