package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.order.domain.order.enums.OrderEventType
import com.gijun.trading.order.domain.order.model.OrderEventModel
import com.gijun.trading.order.domain.order.vo.OrderEventSeq
import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object OrderEventTable : Table("order_event") {
    val orderId = varchar("order_id", 36)
    val seq = long("seq")
    val eventType = enumerationByName<OrderEventType>("event_type", 24)
    val refId = varchar("ref_id", 64)
    val occurredAt = instant("occurred_at")

    override val primaryKey = PrimaryKey(orderId, seq)

    fun toModel(row: ResultRow): OrderEventModel =
        OrderEventModel(
            orderId = OrderId(row[orderId]),
            seq = OrderEventSeq(row[seq]),
            eventType = row[eventType],
            refId = row[refId],
            occurredAt = row[occurredAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: OrderEventModel,
    ) {
        statement[orderId] = model.orderId.value
        statement[seq] = model.seq.value
        statement[eventType] = model.eventType
        statement[refId] = model.refId
        statement[occurredAt] = model.occurredAt
    }
}
