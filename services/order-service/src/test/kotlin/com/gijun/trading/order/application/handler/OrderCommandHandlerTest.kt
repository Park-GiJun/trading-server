package com.gijun.trading.order.application.handler

import com.gijun.trading.contracts.ContractJson
import com.gijun.trading.contracts.TradingTopics
import com.gijun.trading.contracts.message.OrderPlacedV1
import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.application.dto.command.PlaceOrderCommand
import com.gijun.trading.order.application.port.outbound.persistence.OrderQueryPersistencePort
import com.gijun.trading.order.domain.listingcopy.enums.ListingCopyStatus
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel
import com.gijun.trading.order.domain.order.enums.OrderEventType
import com.gijun.trading.order.domain.order.enums.OrderStatus
import com.gijun.trading.order.domain.order.model.OrderFixtures
import com.gijun.trading.order.domain.order.model.OrderModel
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import com.gijun.trading.order.domain.order.vo.OrderEventSeq
import com.gijun.trading.order.infrastructure.adapter.outbound.message.order.OrderCommandMessageAdapter
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy.ListingCopyQueryPersistenceAdapter
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy.ListingCopyTable
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order.OrderCommandPersistenceAdapter
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order.OrderEventTable
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order.OrderQueryPersistenceAdapter
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order.OrderTable
import com.gijun.trading.order.shared.domain.exception.IdempotencyKeyReusedException
import com.gijun.trading.order.shared.domain.exception.InvalidOrderException
import com.gijun.trading.order.shared.domain.exception.ListingNotFoundException
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxAppender
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxTable
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

private class FirstLookupMisses(
    private val delegate: OrderQueryPersistencePort,
) : OrderQueryPersistencePort {
    var calls = 0

    override suspend fun findByIdempotencyKey(
        userId: UserId,
        idempotencyKey: IdempotencyKey,
    ): OrderModel? {
        calls += 1
        return if (calls == 1) null else delegate.findByIdempotencyKey(userId, idempotencyKey)
    }
}

class OrderCommandHandlerTest :
    FunSpec({
        val now = OrderFixtures.NOW
        val clock = Clock.fixed(now, ZoneOffset.UTC)
        val command =
            PlaceOrderCommand(
                userId = OrderFixtures.USER,
                idempotencyKey = IdempotencyKey("key-1"),
                symbol = Symbol("TRDA"),
                side = Side.BUY,
                type = OrderType.LIMIT,
                price = Price(12_340),
                quantity = Quantity(10),
            )

        fun handler(
            db: TestDatabase,
            orderQuery: OrderQueryPersistencePort = OrderQueryPersistenceAdapter(),
        ): OrderCommandHandler =
            OrderCommandHandler(
                transactions = db.transactions,
                orders = OrderCommandPersistenceAdapter(),
                orderQuery = orderQuery,
                listingCopies = ListingCopyQueryPersistenceAdapter(),
                messages = OrderCommandMessageAdapter(OutboxAppender()),
                clock = clock,
            )

        suspend fun TestDatabase.list(
            symbol: String = "TRDA",
            status: ListingCopyStatus = ListingCopyStatus.LISTED,
        ) {
            transactions.write { ListingCopyTable.insert { ListingCopyTable.assign(it, ListingCopyModel(Symbol(symbol), status)) } }
        }

        suspend fun TestDatabase.orders(): List<OrderModel> = transactions.read { OrderTable.selectAll().map(OrderTable::toModel).toList() }

        suspend fun TestDatabase.outbox(): List<ResultRow> = transactions.read { OutboxTable.selectAll().toList() }

        suspend fun TestDatabase.events() = transactions.read { OrderEventTable.selectAll().map(OrderEventTable::toModel).toList() }

        test("상장 종목의 주문은 PENDING 으로 저장하고 PLACED 기록과 order.placed 이벤트를 한 번에 적는다") {
            TestDatabase.migrated("order").use { db ->
                db.list()

                val result = handler(db).placeOrder(command)

                result.status shouldBe OrderStatus.PENDING
                val saved = db.orders().single()
                saved shouldBe
                    OrderModel.place(
                        orderId = result.orderId,
                        userId = command.userId,
                        idempotencyKey = command.idempotencyKey,
                        symbol = command.symbol,
                        side = command.side,
                        type = command.type,
                        price = command.price,
                        quantity = command.quantity,
                        now = now,
                    )
                val event = db.events().single()
                event.orderId shouldBe result.orderId
                event.seq shouldBe OrderEventSeq.FIRST
                event.eventType shouldBe OrderEventType.PLACED

                val row = db.outbox().single()
                row[OutboxTable.topic] shouldBe TradingTopics.ORDER_PLACED_V1
                row[OutboxTable.msgKey] shouldBe OrderFixtures.USER.value
                row[OutboxTable.sentAt] shouldBe null
                val envelope = ContractJson.readEnvelope<OrderPlacedV1>(row[OutboxTable.payload])
                envelope.eventId shouldBe "order-placed:${result.orderId.value}"
                envelope.eventType shouldBe "order.order.placed"
                envelope.schemaVersion shouldBe 1
                envelope.occurredAt shouldBe now
                envelope.producer shouldBe "order-service"
                envelope.payload shouldBe
                    OrderPlacedV1(
                        orderId = result.orderId,
                        userId = command.userId,
                        symbol = command.symbol,
                        side = command.side,
                        type = command.type,
                        price = command.price,
                        quantity = command.quantity,
                    )
            }
        }

        test("같은 멱등 키 같은 본문을 다시 보내면 처음 주문을 돌려주고 아무것도 더 적지 않는다") {
            TestDatabase.migrated("order").use { db ->
                db.list()
                val first = handler(db).placeOrder(command)

                val again = handler(db).placeOrder(command)

                again shouldBe first
                db.orders().size shouldBe 1
                db.events().size shouldBe 1
                db.outbox().size shouldBe 1
            }
        }

        test("같은 멱등 키로 다른 본문을 보내면 IDEMPOTENCY_KEY_REUSED 이고 아무것도 더 적지 않는다") {
            TestDatabase.migrated("order").use { db ->
                db.list()
                handler(db).placeOrder(command)

                listOf(
                    command.copy(quantity = Quantity(11)),
                    command.copy(price = Price(12_350)),
                    command.copy(side = Side.SELL),
                ).forEach { changed ->
                    shouldThrow<IdempotencyKeyReusedException> { handler(db).placeOrder(changed) }
                }

                db.orders().size shouldBe 1
                db.outbox().size shouldBe 1
            }
        }

        test("멱등 키는 회원마다 따로라 다른 회원의 같은 키는 새 주문이다") {
            TestDatabase.migrated("order").use { db ->
                db.list()
                val mine = handler(db).placeOrder(command)

                val theirs = handler(db).placeOrder(command.copy(userId = UserId("8c1e3f2b-5a47-4d09-9e1b-6c7d8e9f0a1b")))

                (theirs.orderId == mine.orderId) shouldBe false
                db.orders().size shouldBe 2
                db.outbox().size shouldBe 2
            }
        }

        test("먼저 찾을 때 없던 키가 저장 때 겹치면 먼저 들어간 주문을 본문 비교 뒤 돌려준다") {
            TestDatabase.migrated("order").use { db ->
                db.list()
                val first = handler(db).placeOrder(command)
                val racing = FirstLookupMisses(OrderQueryPersistenceAdapter())

                handler(db, racing).placeOrder(command) shouldBe first

                racing.calls shouldBe 2
                db.orders().size shouldBe 1
                db.outbox().size shouldBe 1
            }
        }

        test("저장 때 겹친 키의 본문이 다르면 IDEMPOTENCY_KEY_REUSED 다") {
            TestDatabase.migrated("order").use { db ->
                db.list()
                handler(db).placeOrder(command)

                shouldThrow<IdempotencyKeyReusedException> {
                    handler(db, FirstLookupMisses(OrderQueryPersistenceAdapter())).placeOrder(command.copy(quantity = Quantity(11)))
                }

                db.orders().size shouldBe 1
            }
        }

        test("사본에 없는 종목과 상장 폐지된 종목은 LISTING_NOT_FOUND 이고 아무것도 적지 않는다") {
            TestDatabase.migrated("order").use { db ->
                db.list(symbol = "GONE", status = ListingCopyStatus.DELISTED)

                shouldThrow<ListingNotFoundException> { handler(db).placeOrder(command) }
                shouldThrow<ListingNotFoundException> { handler(db).placeOrder(command.copy(symbol = Symbol("GONE"))) }

                db.orders() shouldBe emptyList()
                db.events() shouldBe emptyList()
                db.outbox() shouldBe emptyList()
            }
        }

        test("호가 단위가 틀리거나 지정가가 아닌 주문은 INVALID_ORDER 이고 아무것도 적지 않는다") {
            TestDatabase.migrated("order").use { db ->
                db.list()

                shouldThrow<InvalidOrderException> { handler(db).placeOrder(command.copy(price = Price(12_345))) }
                shouldThrow<InvalidOrderException> { handler(db).placeOrder(command.copy(type = OrderType.MARKET)) }

                db.orders() shouldBe emptyList()
                db.outbox() shouldBe emptyList()
            }
        }
    })
