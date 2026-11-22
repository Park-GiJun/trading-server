package com.gijun.trading.stock.application.handler

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.application.port.outbound.TransactionPort
import com.gijun.trading.stock.application.dto.query.GetListingQuery
import com.gijun.trading.stock.application.dto.result.ListingResult
import com.gijun.trading.stock.application.port.outbound.persistence.ListingQueryPersistencePort
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import com.gijun.trading.stock.domain.listing.model.ListingFixtures
import com.gijun.trading.stock.domain.listing.model.ListingModel
import com.gijun.trading.stock.shared.domain.exception.ListingNotFoundException
import com.gijun.trading.stock.shared.domain.exception.StockErrorCode
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

private class CountingTransactions : TransactionPort {
    var reads = 0
    var writes = 0

    override suspend fun <T> write(block: suspend () -> T): T {
        writes += 1
        return block()
    }

    override suspend fun <T> read(block: suspend () -> T): T {
        reads += 1
        return block()
    }
}

private class InMemoryListingQueryPersistence(
    private val listings: List<ListingModel>,
) : ListingQueryPersistencePort {
    override suspend fun findBySymbol(symbol: Symbol): ListingModel? = listings.firstOrNull { it.symbol == symbol }

    override suspend fun findAllByStatus(status: ListingStatus): List<ListingModel> =
        listings.filter { it.status == status }.sortedBy { it.symbol.value }
}

class ListingQueryHandlerTest :
    FunSpec({
        val listedA = ListingFixtures.listed(symbol = "TRDA")
        val listedB = ListingFixtures.listed(symbol = "TRDB")
        val registered = ListingFixtures.registered(symbol = "TRDC")
        val delisted = ListingFixtures.listed(symbol = "TRDD").copy(status = ListingStatus.DELISTED)

        fun handler(transactions: TransactionPort = CountingTransactions()): ListingQueryHandler =
            ListingQueryHandler(transactions, InMemoryListingQueryPersistence(listOf(listedB, registered, delisted, listedA)))

        test("목록은 LISTED 종목만 symbol 순으로 낸다") {
            handler().getListings() shouldContainExactly listOf(ListingResult.from(listedA), ListingResult.from(listedB))
        }

        test("LISTED 종목 한 건은 모델과 같은 값으로 낸다") {
            val result = handler().getListing(GetListingQuery(Symbol("TRDA")))

            result.symbol shouldBe Symbol("TRDA")
            result.name shouldBe listedA.name
            result.tickSize shouldBe listedA.tickSize
            result.referencePrice shouldBe listedA.referencePrice
            result.listedAt shouldBe listedA.listedAt
        }

        test("없는 종목은 LISTING_NOT_FOUND 다") {
            val e = shouldThrow<ListingNotFoundException> { handler().getListing(GetListingQuery(Symbol("NONE"))) }

            e.errorCode shouldBe StockErrorCode.LISTING_NOT_FOUND
        }

        test("아직 상장하지 않은 종목과 상장 폐지한 종목은 없는 것으로 답한다") {
            shouldThrow<ListingNotFoundException> { handler().getListing(GetListingQuery(Symbol("TRDC"))) }
            shouldThrow<ListingNotFoundException> { handler().getListing(GetListingQuery(Symbol("TRDD"))) }
        }

        test("조회는 읽기 트랜잭션 하나로 한다") {
            val transactions = CountingTransactions()
            val target = handler(transactions)

            target.getListings()
            target.getListing(GetListingQuery(Symbol("TRDA")))

            transactions.reads shouldBe 2
            transactions.writes shouldBe 0
        }
    })
