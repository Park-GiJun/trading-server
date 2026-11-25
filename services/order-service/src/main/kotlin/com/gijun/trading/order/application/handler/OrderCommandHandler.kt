package com.gijun.trading.order.application.handler

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.order.application.dto.command.PlaceOrderCommand
import com.gijun.trading.order.application.dto.result.PlaceOrderResult
import com.gijun.trading.order.application.port.inbound.PlaceOrderUseCase
import com.gijun.trading.order.application.port.outbound.message.OrderCommandMessagePort
import com.gijun.trading.order.application.port.outbound.persistence.ListingCopyQueryPersistencePort
import com.gijun.trading.order.application.port.outbound.persistence.OrderCommandPersistencePort
import com.gijun.trading.order.application.port.outbound.persistence.OrderInsertResult
import com.gijun.trading.order.application.port.outbound.persistence.OrderQueryPersistencePort
import com.gijun.trading.order.domain.order.model.OrderEventModel
import com.gijun.trading.order.domain.order.model.OrderModel
import com.gijun.trading.order.shared.domain.exception.IdempotencyKeyReusedException
import com.gijun.trading.order.shared.domain.exception.ListingNotFoundException
import com.gijun.trading.shared.application.port.outbound.TransactionPort
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Clock
import java.util.UUID
import org.springframework.stereotype.Service

private val log = KotlinLogging.logger {}

@Service
class OrderCommandHandler(
    private val transactions: TransactionPort,
    private val orders: OrderCommandPersistencePort,
    private val orderQuery: OrderQueryPersistencePort,
    private val listingCopies: ListingCopyQueryPersistencePort,
    private val messages: OrderCommandMessagePort,
    private val clock: Clock,
) : PlaceOrderUseCase {
    override suspend fun placeOrder(command: PlaceOrderCommand): PlaceOrderResult {
        val placed =
            OrderModel.place(
                orderId = OrderId(UUID.randomUUID().toString()),
                userId = command.userId,
                idempotencyKey = command.idempotencyKey,
                symbol = command.symbol,
                side = command.side,
                type = command.type,
                price = command.price,
                quantity = command.quantity,
                now = clock.instant(),
            )
        val order =
            transactions.write {
                findSameRequest(command) ?: insert(placed, command)
            }
        log.info { "주문 접수 orderId=${order.orderId} userId=${order.userId} symbol=${order.symbol} status=${order.status}" }
        return PlaceOrderResult(orderId = order.orderId, status = order.status)
    }

    private suspend fun insert(
        placed: OrderModel,
        command: PlaceOrderCommand,
    ): OrderModel {
        val listing = listingCopies.findBySymbol(command.symbol)
        if (listing == null || !listing.isTradable()) throw ListingNotFoundException(command.symbol.value)
        return when (orders.insert(placed)) {
            OrderInsertResult.Inserted -> {
                orders.appendEvent(OrderEventModel.placed(placed))
                messages.appendPlaced(placed)
                placed
            }

            OrderInsertResult.IdempotencyKeyTaken -> {
                checkNotNull(findSameRequest(command)) { "멱등 키가 겹쳤는데 주문을 찾지 못했다: ${command.userId} ${command.idempotencyKey}" }
            }
        }
    }

    private suspend fun findSameRequest(command: PlaceOrderCommand): OrderModel? {
        val existing = orderQuery.findByIdempotencyKey(command.userId, command.idempotencyKey) ?: return null
        if (!existing.hasSameRequest(command.symbol, command.side, command.type, command.price, command.quantity)) {
            throw IdempotencyKeyReusedException(command.idempotencyKey.value)
        }
        return existing
    }
}
