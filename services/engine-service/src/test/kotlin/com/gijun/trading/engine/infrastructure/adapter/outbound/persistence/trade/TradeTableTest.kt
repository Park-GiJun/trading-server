package com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.trade

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.engine.domain.EngineFixtures
import com.gijun.trading.engine.domain.orderbook.service.MatchResult
import com.gijun.trading.engine.domain.orderbook.service.OrderMatcher
import com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.orderbook.BookOrderTable
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

class TradeTableTest :
    FunSpec({
        val first = EngineFixtures.sell(number = 1, price = 12_340, quantity = 3)
        val second = EngineFixtures.sell(number = 2, price = 12_350, quantity = 5)
        val incoming = EngineFixtures.buy(number = 3, price = 12_350, quantity = 10)
        val matched: MatchResult =
            OrderMatcher.match(EngineFixtures.book(first, second), incoming, incoming.sequence.next(), EngineFixtures.NOW)
        val trade = matched.trades.first()

        suspend fun TestDatabase.arriveOrders() {
            transactions.write {
                listOf(first, second, incoming).forEach { order -> BookOrderTable.insert { BookOrderTable.assign(it, order) } }
            }
        }

        test("매칭이 만든 체결을 적고 시퀀스 순으로 읽으면 모델과 같다") {
            TestDatabase.migrated("engine").use { db ->
                db.arriveOrders()
                db.transactions.write { matched.trades.forEach { made -> TradeTable.insert { TradeTable.assign(it, made) } } }

                val trades =
                    db.transactions.read {
                        TradeTable
                            .selectAll()
                            .orderBy(TradeTable.sequence, SortOrder.ASC)
                            .map(TradeTable::toModel)
                            .toList()
                    }

                trades shouldContainExactly matched.trades
                trades.map { it.tradeId.value } shouldContainExactly listOf("TRDA-4", "TRDA-5")
            }
        }

        test("같은 체결은 pk_trade 로 한 번만 들어간다") {
            TestDatabase.migrated("engine").use { db ->
                db.arriveOrders()
                db.transactions.write { TradeTable.insert { TradeTable.assign(it, trade) } }

                db.violationOf { TradeTable.insert { TradeTable.assign(it, trade) } } shouldBe "pk_trade"
            }
        }

        test("trade_id 가 symbol-sequence 가 아니면 chk_trade_trade_id 로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.arriveOrders()

                db.violationOf {
                    TradeTable.insert {
                        TradeTable.assign(it, trade)
                        it[tradeId] = TradeId.of(EngineFixtures.SYMBOL, EngineSequence(99)).value
                    }
                } shouldBe "chk_trade_trade_id"
            }
        }

        test("호가 주문에 없는 주문의 체결은 FK 로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.violationOf { TradeTable.insert { TradeTable.assign(it, trade) } } shouldBe "fk_trade_buy_order"
            }
        }

        test("매수 주문과 매도 주문이 같으면 chk_trade_orders 로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.arriveOrders()

                db.violationOf {
                    TradeTable.insert {
                        TradeTable.assign(it, trade)
                        it[sellOrderId] = trade.buyOrderId.value
                    }
                } shouldBe "chk_trade_orders"
            }
        }

        test("수량이 0 이하면 chk_trade_quantity 로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.arriveOrders()

                db.violationOf {
                    TradeTable.insert {
                        TradeTable.assign(it, trade)
                        it[quantity] = 0
                    }
                } shouldBe "chk_trade_quantity"
            }
        }
    })
