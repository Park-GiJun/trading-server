package com.gijun.trading.order.application.handler

import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.application.dto.command.PlaceOrderCommand
import com.gijun.trading.order.application.dto.command.RecordListingCommand
import com.gijun.trading.order.domain.listingcopy.enums.ListingCopyStatus
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel
import com.gijun.trading.order.domain.order.enums.OrderStatus
import com.gijun.trading.order.domain.order.model.OrderFixtures
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import com.gijun.trading.order.infrastructure.adapter.outbound.message.order.OrderCommandMessageAdapter
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy.ListingCopyCommandPersistenceAdapter
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy.ListingCopyQueryPersistenceAdapter
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy.ListingCopyTable
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order.OrderCommandPersistenceAdapter
import com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order.OrderQueryPersistenceAdapter
import com.gijun.trading.order.shared.domain.exception.ListingNotFoundException
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxAppender
import com.gijun.trading.shared.infrastructure.persistence.processedevent.ProcessedEventPersistenceAdapter
import com.gijun.trading.shared.infrastructure.persistence.processedevent.ProcessedEventTable
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

class ListingCopyCommandHandlerTest :
    FunSpec({
        val trda = Symbol("TRDA")
        val command = RecordListingCommand(eventId = "listing-listed:TRDA", symbol = trda)

        fun handler(db: TestDatabase): ListingCopyCommandHandler =
            ListingCopyCommandHandler(
                transactions = db.transactions,
                processedEvents = ProcessedEventPersistenceAdapter(),
                listingCopies = ListingCopyCommandPersistenceAdapter(),
            )

        suspend fun TestDatabase.copies(): List<ListingCopyModel> =
            transactions.read { ListingCopyTable.selectAll().map(ListingCopyTable::toModel).toList() }

        suspend fun TestDatabase.processed(): List<Pair<String, String>> =
            transactions.read {
                ProcessedEventTable
                    .selectAll()
                    .map { it[ProcessedEventTable.consumer] to it[ProcessedEventTable.eventId] }
                    .toList()
            }

        test("처음 받은 상장은 사본을 LISTED 로 만들고 멱등 기록을 남긴다") {
            TestDatabase.migrated("order").use { db ->
                handler(db).recordListing(command)

                db.copies() shouldBe listOf(ListingCopyModel.listed(trda))
                db.processed() shouldBe listOf("order-service.listing-listed" to "listing-listed:TRDA")
            }
        }

        test("같은 상장을 두 번 받아도 사본과 멱등 기록은 한 행씩이다") {
            TestDatabase.migrated("order").use { db ->
                handler(db).recordListing(command)
                handler(db).recordListing(command)

                db.copies() shouldBe listOf(ListingCopyModel.listed(trda))
                db.processed().size shouldBe 1
            }
        }

        test("이미 처리한 상장이면 사본을 건드리지 않는다") {
            TestDatabase.migrated("order").use { db ->
                val delisted = ListingCopyModel(trda, ListingCopyStatus.DELISTED)
                db.transactions.write {
                    ProcessedEventTable.insert {
                        it[consumer] = ListingCopyCommandHandler.CONSUMER
                        it[eventId] = command.eventId
                    }
                    ListingCopyTable.insert { ListingCopyTable.assign(it, delisted) }
                }

                handler(db).recordListing(command)

                db.copies() shouldBe listOf(delisted)
            }
        }

        test("상장 전 주문은 LISTING_NOT_FOUND 이고 상장 뒤 주문은 PENDING 이다") {
            TestDatabase.migrated("order").use { db ->
                val orders =
                    OrderCommandHandler(
                        transactions = db.transactions,
                        orders = OrderCommandPersistenceAdapter(),
                        orderQuery = OrderQueryPersistenceAdapter(),
                        listingCopies = ListingCopyQueryPersistenceAdapter(),
                        messages = OrderCommandMessageAdapter(OutboxAppender()),
                        clock = Clock.fixed(OrderFixtures.NOW, ZoneOffset.UTC),
                    )
                val place =
                    PlaceOrderCommand(
                        userId = OrderFixtures.USER,
                        idempotencyKey = IdempotencyKey("key-1"),
                        symbol = trda,
                        side = Side.BUY,
                        type = OrderType.LIMIT,
                        price = Price(12_340),
                        quantity = Quantity(10),
                    )

                shouldThrow<ListingNotFoundException> { orders.placeOrder(place) }

                handler(db).recordListing(command)

                orders.placeOrder(place).status shouldBe OrderStatus.PENDING
            }
        }
    })
