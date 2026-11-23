package com.gijun.trading.contracts

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.contracts.vo.UserId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

class EventIdsTest :
    FunSpec({
        val userId = UserId("0192f0c4-7a1e-7000-8000-000000000001")
        val orderId = OrderId("0192f0c4-7a1e-7000-8000-0000000000a1")

        val byOrderId: List<(OrderId) -> String> =
            listOf(
                EventIds::orderPlaced,
                EventIds::holdPlaced,
                EventIds::holdRejected,
                EventIds::orderSubmitted,
                EventIds::cancelRequested,
                EventIds::orderCancelled,
            )

        test("eventId 는 F001 §7 의 규칙과 같다") {
            EventIds.userRegistered(userId) shouldBe "user-registered:0192f0c4-7a1e-7000-8000-000000000001"
            EventIds.listingListed(Symbol("TRDA")) shouldBe "listing-listed:TRDA"
            EventIds.orderPlaced(orderId) shouldBe "order-placed:0192f0c4-7a1e-7000-8000-0000000000a1"
            EventIds.holdPlaced(orderId) shouldBe "hold-placed:0192f0c4-7a1e-7000-8000-0000000000a1"
            EventIds.holdRejected(orderId) shouldBe "hold-rejected:0192f0c4-7a1e-7000-8000-0000000000a1"
            EventIds.orderSubmitted(orderId) shouldBe "order-submitted:0192f0c4-7a1e-7000-8000-0000000000a1"
            EventIds.cancelRequested(orderId) shouldBe "cancel-requested:0192f0c4-7a1e-7000-8000-0000000000a1"
            EventIds.orderCancelled(orderId) shouldBe "order-cancelled:0192f0c4-7a1e-7000-8000-0000000000a1"
            EventIds.tradeExecuted(TradeId("TRDA-42")) shouldBe "trade-executed:TRDA-42"
            EventIds.bookChanged(Symbol("TRDA"), EngineSequence(42)) shouldBe "book-changed:TRDA-42"
        }

        test("시퀀스로 만드는 eventId 는 가장 긴 값도 processed_event 에 들어가는 길이다") {
            val longest = EngineSequence(Long.MAX_VALUE)

            EventIds.tradeExecuted(TradeId.of(Symbol("ABCDEFGH"), longest)).length shouldBeLessThanOrEqual 64
            EventIds.bookChanged(Symbol("ABCDEFGH"), longest).length shouldBeLessThanOrEqual 64
        }

        test("같은 orderId 로 만든 eventId 는 토픽마다 다르다") {
            byOrderId.map { it(orderId) }.toSet().size shouldBe byOrderId.size
        }

        test("orderId 로 만든 eventId 는 processed_event 에 들어가는 길이다") {
            byOrderId.forEach { it(orderId).length shouldBeLessThanOrEqual 64 }
            EventIds.cancelRequested(orderId).length shouldBe 53
        }

        test("UUID userId 의 eventId 는 processed_event 에 들어가는 길이다") {
            EventIds.userRegistered(userId).length shouldBe 52
        }

        test("가장 긴 symbol 의 eventId 는 processed_event 에 들어가는 길이다") {
            EventIds.listingListed(Symbol("ABCDEFGH")) shouldBe "listing-listed:ABCDEFGH"
        }
    })
