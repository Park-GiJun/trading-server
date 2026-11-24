package com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.orderbook

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.engine.domain.EngineFixtures
import com.gijun.trading.engine.domain.orderbook.enums.BookOrderStatus
import com.gijun.trading.engine.domain.orderbook.model.BookOrderModel
import com.gijun.trading.engine.domain.orderbook.model.OrderBookModel
import com.gijun.trading.engine.domain.orderbook.service.OrderMatcher
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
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

class BookOrderTableTest :
    FunSpec({
        val order = EngineFixtures.buy(number = 1, price = 12_340, quantity = 10)
        val own = BookOrderTable.orderId eq order.orderId.value

        suspend fun TestDatabase.find(orderId: OrderId): BookOrderModel =
            transactions.read {
                BookOrderTable.toModel(
                    BookOrderTable
                        .selectAll()
                        .where { BookOrderTable.orderId eq orderId.value }
                        .single(),
                )
            }

        suspend fun TestDatabase.openOrders(): List<BookOrderModel> =
            transactions.read {
                BookOrderTable
                    .selectAll()
                    .where { (BookOrderTable.symbol eq EngineFixtures.SYMBOL.value) and (BookOrderTable.status eq BookOrderStatus.OPEN) }
                    .orderBy(BookOrderTable.sequence, SortOrder.ASC)
                    .map(BookOrderTable::toModel)
                    .toList()
            }

        test("넣은 호가 주문을 읽으면 모델과 같다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { BookOrderTable.insert { BookOrderTable.assign(it, order) } }

                db.find(order.orderId) shouldBe order
            }
        }

        test("체결과 취소로 바뀐 진행 값만 갱신하면 끝 상태까지 그대로 읽힌다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { BookOrderTable.insert { BookOrderTable.assign(it, order) } }

                listOf(order.fill(Quantity(3)), order.fill(Quantity(3)).cancel()).forEach { next ->
                    db.transactions.write { BookOrderTable.update({ own }) { BookOrderTable.assignProgress(it, next) } } shouldBe 1

                    db.find(order.orderId) shouldBe next
                }
                db.find(order.orderId).status shouldBe BookOrderStatus.CANCELLED
            }
        }

        test("도착하자마자 전부 체결되거나 취소된 주문도 한 행으로 남는다") {
            TestDatabase.migrated("engine").use { db ->
                val filled = order.fill(Quantity(10))
                val cancelled = EngineFixtures.sell(number = 2, price = 12_340, quantity = 5).cancel()
                db.transactions.write {
                    BookOrderTable.insert { BookOrderTable.assign(it, filled) }
                    BookOrderTable.insert { BookOrderTable.assign(it, cancelled) }
                }

                db.find(filled.orderId) shouldBe filled
                db.find(cancelled.orderId) shouldBe cancelled
                db.openOrders() shouldBe emptyList()
            }
        }

        test("매칭한 결과를 적고 OPEN 행에서 다시 만든 호가창은 메모리 호가창과 같다") {
            TestDatabase.migrated("engine").use { db ->
                val resting =
                    listOf(
                        EngineFixtures.sell(number = 1, price = 12_340, quantity = 3),
                        EngineFixtures.sell(number = 2, price = 12_350, quantity = 5),
                        EngineFixtures.buy(number = 3, price = 12_320, quantity = 4),
                    )
                db.transactions.write { resting.forEach { open -> BookOrderTable.insert { BookOrderTable.assign(it, open) } } }
                val incoming = EngineFixtures.buy(number = 4, price = 12_350, quantity = 10)

                val result =
                    OrderMatcher.match(
                        EngineFixtures.book(*resting.toTypedArray()),
                        incoming,
                        incoming.sequence.next(),
                        EngineFixtures.NOW,
                    )
                db.transactions.write {
                    BookOrderTable.insert { BookOrderTable.assign(it, result.incoming) }
                    result.makers.forEach { maker ->
                        BookOrderTable.update(
                            { BookOrderTable.orderId eq maker.orderId.value },
                        ) { BookOrderTable.assignProgress(it, maker) }
                    }
                }

                OrderBookModel.restore(EngineFixtures.SYMBOL, db.openOrders()) shouldBe result.book
                db.openOrders().sumOf { it.remainingQuantity.value } shouldBe result.book.openOrders().sumOf { it.remainingQuantity.value }
            }
        }

        test("같은 주문은 pk_book_order 로 한 번만 도착한다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { BookOrderTable.insert { BookOrderTable.assign(it, order) } }

                db.violationOf { BookOrderTable.insert { BookOrderTable.assign(it, order) } } shouldBe "pk_book_order"
            }
        }

        test("한 종목의 같은 시퀀스는 uq_book_order_sequence 로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { BookOrderTable.insert { BookOrderTable.assign(it, order) } }

                db.violationOf {
                    BookOrderTable.insert {
                        BookOrderTable.assign(
                            it,
                            EngineFixtures.sell(number = 2, price = 12_350, quantity = 1).copy(sequence = order.sequence),
                        )
                    }
                } shouldBe "uq_book_order_sequence"
            }
        }

        test("남은 수량과 상태가 어긋나면 chk_book_order_status 로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { BookOrderTable.insert { BookOrderTable.assign(it, order) } }

                listOf(BookOrderStatus.FILLED, BookOrderStatus.CANCELLED).forEach { wrong ->
                    db.violationOf { BookOrderTable.update({ own }) { it[status] = wrong } } shouldBe "chk_book_order_status"
                }
                db.violationOf { BookOrderTable.update({ own }) { it[remainingQuantity] = 0 } } shouldBe "chk_book_order_status"
                db.violationOf {
                    BookOrderTable.update({ own }) {
                        it[remainingQuantity] = 5
                        it[cancelledQuantity] = 5
                    }
                } shouldBe "chk_book_order_status"
            }
        }

        test("남은 수량과 취소 수량의 합이 주문 수량을 넘으면 chk_book_order_quantity_sum 으로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { BookOrderTable.insert { BookOrderTable.assign(it, order) } }

                db.violationOf { BookOrderTable.update({ own }) { it[remainingQuantity] = 11 } } shouldBe "chk_book_order_quantity_sum"
            }
        }
    })
