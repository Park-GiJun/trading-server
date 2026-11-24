package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.listingcopy

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

class ListingCopyTableTest :
    FunSpec({
        val copy = AccountFixtures.listingCopy()

        test("넣은 종목 사본을 symbol 순으로 읽으면 모델과 같다") {
            TestDatabase.migrated("account").use { db ->
                val other = AccountFixtures.listingCopy(symbol = "DKBI", referencePrice = 312_000)
                db.transactions.write {
                    ListingCopyTable.insert { ListingCopyTable.assign(it, copy) }
                    ListingCopyTable.insert { ListingCopyTable.assign(it, other) }
                }

                db.transactions.read {
                    ListingCopyTable
                        .selectAll()
                        .orderBy(ListingCopyTable.symbol, SortOrder.ASC)
                        .map(ListingCopyTable::toModel)
                        .toList()
                } shouldContainExactly listOf(other, copy)
            }
        }

        test("같은 종목의 사본은 pk_listing_copy 로 한 행이다") {
            TestDatabase.migrated("account").use { db ->
                db.transactions.write { ListingCopyTable.insert { ListingCopyTable.assign(it, copy) } }

                db.violationOf { ListingCopyTable.insert { ListingCopyTable.assign(it, copy) } } shouldBe "pk_listing_copy"
            }
        }

        test("기준가가 0 이하면 chk_listing_copy_reference_price 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.violationOf {
                    ListingCopyTable.insert {
                        it[symbol] = "TRDA"
                        it[referencePrice] = 0
                        it[listedAt] = AccountFixtures.NOW
                    }
                } shouldBe "chk_listing_copy_reference_price"
            }
        }

        test("symbol 형식이 틀리면 chk_listing_copy_symbol 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.violationOf {
                    ListingCopyTable.insert {
                        it[symbol] = "trda"
                        it[referencePrice] = 12_340
                        it[listedAt] = AccountFixtures.NOW
                    }
                } shouldBe "chk_listing_copy_symbol"
            }
        }
    })
