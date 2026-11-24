package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.domain.listingcopy.enums.ListingCopyStatus
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel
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
        val listed = ListingCopyModel.listed(Symbol("TRDA"))

        test("넣은 종목 사본을 symbol 순으로 읽으면 모델과 같다") {
            TestDatabase.migrated("order").use { db ->
                val delisted = ListingCopyModel(Symbol("DKBI"), ListingCopyStatus.DELISTED)
                db.transactions.write {
                    ListingCopyTable.insert { ListingCopyTable.assign(it, listed) }
                    ListingCopyTable.insert { ListingCopyTable.assign(it, delisted) }
                }

                db.transactions.read {
                    ListingCopyTable
                        .selectAll()
                        .orderBy(ListingCopyTable.symbol, SortOrder.ASC)
                        .map(ListingCopyTable::toModel)
                        .toList()
                } shouldContainExactly listOf(delisted, listed)
            }
        }

        test("같은 종목의 사본은 pk_listing_copy 로 한 행이다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { ListingCopyTable.insert { ListingCopyTable.assign(it, listed) } }

                db.violationOf { ListingCopyTable.insert { ListingCopyTable.assign(it, listed) } } shouldBe "pk_listing_copy"
            }
        }

        test("symbol 형식이 틀리면 chk_listing_copy_symbol 로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.violationOf {
                    ListingCopyTable.insert {
                        it[symbol] = "trda"
                        it[status] = ListingCopyStatus.LISTED
                    }
                } shouldBe "chk_listing_copy_symbol"
            }
        }
    })
