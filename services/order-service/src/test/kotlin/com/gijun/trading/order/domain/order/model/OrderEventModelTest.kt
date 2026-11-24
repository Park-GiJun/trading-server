package com.gijun.trading.order.domain.order.model

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.order.domain.listingcopy.enums.ListingCopyStatus
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel
import com.gijun.trading.order.domain.order.enums.OrderEventType
import com.gijun.trading.order.domain.order.vo.OrderEventSeq
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class OrderEventModelTest :
    FunSpec({
        val order = OrderFixtures.pending()
        val orderId = order.orderId
        val later = OrderFixtures.LATER
        val tradeId = TradeId.of(OrderFixtures.SYMBOL, EngineSequence(7))

        test("접수 기록은 seq 1 이고 주문의 접수 시각과 같다") {
            val placed = OrderEventModel.placed(order)

            placed.seq shouldBe OrderEventSeq.FIRST
            placed.eventType shouldBe OrderEventType.PLACED
            placed.refId shouldBe orderId.value
            placed.occurredAt shouldBe order.createdAt
        }

        test("체결 기록의 refId 는 tradeId 이고 나머지는 orderId 다") {
            val seq = OrderEventSeq(2)

            OrderEventModel.tradeExecuted(orderId, seq, tradeId, later).refId shouldBe "TRDA-7"
            listOf(
                OrderEventModel.holdPlaced(orderId, seq, later),
                OrderEventModel.holdRejected(orderId, seq, later),
                OrderEventModel.cancelRequested(orderId, seq, later),
                OrderEventModel.orderCancelled(orderId, seq, later),
            ).map { it.eventType to it.refId } shouldContainExactly
                listOf(
                    OrderEventType.HOLD_PLACED to orderId.value,
                    OrderEventType.HOLD_REJECTED to orderId.value,
                    OrderEventType.CANCEL_REQUESTED to orderId.value,
                    OrderEventType.ORDER_CANCELLED to orderId.value,
                )
        }

        test("종류와 맞지 않는 refId 로는 만들 수 없다") {
            val placed = OrderEventModel.placed(order)

            shouldThrow<IllegalArgumentException> { placed.copy(refId = "TRDA-7") }
            shouldThrow<IllegalArgumentException> { placed.copy(eventType = OrderEventType.TRADE_EXECUTED) }
            shouldThrow<IllegalArgumentException> { OrderEventSeq(0) }
        }

        test("LISTED 인 종목 사본만 주문을 받을 수 있다") {
            ListingCopyModel.listed(OrderFixtures.SYMBOL).isTradable() shouldBe true
            ListingCopyModel(OrderFixtures.SYMBOL, ListingCopyStatus.DELISTED).isTradable() shouldBe false
        }
    })
