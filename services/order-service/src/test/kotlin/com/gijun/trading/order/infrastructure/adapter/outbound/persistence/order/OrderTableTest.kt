package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order

import com.gijun.trading.contracts.vo.HoldRejectReason
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.order.domain.order.enums.OrderStatus
import com.gijun.trading.order.domain.order.model.OrderFixtures
import com.gijun.trading.order.domain.order.model.OrderModel
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class OrderTableTest :
    FunSpec({
        val later = OrderFixtures.LATER
        val pending = OrderFixtures.pending()
        val own = OrderTable.orderId eq pending.orderId.value

        suspend fun TestDatabase.find(orderId: OrderId): OrderModel =
            transactions.read {
                OrderTable.toModel(
                    OrderTable
                        .selectAll()
                        .where { OrderTable.orderId eq orderId.value }
                        .single(),
                )
            }

        test("넣은 주문을 읽으면 모델과 같다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { OrderTable.insert { OrderTable.assign(it, pending) } }

                db.find(pending.orderId) shouldBe pending
            }
        }

        test("전이마다 진행 값만 갱신하면 끝 상태까지 그대로 읽힌다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { OrderTable.insert { OrderTable.assign(it, pending) } }
                val open = pending.holdPlaced(later)
                val partial = open.applyTrade(Quantity(3), later)
                val requested = partial.requestCancel(later)
                val cancelled = requested.applyCancelled(Quantity(7), Quantity(3), later)

                listOf(open, partial, requested, cancelled).forEach { next ->
                    db.transactions.write { OrderTable.update({ own }) { OrderTable.assignProgress(it, next) } } shouldBe 1

                    db.find(pending.orderId) shouldBe next
                }
                db.find(pending.orderId).status shouldBe OrderStatus.CANCELLED
            }
        }

        test("거절한 주문은 사유와 함께 읽힌다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { OrderTable.insert { OrderTable.assign(it, pending) } }
                val rejected = pending.reject(HoldRejectReason.INSUFFICIENT_QUANTITY, later)

                db.transactions.write { OrderTable.update({ own }) { OrderTable.assignProgress(it, rejected) } }

                db.find(pending.orderId) shouldBe rejected
            }
        }

        test("같은 회원의 같은 멱등 키는 uq_orders_idempotency_key 로 한 번만 들어간다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { OrderTable.insert { OrderTable.assign(it, pending) } }

                db.violationOf {
                    OrderTable.insert { OrderTable.assign(it, OrderFixtures.pending(orderId = OrderFixtures.OTHER_ORDER)) }
                } shouldBe "uq_orders_idempotency_key"
            }
        }

        test("멱등 키가 다르면 같은 회원의 주문이 따로 들어간다") {
            TestDatabase.migrated("order").use { db ->
                val other = OrderFixtures.pending(orderId = OrderFixtures.OTHER_ORDER, idempotencyKey = "key-2")
                db.transactions.write {
                    OrderTable.insert { OrderTable.assign(it, pending) }
                    OrderTable.insert { OrderTable.assign(it, other) }
                }

                db.find(other.orderId) shouldBe other
            }
        }

        test("같은 orderId 는 pk_orders 로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { OrderTable.insert { OrderTable.assign(it, pending) } }

                db.violationOf {
                    OrderTable.insert { OrderTable.assign(it, OrderFixtures.pending(idempotencyKey = "key-2")) }
                } shouldBe "pk_orders"
            }
        }

        test("체결 수량과 취소 수량의 합이 주문 수량을 넘으면 chk_orders_quantity_sum 으로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { OrderTable.insert { OrderTable.assign(it, pending) } }

                db.violationOf {
                    OrderTable.update({ own }) {
                        it[filledQuantity] = 6
                        it[cancelledQuantity] = 5
                        it[status] = OrderStatus.CANCELLED
                    }
                } shouldBe "chk_orders_quantity_sum"
            }
        }

        test("수량이 남았는데 종료 상태로 두면 chk_orders_status 로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { OrderTable.insert { OrderTable.assign(it, pending) } }

                listOf(OrderStatus.FILLED, OrderStatus.CANCELLED, OrderStatus.PARTIALLY_FILLED).forEach { wrong ->
                    db.violationOf { OrderTable.update({ own }) { it[status] = wrong } } shouldBe "chk_orders_status"
                }
                db.violationOf {
                    OrderTable.update({ own }) {
                        it[status] = OrderStatus.CANCELLED
                        it[filledQuantity] = 3
                        it[cancelledQuantity] = 6
                    }
                } shouldBe "chk_orders_status"
            }
        }

        test("REJECTED 가 아닌데 사유가 있거나 REJECTED 인데 사유가 없으면 chk_orders_reject_reason 으로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { OrderTable.insert { OrderTable.assign(it, pending) } }

                db.violationOf {
                    OrderTable.update({ own }) { it[rejectReason] = HoldRejectReason.INSUFFICIENT_CASH }
                } shouldBe "chk_orders_reject_reason"
                db.violationOf { OrderTable.update({ own }) { it[status] = OrderStatus.REJECTED } } shouldBe "chk_orders_reject_reason"
            }
        }
    })
