package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.domain.listingcopy.enums.ListingCopyStatus
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.r2dbc.selectAll

class ListingCopyPersistencePortAdaptersTest :
    FunSpec({
        val commands = ListingCopyCommandPersistenceAdapter()
        val queries = ListingCopyQueryPersistenceAdapter()
        val trda = Symbol("TRDA")

        suspend fun TestDatabase.copies(): List<ListingCopyModel> =
            transactions.read { ListingCopyTable.selectAll().map(ListingCopyTable::toModel).toList() }

        test("없는 종목을 upsert 하면 한 행이 생기고 symbol 로 찾으면 같은 모델이다") {
            TestDatabase.migrated("order").use { db ->
                val listed = ListingCopyModel.listed(trda)

                db.transactions.write { commands.upsert(listed) }

                db.copies() shouldBe listOf(listed)
                db.transactions.read { queries.findBySymbol(trda) } shouldBe listed
            }
        }

        test("같은 종목을 두 번 upsert 해도 행은 하나다") {
            TestDatabase.migrated("order").use { db ->
                val listed = ListingCopyModel.listed(trda)

                db.transactions.write { commands.upsert(listed) }
                db.transactions.write { commands.upsert(listed) }

                db.copies() shouldBe listOf(listed)
            }
        }

        test("DELISTED 사본에 LISTED 를 upsert 하면 LISTED 로 바뀐다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { commands.upsert(ListingCopyModel(trda, ListingCopyStatus.DELISTED)) }

                db.transactions.write { commands.upsert(ListingCopyModel.listed(trda)) }

                val copy = db.transactions.read { queries.findBySymbol(trda) }
                copy?.status shouldBe ListingCopyStatus.LISTED
                copy?.isTradable() shouldBe true
            }
        }

        test("한 종목을 upsert 해도 다른 종목의 사본은 그대로다") {
            TestDatabase.migrated("order").use { db ->
                val other = ListingCopyModel(Symbol("DKBI"), ListingCopyStatus.DELISTED)
                db.transactions.write {
                    commands.upsert(ListingCopyModel.listed(trda))
                    commands.upsert(other)
                }

                db.transactions.write { commands.upsert(ListingCopyModel.listed(trda)) }

                db.copies() shouldContainExactlyInAnyOrder listOf(ListingCopyModel.listed(trda), other)
            }
        }
    })
