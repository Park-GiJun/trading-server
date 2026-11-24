package com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.cancelrequest

import com.gijun.trading.engine.domain.EngineFixtures
import com.gijun.trading.engine.domain.cancelrequest.model.CancelRequestModel
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

class CancelRequestTableTest :
    FunSpec({
        val request =
            CancelRequestModel(orderId = EngineFixtures.orderId(1), symbol = EngineFixtures.SYMBOL, requestedAt = EngineFixtures.NOW)

        test("주문보다 먼저 온 취소 요청을 적고 읽으면 모델과 같다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { CancelRequestTable.insert { CancelRequestTable.assign(it, request) } }

                db.transactions.read { CancelRequestTable.toModel(CancelRequestTable.selectAll().single()) } shouldBe request
            }
        }

        test("호가 주문이 없어도 취소 요청을 적을 수 있다") {
            TestDatabase.migrated("engine").use { db ->
                db.violationOf { CancelRequestTable.insert { CancelRequestTable.assign(it, request) } } shouldBe null
            }
        }

        test("같은 주문의 취소 요청은 pk_cancel_request 로 한 번만 들어간다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { CancelRequestTable.insert { CancelRequestTable.assign(it, request) } }

                db.violationOf { CancelRequestTable.insert { CancelRequestTable.assign(it, request) } } shouldBe "pk_cancel_request"
            }
        }

        test("UUID 가 아닌 order_id 는 chk_cancel_request_order_id 로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.violationOf {
                    CancelRequestTable.insert {
                        it[orderId] = "order-1"
                        it[symbol] = "TRDA"
                        it[requestedAt] = EngineFixtures.NOW
                    }
                } shouldBe "chk_cancel_request_order_id"
            }
        }
    })
