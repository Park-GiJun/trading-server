package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.holding

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.account.infrastructure.adapter.outbound.persistence.account.AccountTable
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class HoldingTableTest :
    FunSpec({
        val holding = AccountFixtures.holding()
        val own = (HoldingTable.userId eq holding.userId.value) and (HoldingTable.symbol eq holding.symbol.value)

        suspend fun TestDatabase.openAccount() {
            transactions.write { AccountTable.insert { AccountTable.assign(it, AccountFixtures.account()) } }
        }

        test("넣은 보유 종목을 symbol 순으로 읽으면 모델과 같다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                val other = AccountFixtures.holding(symbol = Symbol("DKBI"), available = 30, reserved = 70, costBasis = 31_200_000)
                db.transactions.write {
                    HoldingTable.insert { HoldingTable.assign(it, holding) }
                    HoldingTable.insert { HoldingTable.assign(it, other) }
                }

                db.transactions.read {
                    HoldingTable
                        .selectAll()
                        .orderBy(HoldingTable.symbol, SortOrder.ASC)
                        .map(HoldingTable::toModel)
                        .toList()
                } shouldContainExactly listOf(other, holding)
            }
        }

        test("매도 체결로 바뀐 수량과 원가만 갱신한다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { HoldingTable.insert { HoldingTable.assign(it, holding) } }
                val sold = holding.reserve(Quantity(10)).removeSold(Quantity(4)).addBought(Quantity(1), Price(12_300))

                db.transactions.write { HoldingTable.update({ own }) { HoldingTable.assignBalance(it, sold) } } shouldBe 1

                db.transactions.read { HoldingTable.toModel(HoldingTable.selectAll().single()) } shouldBe sold
            }
        }

        test("같은 계좌의 같은 종목은 pk_holding 으로 한 행이다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { HoldingTable.insert { HoldingTable.assign(it, holding) } }

                db.violationOf { HoldingTable.insert { HoldingTable.assign(it, holding) } } shouldBe "pk_holding"
            }
        }

        test("계좌가 없는 회원의 보유 종목은 fk_holding_account 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.violationOf { HoldingTable.insert { HoldingTable.assign(it, holding) } } shouldBe "fk_holding_account"
            }
        }

        test("수량이 음수가 되는 갱신은 CHECK 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { HoldingTable.insert { HoldingTable.assign(it, holding) } }

                db.violationOf { HoldingTable.update({ own }) { it[availableQuantity] = -1 } } shouldBe "chk_holding_available_quantity"
                db.violationOf { HoldingTable.update({ own }) { it[reservedQuantity] = -1 } } shouldBe "chk_holding_reserved_quantity"
                db.violationOf { HoldingTable.update({ own }) { it[costBasis] = -1 } } shouldBe "chk_holding_cost_basis"
            }
        }

        test("수량 합이 0 인데 원가가 남는 갱신은 chk_holding_empty_cost_basis 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { HoldingTable.insert { HoldingTable.assign(it, holding) } }

                db.violationOf {
                    HoldingTable.update({ own }) {
                        it[availableQuantity] = 0
                        it[reservedQuantity] = 0
                        it[costBasis] = 1
                    }
                } shouldBe "chk_holding_empty_cost_basis"
            }
        }
    })
