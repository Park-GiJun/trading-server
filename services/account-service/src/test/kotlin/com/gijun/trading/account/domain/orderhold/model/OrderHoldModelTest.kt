package com.gijun.trading.account.domain.orderhold.model

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.account.domain.orderhold.enums.OrderHoldStatus
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class OrderHoldModelTest :
    FunSpec({
        val buy = AccountFixtures.hold(side = Side.BUY, limitPrice = 12_340, quantity = 10)
        val sell = AccountFixtures.hold(side = Side.SELL, limitPrice = 12_340, quantity = 10)

        test("매수 묶기는 지정가 x 수량을 묶고 HELD 다") {
            buy.status shouldBe OrderHoldStatus.HELD
            buy.heldQuantity shouldBe Quantity(10)
            buy.remainingQuantity shouldBe Quantity(10)
            buy.cancelledQuantity shouldBe Quantity.ZERO
            buy.heldAmount shouldBe Amount(123_400)
            buy.filledQuantity() shouldBe Quantity.ZERO
        }

        test("매도 묶기는 주식을 묶으므로 묶인 대금이 0 이다") {
            sell.status shouldBe OrderHoldStatus.HELD
            sell.heldAmount shouldBe Amount.ZERO
            sell.remainingQuantity shouldBe Quantity(10)
        }

        test("일부 체결하면 남은 수량과 묶인 대금이 줄고 HELD 에 머문다") {
            val partial = buy.applyTrade(Quantity(4))

            partial.status shouldBe OrderHoldStatus.HELD
            partial.remainingQuantity shouldBe Quantity(6)
            partial.heldAmount shouldBe Amount(74_040)
            partial.filledQuantity() shouldBe Quantity(4)
        }

        test("전부 체결하면 SETTLED 다") {
            val settled = buy.applyTrade(Quantity(4)).applyTrade(Quantity(6))

            settled.status shouldBe OrderHoldStatus.SETTLED
            settled.remainingQuantity shouldBe Quantity.ZERO
            settled.heldAmount shouldBe Amount.ZERO
            settled.filledQuantity() shouldBe Quantity(10)
        }

        test("남은 수량을 취소하면 RELEASED 다") {
            val released = buy.applyTrade(Quantity(3)).applyCancel(Quantity(7))

            released.status shouldBe OrderHoldStatus.RELEASED
            released.cancelledQuantity shouldBe Quantity(7)
            released.filledQuantity() shouldBe Quantity(3)
            released.heldAmount shouldBe Amount.ZERO
        }

        test("취소가 마지막 체결보다 먼저 오면 남은 수량이 0 이 될 때까지 HELD 에 머문다") {
            val cancelFirst = buy.applyCancel(Quantity(7))

            cancelFirst.status shouldBe OrderHoldStatus.HELD
            cancelFirst.remainingQuantity shouldBe Quantity(3)
            cancelFirst.heldAmount shouldBe Amount(37_020)

            cancelFirst.applyTrade(Quantity(3)).status shouldBe OrderHoldStatus.RELEASED
        }

        test("체결과 취소를 어느 순서로 반영해도 끝 값이 같다") {
            listOf(buy, sell).forEach { hold ->
                hold.applyTrade(Quantity(3)).applyCancel(Quantity(7)) shouldBe hold.applyCancel(Quantity(7)).applyTrade(Quantity(3))
            }
        }

        test("해제 금액은 매수가 지정가 x 취소 수량이고 매도는 0 이다") {
            buy.releasedAmount(Quantity(7)) shouldBe Amount(86_380)
            sell.releasedAmount(Quantity(7)) shouldBe Amount.ZERO
        }

        test("남은 수량보다 많이 체결하거나 취소할 수 없다") {
            shouldThrow<IllegalArgumentException> { buy.applyTrade(Quantity(11)) }
            shouldThrow<IllegalArgumentException> { buy.applyCancel(Quantity(11)) }
            shouldThrow<IllegalArgumentException> { buy.applyTrade(Quantity.ZERO) }
            shouldThrow<IllegalArgumentException> { buy.applyCancel(Quantity.ZERO) }
            shouldThrow<IllegalArgumentException> { buy.applyTrade(Quantity(10)).applyTrade(Quantity(1)) }
        }

        test("상태와 묶인 대금은 수량과 어긋날 수 없다") {
            shouldThrow<IllegalArgumentException> { buy.copy(status = OrderHoldStatus.SETTLED) }
            shouldThrow<IllegalArgumentException> { buy.copy(heldAmount = Amount(123_399)) }
            shouldThrow<IllegalArgumentException> { sell.copy(heldAmount = Amount(1)) }
            shouldThrow<IllegalArgumentException> { buy.copy(cancelledQuantity = Quantity(1)) }
            shouldThrow<IllegalArgumentException> { AccountFixtures.hold(quantity = 0) }
        }
    })
