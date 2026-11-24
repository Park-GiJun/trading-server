package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.orderhold

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.account.domain.orderhold.enums.OrderHoldStatus
import com.gijun.trading.account.domain.orderhold.model.OrderHoldModel
import com.gijun.trading.account.infrastructure.adapter.outbound.persistence.account.AccountTable
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class OrderHoldTableTest :
    FunSpec({
        val buy = AccountFixtures.hold(side = Side.BUY)
        val sell = AccountFixtures.hold(side = Side.SELL, orderId = OrderId("99999999-8888-4777-8666-555555555555"))

        suspend fun TestDatabase.openAccount() {
            transactions.write { AccountTable.insert { AccountTable.assign(it, AccountFixtures.account()) } }
        }

        suspend fun TestDatabase.find(orderId: OrderId): OrderHoldModel =
            transactions.read {
                OrderHoldTable.toModel(
                    OrderHoldTable
                        .selectAll()
                        .where { OrderHoldTable.orderId eq orderId.value }
                        .single(),
                )
            }

        test("넣은 매수 · 매도 묶기를 읽으면 모델과 같다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write {
                    OrderHoldTable.insert { OrderHoldTable.assign(it, buy) }
                    OrderHoldTable.insert { OrderHoldTable.assign(it, sell) }
                }

                db.find(buy.orderId) shouldBe buy
                db.find(sell.orderId) shouldBe sell
            }
        }

        test("체결과 취소로 바뀐 진행 값만 갱신하면 끝 상태까지 그대로 읽힌다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { OrderHoldTable.insert { OrderHoldTable.assign(it, buy) } }

                listOf(
                    buy.applyTrade(Quantity(3)),
                    buy.applyTrade(Quantity(3)).applyCancel(Quantity(7)),
                ).forEach { next ->
                    db.transactions.write {
                        OrderHoldTable.update({ OrderHoldTable.orderId eq buy.orderId.value }) { OrderHoldTable.assignProgress(it, next) }
                    } shouldBe 1

                    db.find(buy.orderId) shouldBe next
                }
                db.find(buy.orderId).status shouldBe OrderHoldStatus.RELEASED
            }
        }

        test("같은 주문의 묶기는 pk_order_hold 로 한 번만 들어간다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { OrderHoldTable.insert { OrderHoldTable.assign(it, buy) } }

                db.violationOf { OrderHoldTable.insert { OrderHoldTable.assign(it, buy) } } shouldBe "pk_order_hold"
            }
        }

        test("계좌가 없는 회원의 묶기는 fk_order_hold_account 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.violationOf { OrderHoldTable.insert { OrderHoldTable.assign(it, buy) } } shouldBe "fk_order_hold_account"
            }
        }

        test("남은 수량이 있는데 HELD 를 떠나는 갱신은 chk_order_hold_status 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { OrderHoldTable.insert { OrderHoldTable.assign(it, sell) } }

                listOf(OrderHoldStatus.RELEASED, OrderHoldStatus.SETTLED).forEach { left ->
                    db.violationOf {
                        OrderHoldTable.update({ OrderHoldTable.orderId eq sell.orderId.value }) { it[status] = left }
                    } shouldBe "chk_order_hold_status"
                }
            }
        }

        test("남은 수량이 0 인데 HELD 로 두거나 끝 상태가 취소분과 어긋나면 chk_order_hold_status 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { OrderHoldTable.insert { OrderHoldTable.assign(it, sell) } }

                db.violationOf {
                    OrderHoldTable.update({ OrderHoldTable.orderId eq sell.orderId.value }) { it[remainingQuantity] = 0 }
                } shouldBe "chk_order_hold_status"
                db.violationOf {
                    OrderHoldTable.update({ OrderHoldTable.orderId eq sell.orderId.value }) {
                        it[remainingQuantity] = 0
                        it[cancelledQuantity] = 7
                        it[status] = OrderHoldStatus.SETTLED
                    }
                } shouldBe "chk_order_hold_status"
            }
        }

        test("매수의 묶인 대금이 지정가 x 남은 수량과 다르면 chk_order_hold_held_amount 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write {
                    OrderHoldTable.insert { OrderHoldTable.assign(it, buy) }
                    OrderHoldTable.insert { OrderHoldTable.assign(it, sell) }
                }

                db.violationOf {
                    OrderHoldTable.update({ OrderHoldTable.orderId eq buy.orderId.value }) { it[remainingQuantity] = 6 }
                } shouldBe "chk_order_hold_held_amount"
                db.violationOf {
                    OrderHoldTable.update({ OrderHoldTable.orderId eq sell.orderId.value }) { it[heldAmount] = 1 }
                } shouldBe "chk_order_hold_held_amount"
            }
        }

        test("남은 수량과 취소 수량의 합이 묶은 수량을 넘으면 chk_order_hold_quantity_sum 으로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccount()
                db.transactions.write { OrderHoldTable.insert { OrderHoldTable.assign(it, sell) } }

                db.violationOf {
                    OrderHoldTable.update({ OrderHoldTable.orderId eq sell.orderId.value }) { it[cancelledQuantity] = 1 }
                } shouldBe "chk_order_hold_quantity_sum"
            }
        }
    })
