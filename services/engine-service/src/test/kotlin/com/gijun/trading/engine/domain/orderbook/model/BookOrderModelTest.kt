package com.gijun.trading.engine.domain.orderbook.model

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.engine.domain.EngineFixtures
import com.gijun.trading.engine.domain.orderbook.enums.BookOrderStatus
import com.gijun.trading.engine.domain.symbolsequence.model.SymbolSequenceModel
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class BookOrderModelTest :
    FunSpec({
        val order = EngineFixtures.buy(number = 1, price = 12_340, quantity = 10)

        test("도착한 주문은 OPEN 이고 남은 수량이 주문 수량과 같다") {
            order.status shouldBe BookOrderStatus.OPEN
            order.remainingQuantity shouldBe Quantity(10)
            order.cancelledQuantity shouldBe Quantity.ZERO
            order.filledQuantity() shouldBe Quantity.ZERO
            order.sequence shouldBe EngineSequence(1)
        }

        test("일부 체결하면 OPEN 에 머물고 전부 체결하면 FILLED 다") {
            val partial = order.fill(Quantity(4))

            partial.status shouldBe BookOrderStatus.OPEN
            partial.remainingQuantity shouldBe Quantity(6)
            partial.filledQuantity() shouldBe Quantity(4)

            val filled = partial.fill(Quantity(6))

            filled.status shouldBe BookOrderStatus.FILLED
            filled.remainingQuantity shouldBe Quantity.ZERO
            filled.filledQuantity() shouldBe Quantity(10)
        }

        test("취소하면 남은 수량 전부가 취소 수량이 되고 체결 수량은 그대로다") {
            val cancelled = order.fill(Quantity(3)).cancel()

            cancelled.status shouldBe BookOrderStatus.CANCELLED
            cancelled.remainingQuantity shouldBe Quantity.ZERO
            cancelled.cancelledQuantity shouldBe Quantity(7)
            cancelled.filledQuantity() shouldBe Quantity(3)
        }

        test("도착하자마자 취소하면 주문 수량 전부가 취소 수량이다") {
            val cancelled = order.cancel()

            cancelled.status shouldBe BookOrderStatus.CANCELLED
            cancelled.cancelledQuantity shouldBe order.quantity
            cancelled.filledQuantity() shouldBe Quantity.ZERO
        }

        test("어느 전이에서도 filled + cancelled + remaining = quantity 다") {
            listOf(order, order.fill(Quantity(4)), order.fill(Quantity(10)), order.fill(Quantity(3)).cancel(), order.cancel()).forEach {
                it.filledQuantity() + it.cancelledQuantity + it.remainingQuantity shouldBe it.quantity
            }
        }

        test("끝난 주문은 체결도 취소도 할 수 없다") {
            shouldThrow<IllegalStateException> { order.fill(Quantity(10)).fill(Quantity(1)) }
            shouldThrow<IllegalStateException> { order.fill(Quantity(10)).cancel() }
            shouldThrow<IllegalStateException> { order.cancel().cancel() }
            shouldThrow<IllegalStateException> { order.cancel().fill(Quantity(1)) }
        }

        test("남은 수량보다 많이 체결할 수 없다") {
            shouldThrow<IllegalArgumentException> { order.fill(Quantity(11)) }
            shouldThrow<IllegalArgumentException> { order.fill(Quantity.ZERO) }
        }

        test("상태는 수량과 어긋날 수 없다") {
            shouldThrow<IllegalArgumentException> { order.copy(status = BookOrderStatus.FILLED) }
            shouldThrow<IllegalArgumentException> { order.copy(remainingQuantity = Quantity.ZERO) }
            shouldThrow<IllegalArgumentException> { order.copy(remainingQuantity = Quantity(5), cancelledQuantity = Quantity(5)) }
            shouldThrow<IllegalArgumentException> { order.copy(remainingQuantity = Quantity(11)) }
            shouldThrow<IllegalArgumentException> { EngineFixtures.buy(number = 1, price = 12_340, quantity = 0) }
        }

        test("매수는 자기 가격 이하의 매도와, 매도는 자기 가격 이상의 매수와 맞는다") {
            val buy = EngineFixtures.buy(number = 3, price = 12_340, quantity = 1)
            val sell = EngineFixtures.sell(number = 4, price = 12_340, quantity = 1)

            buy.crosses(EngineFixtures.sell(number = 1, price = 12_340, quantity = 1)) shouldBe true
            buy.crosses(EngineFixtures.sell(number = 1, price = 12_330, quantity = 1)) shouldBe true
            buy.crosses(EngineFixtures.sell(number = 1, price = 12_350, quantity = 1)) shouldBe false
            buy.crosses(EngineFixtures.buy(number = 1, price = 12_340, quantity = 1)) shouldBe false
            sell.crosses(EngineFixtures.buy(number = 1, price = 12_340, quantity = 1)) shouldBe true
            sell.crosses(EngineFixtures.buy(number = 1, price = 12_350, quantity = 1)) shouldBe true
            sell.crosses(EngineFixtures.buy(number = 1, price = 12_330, quantity = 1)) shouldBe false
        }

        test("종목의 첫 시퀀스는 1 이고 그 뒤로는 마지막 값의 다음이다") {
            SymbolSequenceModel.nextOf(null) shouldBe EngineSequence.FIRST

            val started = SymbolSequenceModel.started(EngineFixtures.SYMBOL, EngineSequence(3))

            SymbolSequenceModel.nextOf(started) shouldBe EngineSequence(4)
            started.advanceTo(EngineSequence(8)).nextSequence() shouldBe EngineSequence(9)
        }

        test("시퀀스는 뒤로 가거나 제자리에 머물 수 없다") {
            val started = SymbolSequenceModel.started(EngineFixtures.SYMBOL, EngineSequence(3))

            shouldThrow<IllegalArgumentException> { started.advanceTo(EngineSequence(3)) }
            shouldThrow<IllegalArgumentException> { started.advanceTo(EngineSequence(2)) }
        }
    })
