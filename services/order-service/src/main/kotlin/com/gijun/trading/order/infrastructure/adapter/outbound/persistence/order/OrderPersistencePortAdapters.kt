package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.application.port.outbound.persistence.OrderCommandPersistencePort
import com.gijun.trading.order.application.port.outbound.persistence.OrderInsertResult
import com.gijun.trading.order.application.port.outbound.persistence.OrderQueryPersistencePort
import com.gijun.trading.order.domain.order.model.OrderEventModel
import com.gijun.trading.order.domain.order.model.OrderModel
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.insertIgnore
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.springframework.stereotype.Component

@Component
class OrderCommandPersistenceAdapter : OrderCommandPersistencePort {
    override suspend fun insert(order: OrderModel): OrderInsertResult {
        val statement = OrderTable.insertIgnore { assign(it, order) }
        return if (statement.insertedCount == 1) OrderInsertResult.Inserted else OrderInsertResult.IdempotencyKeyTaken
    }

    override suspend fun appendEvent(event: OrderEventModel) {
        OrderEventTable.insert { assign(it, event) }
    }
}

@Component
class OrderQueryPersistenceAdapter : OrderQueryPersistencePort {
    override suspend fun findByIdempotencyKey(
        userId: UserId,
        idempotencyKey: IdempotencyKey,
    ): OrderModel? =
        OrderTable
            .selectAll()
            .where { (OrderTable.userId eq userId.value) and (OrderTable.idempotencyKey eq idempotencyKey.value) }
            .map(OrderTable::toModel)
            .singleOrNull()
}
