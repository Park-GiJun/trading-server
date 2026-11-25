package com.gijun.trading.order.application.port.outbound.persistence

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.domain.order.model.OrderEventModel
import com.gijun.trading.order.domain.order.model.OrderModel
import com.gijun.trading.order.domain.order.vo.IdempotencyKey

sealed interface OrderInsertResult {
    data object Inserted : OrderInsertResult

    data object IdempotencyKeyTaken : OrderInsertResult
}

interface OrderCommandPersistencePort {
    suspend fun insert(order: OrderModel): OrderInsertResult

    suspend fun appendEvent(event: OrderEventModel)
}

interface OrderQueryPersistencePort {
    suspend fun findByIdempotencyKey(
        userId: UserId,
        idempotencyKey: IdempotencyKey,
    ): OrderModel?
}
