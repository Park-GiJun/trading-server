package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.order.domain.order.enums.OrderEventType
import com.gijun.trading.order.domain.order.model.OrderEventModel
import com.gijun.trading.order.domain.order.model.OrderFixtures
import com.gijun.trading.order.domain.order.vo.OrderEventSeq
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

class OrderEventTableTest :
    FunSpec({
        val order = OrderFixtures.pending()
        val orderId = order.orderId
        val later = OrderFixtures.LATER
        val placed = OrderEventModel.placed(order)
        val tradeId = TradeId.of(OrderFixtures.SYMBOL, EngineSequence(7))

        suspend fun TestDatabase.placeOrder() {
            transactions.write {
                OrderTable.insert { OrderTable.assign(it, order) }
                OrderEventTable.insert { OrderEventTable.assign(it, placed) }
            }
        }

        test("전이 기록을 seq 순으로 읽으면 모델과 같다") {
            TestDatabase.migrated("order").use { db ->
                db.placeOrder()
                val events =
                    listOf(
                        OrderEventModel.holdPlaced(orderId, OrderEventSeq(2), later),
                        OrderEventModel.tradeExecuted(orderId, OrderEventSeq(3), tradeId, later),
                        OrderEventModel.cancelRequested(orderId, OrderEventSeq(4), later),
                        OrderEventModel.orderCancelled(orderId, OrderEventSeq(5), later),
                    )
                db.transactions.write { events.forEach { event -> OrderEventTable.insert { OrderEventTable.assign(it, event) } } }

                db.transactions.read {
                    OrderEventTable
                        .selectAll()
                        .orderBy(OrderEventTable.seq, SortOrder.ASC)
                        .map(OrderEventTable::toModel)
                        .toList()
                } shouldContainExactly listOf(placed) + events
            }
        }

        test("같은 체결을 두 번 적으면 uq_order_event_ref 로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.placeOrder()
                db.transactions.write {
                    OrderEventTable.insert {
                        OrderEventTable.assign(it, OrderEventModel.tradeExecuted(orderId, OrderEventSeq(2), tradeId, later))
                    }
                }

                db.violationOf {
                    OrderEventTable.insert {
                        OrderEventTable.assign(it, OrderEventModel.tradeExecuted(orderId, OrderEventSeq(3), tradeId, later))
                    }
                } shouldBe "uq_order_event_ref"
            }
        }

        test("다른 체결은 같은 주문에 따로 적힌다") {
            TestDatabase.migrated("order").use { db ->
                db.placeOrder()
                val other = TradeId.of(OrderFixtures.SYMBOL, EngineSequence(8))

                db.transactions.write {
                    OrderEventTable.insert {
                        OrderEventTable.assign(it, OrderEventModel.tradeExecuted(orderId, OrderEventSeq(2), tradeId, later))
                    }
                    OrderEventTable.insert {
                        OrderEventTable.assign(it, OrderEventModel.tradeExecuted(orderId, OrderEventSeq(3), other, later))
                    }
                }

                db.transactions.read { OrderEventTable.selectAll().toList().size } shouldBe 3
            }
        }

        test("같은 주문의 같은 seq 는 pk_order_event 로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.placeOrder()

                db.violationOf {
                    OrderEventTable.insert {
                        OrderEventTable.assign(it, OrderEventModel.holdPlaced(orderId, OrderEventSeq.FIRST, later))
                    }
                } shouldBe "pk_order_event"
            }
        }

        test("없는 주문의 기록은 fk_order_event_orders 로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.violationOf { OrderEventTable.insert { OrderEventTable.assign(it, placed) } } shouldBe "fk_order_event_orders"
            }
        }

        test("종류와 맞지 않는 ref_id 는 chk_order_event_ref_id 로 막는다") {
            TestDatabase.migrated("order").use { db ->
                db.placeOrder()

                listOf(OrderEventType.HOLD_PLACED to "TRDA-7", OrderEventType.TRADE_EXECUTED to orderId.value).forEach { (type, ref) ->
                    db.violationOf {
                        OrderEventTable.insert {
                            it[OrderEventTable.orderId] = orderId.value
                            it[seq] = 2
                            it[eventType] = type
                            it[refId] = ref
                            it[occurredAt] = later
                        }
                    } shouldBe "chk_order_event_ref_id"
                }
            }
        }
    })
