package com.gijun.trading.stock.application.handler

import com.gijun.trading.contracts.ContractJson
import com.gijun.trading.contracts.TradingTopics
import com.gijun.trading.contracts.message.ListingListedV1
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TickSize
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxAppender
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxTable
import com.gijun.trading.shared.testing.TestDatabase
import com.gijun.trading.stock.application.port.outbound.message.ListingCommandMessagePort
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import com.gijun.trading.stock.domain.listing.model.ListingModel
import com.gijun.trading.stock.infrastructure.adapter.outbound.message.listing.ListingCommandMessageAdapter
import com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.listing.ListingCommandPersistenceAdapter
import com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.listing.ListingQueryPersistenceAdapter
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeSortedBy
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.selectAll

private class FailingListingCommandMessage(
    private val failOn: Symbol,
    private val delegate: ListingCommandMessagePort,
) : ListingCommandMessagePort {
    override suspend fun appendListed(listing: ListingModel) {
        check(listing.symbol != failOn) { "outbox 기록 실패: ${listing.symbol}" }
        delegate.appendListed(listing)
    }
}

class ListingCommandHandlerTest :
    FunSpec({
        val now = Instant.parse("2026-11-22T03:00:00.123456Z")
        val clock = Clock.fixed(now, ZoneOffset.UTC)
        val listingQuery = ListingQueryPersistenceAdapter()
        val messages = ListingCommandMessageAdapter(OutboxAppender())

        fun handler(
            db: TestDatabase,
            messagePort: ListingCommandMessagePort = messages,
        ): ListingCommandHandler =
            ListingCommandHandler(
                transactions = db.transactions,
                listings = ListingCommandPersistenceAdapter(),
                listingQuery = listingQuery,
                messages = messagePort,
                clock = clock,
            )

        suspend fun outboxRows(db: TestDatabase): List<ResultRow> =
            db.transactions.read { OutboxTable.selectAll().orderBy(OutboxTable.id, SortOrder.ASC).toList() }

        test("REGISTERED 종목을 전부 LISTED 로 바꾸고 종목마다 상장 이벤트를 outbox 에 적는다") {
            TestDatabase.migrated("stock").use { db ->
                val result = handler(db).listRegisteredListings()

                result.listedSymbols.size shouldBe 50
                result.listedSymbols.map { it.value } shouldBeSortedBy { it }
                db.transactions.read { listingQuery.findAllByStatus(ListingStatus.REGISTERED) } shouldBe emptyList()
                val listed = db.transactions.read { listingQuery.findAllByStatus(ListingStatus.LISTED) }
                listed.map { it.symbol } shouldContainExactly result.listedSymbols
                listed.all { it.listedAt == now } shouldBe true

                val rows = outboxRows(db)
                rows.size shouldBe 50
                rows.all { it[OutboxTable.topic] == TradingTopics.LISTING_LISTED_V1 } shouldBe true
                rows.all { it[OutboxTable.sentAt] == null } shouldBe true
                rows.map { it[OutboxTable.msgKey] } shouldContainExactly result.listedSymbols.map { it.value }
            }
        }

        test("outbox 에 적은 이벤트는 계약 형식이고 종목의 값과 같다") {
            TestDatabase.migrated("stock").use { db ->
                handler(db).listRegisteredListings()

                val row = outboxRows(db).single { it[OutboxTable.msgKey] == "MOON" }
                val envelope = ContractJson.readEnvelope<ListingListedV1>(row[OutboxTable.payload])

                envelope.eventId shouldBe "listing-listed:MOON"
                envelope.eventType shouldBe "stock.listing.listed"
                envelope.schemaVersion shouldBe 1
                envelope.occurredAt shouldBe now
                envelope.producer shouldBe "stock-service"
                envelope.payload shouldBe
                    ListingListedV1(
                        symbol = Symbol("MOON"),
                        name = "달토끼전자",
                        tickSize = TickSize(100),
                        referencePrice = Price(72_300),
                        listedAt = now,
                    )
            }
        }

        test("다시 실행하면 아무것도 상장하지 않고 이벤트도 더 적지 않는다") {
            TestDatabase.migrated("stock").use { db ->
                handler(db).listRegisteredListings()

                handler(db).listRegisteredListings().listedSymbols shouldBe emptyList()

                outboxRows(db).size shouldBe 50
            }
        }

        test("이벤트를 적지 못한 종목은 상장도 되돌려지고, 그 앞의 종목은 상장된 채로 남는다") {
            TestDatabase.migrated("stock").use { db ->
                val failing = FailingListingCommandMessage(failOn = Symbol("CTTN"), delegate = messages)
                val beforeFailure = listOf("ACRN", "BEAR", "BEES", "BOLT", "CAML", "CLAM", "CMLA", "CORL", "CRAB", "CRNE")

                shouldThrow<IllegalStateException> { handler(db, failing).listRegisteredListings() }

                db.transactions.read { listingQuery.findAllByStatus(ListingStatus.LISTED) }.map { it.symbol.value } shouldContainExactly
                    beforeFailure
                db.transactions.read { listingQuery.findBySymbol(Symbol("CTTN")) }?.status shouldBe ListingStatus.REGISTERED
                outboxRows(db).map { it[OutboxTable.msgKey] } shouldContainExactly beforeFailure

                handler(db).listRegisteredListings().listedSymbols.size shouldBe 40
                outboxRows(db).size shouldBe 50
            }
        }
    })
