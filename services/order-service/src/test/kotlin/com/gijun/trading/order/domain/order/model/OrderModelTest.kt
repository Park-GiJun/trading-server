package com.gijun.trading.order.domain.order.model

import com.gijun.trading.contracts.vo.HoldRejectReason
import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.domain.order.enums.OrderStatus
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import com.gijun.trading.order.shared.domain.exception.InvalidOrderException
import com.gijun.trading.order.shared.domain.exception.OrderErrorCode
import com.gijun.trading.order.shared.domain.exception.OrderNotCancellableException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class OrderModelTest :
    FunSpec({
        val now = OrderFixtures.NOW
        val later = OrderFixtures.LATER
        val pending = OrderFixtures.pending()
        val open = OrderFixtures.open()

        test("접수한 주문은 PENDING 이고 체결 · 취소 수량이 0 이다") {
            pending.status shouldBe OrderStatus.PENDING
            pending.filledQuantity shouldBe Quantity.ZERO
            pending.cancelledQuantity shouldBe Quantity.ZERO
            pending.remainingQuantity() shouldBe Quantity(10)
            pending.rejectReason shouldBe null
            pending.createdAt shouldBe now
            pending.updatedAt shouldBe now
        }

        test("지정가가 아니면 INVALID_ORDER 다") {
            shouldThrow<InvalidOrderException> { OrderFixtures.pending(type = OrderType.MARKET) }.errorCode shouldBe
                OrderErrorCode.INVALID_ORDER
        }

        test("수량이 0 이거나 가격이 호가 단위에 맞지 않으면 INVALID_ORDER 다") {
            shouldThrow<InvalidOrderException> { OrderFixtures.pending(quantity = 0) }
            shouldThrow<InvalidOrderException> { OrderFixtures.pending(price = 12_345) }
            shouldThrow<InvalidOrderException> { OrderFixtures.pending(price = 72_350) }
            OrderFixtures.pending(price = 1_999).price shouldBe Price(1_999)
        }

        test("주문 금액은 10^13 원까지이고 넘거나 넘치면 INVALID_ORDER 다") {
            OrderFixtures.pending(price = 1_000_000, quantity = 10_000_000).quantity shouldBe Quantity(10_000_000)
            shouldThrow<InvalidOrderException> { OrderFixtures.pending(price = 1_000_000, quantity = 10_000_001) }
            shouldThrow<InvalidOrderException> { OrderFixtures.pending(price = 1_000_000, quantity = Long.MAX_VALUE) }
        }

        test("대금이 묶이면 PENDING 에서 OPEN 이 된다") {
            val opened = pending.holdPlaced(later)

            opened.status shouldBe OrderStatus.OPEN
            opened.updatedAt shouldBe later
            opened.createdAt shouldBe now
            shouldThrow<IllegalStateException> { opened.holdPlaced(later) }
        }

        test("대금 묶기가 거절되면 REJECTED 이고 사유가 남는다") {
            val rejected = pending.reject(HoldRejectReason.INSUFFICIENT_CASH, later)

            rejected.status shouldBe OrderStatus.REJECTED
            rejected.rejectReason shouldBe HoldRejectReason.INSUFFICIENT_CASH
            rejected.isTerminal() shouldBe true
            shouldThrow<IllegalStateException> { open.reject(HoldRejectReason.INSUFFICIENT_CASH, later) }
            shouldThrow<IllegalStateException> { rejected.holdPlaced(later) }
        }

        test("일부 체결하면 PARTIALLY_FILLED, 전부 체결하면 FILLED 다") {
            val partial = open.applyTrade(Quantity(4), later)

            partial.status shouldBe OrderStatus.PARTIALLY_FILLED
            partial.filledQuantity shouldBe Quantity(4)
            partial.remainingQuantity() shouldBe Quantity(6)

            val filled = partial.applyTrade(Quantity(6), later)

            filled.status shouldBe OrderStatus.FILLED
            filled.remainingQuantity() shouldBe Quantity.ZERO
            filled.isTerminal() shouldBe true
            open.applyTrade(Quantity(10), later).status shouldBe OrderStatus.FILLED
        }

        test("남은 수량보다 많이 체결하거나 끝난 주문에 체결할 수 없다") {
            shouldThrow<IllegalArgumentException> { open.applyTrade(Quantity(11), later) }
            shouldThrow<IllegalArgumentException> { open.applyTrade(Quantity.ZERO, later) }
            shouldThrow<IllegalStateException> { pending.applyTrade(Quantity(1), later) }
            shouldThrow<IllegalStateException> { open.applyTrade(Quantity(10), later).applyTrade(Quantity(1), later) }
        }

        test("OPEN 과 PARTIALLY_FILLED 주문만 취소를 요청할 수 있다") {
            open.requestCancel(later).status shouldBe OrderStatus.CANCEL_REQUESTED
            open.applyTrade(Quantity(4), later).requestCancel(later).status shouldBe OrderStatus.CANCEL_REQUESTED

            listOf(
                pending,
                pending.reject(HoldRejectReason.ACCOUNT_NOT_OPENED, later),
                open.applyTrade(Quantity(10), later),
                open.requestCancel(later),
            ).forEach { order ->
                shouldThrow<OrderNotCancellableException> { order.requestCancel(later) }.errorCode shouldBe
                    OrderErrorCode.ORDER_NOT_CANCELLABLE
            }
        }

        test("체결 뒤에 취소가 오면 곧바로 CANCELLED 다") {
            val requested = open.applyTrade(Quantity(3), later).requestCancel(later)

            val cancelled = requested.applyCancelled(Quantity(7), Quantity(3), later)

            cancelled.status shouldBe OrderStatus.CANCELLED
            cancelled.cancelledQuantity shouldBe Quantity(7)
            cancelled.filledQuantity shouldBe Quantity(3)
            cancelled.remainingQuantity() shouldBe Quantity.ZERO
        }

        test("취소가 마지막 체결보다 먼저 오면 CANCEL_REQUESTED 에 머물다가 늦은 체결로 CANCELLED 가 된다") {
            val waiting = open.requestCancel(later).applyCancelled(Quantity(7), Quantity(3), later)

            waiting.status shouldBe OrderStatus.CANCEL_REQUESTED
            waiting.cancelledQuantity shouldBe Quantity(7)
            waiting.remainingQuantity() shouldBe Quantity(3)

            val stillWaiting = waiting.applyTrade(Quantity(1), later)

            stillWaiting.status shouldBe OrderStatus.CANCEL_REQUESTED

            stillWaiting.applyTrade(Quantity(2), later).status shouldBe OrderStatus.CANCELLED
        }

        test("체결과 취소를 어느 순서로 반영해도 끝 값이 같다") {
            val requested = open.requestCancel(later)

            val tradeFirst = requested.applyTrade(Quantity(3), later).applyCancelled(Quantity(7), Quantity(3), later)
            val cancelFirst = requested.applyCancelled(Quantity(7), Quantity(3), later).applyTrade(Quantity(3), later)

            tradeFirst shouldBe cancelFirst
            tradeFirst.status shouldBe OrderStatus.CANCELLED
        }

        test("취소가 닿기 전에 전부 체결되면 CANCEL_REQUESTED 에서 FILLED 가 된다") {
            val filled = open.requestCancel(later).applyTrade(Quantity(10), later)

            filled.status shouldBe OrderStatus.FILLED
            filled.cancelledQuantity shouldBe Quantity.ZERO
        }

        test("취소 요청 뒤 일부만 체결되면 CANCEL_REQUESTED 에 머문다") {
            open.requestCancel(later).applyTrade(Quantity(4), later).status shouldBe OrderStatus.CANCEL_REQUESTED
        }

        test("엔진의 수량과 맞지 않는 취소는 받지 않는다") {
            val requested = open.applyTrade(Quantity(3), later).requestCancel(later)

            shouldThrow<IllegalArgumentException> { requested.applyCancelled(Quantity(6), Quantity(3), later) }
            shouldThrow<IllegalArgumentException> { requested.applyCancelled(Quantity(8), Quantity(2), later) }
            shouldThrow<IllegalArgumentException> { requested.applyCancelled(Quantity.ZERO, Quantity(10), later) }
            shouldThrow<IllegalStateException> { open.applyCancelled(Quantity(10), Quantity.ZERO, later) }
            shouldThrow<IllegalStateException> {
                open
                    .requestCancel(later)
                    .applyCancelled(Quantity(7), Quantity(3), later)
                    .applyCancelled(Quantity(7), Quantity(3), later)
            }
        }

        test("CANCELLED 뒤에는 체결도 취소도 받지 않는다") {
            val cancelled = open.requestCancel(later).applyCancelled(Quantity(10), Quantity.ZERO, later)

            cancelled.status shouldBe OrderStatus.CANCELLED
            shouldThrow<IllegalStateException> { cancelled.applyTrade(Quantity(1), later) }
            shouldThrow<IllegalStateException> { cancelled.applyCancelled(Quantity(10), Quantity.ZERO, later) }
        }

        test("어느 전이에서도 filled + cancelled + remaining = quantity 다") {
            listOf(
                open,
                open.applyTrade(Quantity(4), later),
                open.requestCancel(later).applyCancelled(Quantity(7), Quantity(3), later),
                open.requestCancel(later).applyCancelled(Quantity(7), Quantity(3), later).applyTrade(Quantity(3), later),
            ).forEach { order ->
                order.filledQuantity + order.cancelledQuantity + order.remainingQuantity() shouldBe order.quantity
            }
        }

        test("상태는 수량과 어긋날 수 없다") {
            shouldThrow<IllegalArgumentException> { open.copy(status = OrderStatus.FILLED) }
            shouldThrow<IllegalArgumentException> { open.copy(status = OrderStatus.CANCELLED) }
            shouldThrow<IllegalArgumentException> { open.copy(filledQuantity = Quantity(1)) }
            shouldThrow<IllegalArgumentException> { open.copy(status = OrderStatus.PARTIALLY_FILLED) }
            shouldThrow<IllegalArgumentException> { open.copy(filledQuantity = Quantity(6), cancelledQuantity = Quantity(5)) }
            shouldThrow<IllegalArgumentException> { open.copy(status = OrderStatus.REJECTED) }
            shouldThrow<IllegalArgumentException> { open.copy(rejectReason = HoldRejectReason.INSUFFICIENT_CASH) }
            shouldThrow<IllegalArgumentException> { open.copy(updatedAt = now.minusSeconds(1)) }
        }

        test("같은 멱등 키의 요청이 같은 주문인지 본문으로 견준다") {
            pending.hasSameRequest(Symbol("TRDA"), Side.BUY, OrderType.LIMIT, Price(12_340), Quantity(10)) shouldBe true
            pending.hasSameRequest(Symbol("TRDA"), Side.SELL, OrderType.LIMIT, Price(12_340), Quantity(10)) shouldBe false
            pending.hasSameRequest(Symbol("TRDA"), Side.BUY, OrderType.LIMIT, Price(12_350), Quantity(10)) shouldBe false
            pending.hasSameRequest(Symbol("TRDA"), Side.BUY, OrderType.LIMIT, Price(12_340), Quantity(11)) shouldBe false
            pending.hasSameRequest(Symbol("TRDB"), Side.BUY, OrderType.LIMIT, Price(12_340), Quantity(10)) shouldBe false
        }

        test("멱등 키는 비어 있지 않고 64자 이하다") {
            shouldThrow<IllegalArgumentException> { IdempotencyKey(" ") }
            shouldThrow<IllegalArgumentException> { IdempotencyKey("k".repeat(65)) }
            IdempotencyKey("k".repeat(64)).value.length shouldBe 64
        }
    })
