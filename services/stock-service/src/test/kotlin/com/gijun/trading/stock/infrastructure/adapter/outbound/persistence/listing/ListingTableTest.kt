package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.listing

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.infrastructure.persistence.ConstraintViolations
import com.gijun.trading.shared.testing.TestDatabase
import com.gijun.trading.stock.application.port.outbound.persistence.ListingListedApplyResult
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import com.gijun.trading.stock.domain.listing.model.ListingFixtures
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeSortedBy
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import org.jetbrains.exposed.v1.r2dbc.insert

class ListingTableTest :
    FunSpec({
        val command = ListingCommandPersistenceAdapter()
        val query = ListingQueryPersistenceAdapter()

        test("넣은 종목을 symbol 로 찾으면 모델과 같다") {
            TestDatabase.migrated("stock").use { db ->
                val registered = ListingFixtures.registered()
                val listed = ListingFixtures.listed(symbol = "TRDB", imagePath = "/listings/TRDB.webp")
                db.transactions.write {
                    ListingTable.insert { ListingTable.assign(it, registered) }
                    ListingTable.insert { ListingTable.assign(it, listed) }
                }

                db.transactions.read { query.findBySymbol(registered.symbol) } shouldBe registered
                db.transactions.read { query.findBySymbol(listed.symbol) } shouldBe listed
            }
        }

        test("기준가가 그 가격대 호가에 맞지 않으면 DB 가 chk_listing_reference_price 로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                listOf(2_001L, 12_345L, 72_350L, 312_100L).forEach { offTick ->
                    val failure =
                        shouldThrow<Exception> {
                            db.transactions.write {
                                ListingTable.insert {
                                    it[symbol] = "ZZZZ"
                                    it[name] = "가격대 검사"
                                    it[referencePrice] = offTick
                                    it[status] = ListingStatus.REGISTERED
                                }
                            }
                        }

                    ConstraintViolations.nameOf(failure) shouldBe "chk_listing_reference_price"
                }
            }
        }

        test("없는 symbol 은 null 이다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.read { query.findBySymbol(Symbol("NONE")) } shouldBe null
            }
        }

        test("시드 종목 50개는 REGISTERED 이고 symbol 순으로 나온다") {
            TestDatabase.migrated("stock").use { db ->
                val seeds = db.transactions.read { query.findAllByStatus(ListingStatus.REGISTERED) }

                seeds.size shouldBe 50
                seeds.map { it.symbol.value } shouldBeSortedBy { it }
                seeds.forEach { it.imagePath shouldBe "/listings/${it.symbol.value}.webp" }
                db.transactions.read { query.findAllByStatus(ListingStatus.LISTED) } shouldBe emptyList()
            }
        }

        test("REGISTERED 종목에 상장을 반영하면 LISTED 로 읽히고 다른 컬럼은 그대로다") {
            TestDatabase.migrated("stock").use { db ->
                val registered = ListingFixtures.registered(imagePath = "/listings/TRDA.webp")
                db.transactions.write { ListingTable.insert { ListingTable.assign(it, registered) } }
                val listed = registered.list(ListingFixtures.LISTED_AT)

                db.transactions.write { command.applyListed(listed) } shouldBe ListingListedApplyResult.Applied

                db.transactions.read { query.findBySymbol(registered.symbol) } shouldBe listed
                db.transactions.read { query.findAllByStatus(ListingStatus.LISTED) } shouldContain listed
                db.transactions.read { query.findAllByStatus(ListingStatus.REGISTERED) } shouldNotContain registered
            }
        }

        test("이미 LISTED 인 종목에 상장을 다시 반영하면 바꾸지 않고 NotRegistered 다") {
            TestDatabase.migrated("stock").use { db ->
                val registered = ListingFixtures.registered()
                db.transactions.write { ListingTable.insert { ListingTable.assign(it, registered) } }
                val first = registered.list(ListingFixtures.LISTED_AT)
                db.transactions.write { command.applyListed(first) }

                val second = registered.list(ListingFixtures.LISTED_AT.plusSeconds(60))
                db.transactions.write { command.applyListed(second) } shouldBe ListingListedApplyResult.NotRegistered

                db.transactions.read { query.findBySymbol(registered.symbol) } shouldBe first
            }
        }

        test("없는 종목에 상장을 반영하면 NotRegistered 다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { command.applyListed(ListingFixtures.listed(symbol = "NONE")) } shouldBe
                    ListingListedApplyResult.NotRegistered
            }
        }

        test("REGISTERED 인 모델은 상장으로 반영할 수 없다") {
            TestDatabase.migrated("stock").use { db ->
                shouldThrow<IllegalStateException> {
                    db.transactions.write { command.applyListed(ListingFixtures.registered()) }
                }
            }
        }
    })
