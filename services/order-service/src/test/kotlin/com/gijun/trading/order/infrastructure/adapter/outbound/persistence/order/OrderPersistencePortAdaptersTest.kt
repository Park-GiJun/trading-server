package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.order

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.application.port.outbound.persistence.OrderInsertResult
import com.gijun.trading.order.domain.order.model.OrderEventModel
import com.gijun.trading.order.domain.order.model.OrderFixtures
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.r2dbc.selectAll

class OrderPersistencePortAdaptersTest :
    FunSpec({
        val commands = OrderCommandPersistenceAdapter()
        val queries = OrderQueryPersistenceAdapter()
        val pending = OrderFixtures.pending()

        test("새 멱등 키의 주문은 Inserted 이고 키로 다시 찾으면 같은 모델이다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { commands.insert(pending) } shouldBe OrderInsertResult.Inserted

                db.transactions.read { queries.findByIdempotencyKey(OrderFixtures.USER, IdempotencyKey("key-1")) } shouldBe pending
            }
        }

        test("같은 회원의 같은 멱등 키는 예외 없이 IdempotencyKeyTaken 이고 먼저 들어간 주문이 남는다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { commands.insert(pending) }
                val second = OrderFixtures.pending(orderId = OrderFixtures.OTHER_ORDER, quantity = 20)

                db.transactions.write { commands.insert(second) } shouldBe OrderInsertResult.IdempotencyKeyTaken

                db.transactions.read { OrderTable.selectAll().map(OrderTable::toModel).toList() } shouldBe listOf(pending)
            }
        }

        test("멱등 키로 찾을 때 다른 회원의 같은 키는 보이지 않는다") {
            TestDatabase.migrated("order").use { db ->
                db.transactions.write { commands.insert(pending) }

                db.transactions.read {
                    queries.findByIdempotencyKey(UserId("8c1e3f2b-5a47-4d09-9e1b-6c7d8e9f0a1b"), IdempotencyKey("key-1"))
                } shouldBe null
                db.transactions.read { queries.findByIdempotencyKey(OrderFixtures.USER, IdempotencyKey("key-2")) } shouldBe null
            }
        }

        test("접수 기록을 적으면 order_event 에 그대로 남는다") {
            TestDatabase.migrated("order").use { db ->
                val event = OrderEventModel.placed(pending)

                db.transactions.write {
                    commands.insert(pending)
                    commands.appendEvent(event)
                }

                db.transactions.read { OrderEventTable.selectAll().map(OrderEventTable::toModel).toList() } shouldBe listOf(event)
            }
        }
    })
