package com.gijun.trading.account.domain.holding.model

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class HoldingModelTest :
    FunSpec({
        val holding = AccountFixtures.holding(available = 100, costBasis = 1_234_000)

        test("시작 주식의 원가는 기준가 x 수량이다") {
            val granted = HoldingModel.granted(AccountFixtures.USER, AccountFixtures.SYMBOL, Quantity(100), Price(12_340))

            granted shouldBe holding
            shouldThrow<IllegalArgumentException> {
                HoldingModel.granted(AccountFixtures.USER, AccountFixtures.SYMBOL, Quantity.ZERO, Price(12_340))
            }
        }

        test("평균 단가는 원가를 수량 합으로 나눠 내린 값이고 수량이 없으면 없다") {
            holding.averagePrice() shouldBe Price(12_340)
            AccountFixtures.holding(available = 3, reserved = 0, costBasis = 100).averagePrice() shouldBe Price(33)
            AccountFixtures.holding(available = 2, reserved = 1, costBasis = 100).averagePrice() shouldBe Price(33)
            HoldingModel.empty(AccountFixtures.USER, AccountFixtures.SYMBOL).averagePrice() shouldBe null
        }

        test("수량 합이 0 이면 원가도 0 이어야 한다") {
            shouldThrow<IllegalArgumentException> { AccountFixtures.holding(available = 0, reserved = 0, costBasis = 1) }
        }

        test("묶으면 주문 가능 수량이 묶인 수량으로 옮겨 가고 원가는 그대로다") {
            val reserved = holding.reserve(Quantity(30))

            reserved.availableQuantity shouldBe Quantity(70)
            reserved.reservedQuantity shouldBe Quantity(30)
            reserved.costBasis shouldBe holding.costBasis
            reserved.totalQuantity() shouldBe holding.totalQuantity()
        }

        test("주문 가능 수량을 넘겨 묶을 수 없다") {
            holding.canReserve(Quantity(100)) shouldBe true
            holding.canReserve(Quantity(101)) shouldBe false
            shouldThrow<IllegalArgumentException> { holding.reserve(Quantity(101)) }
        }

        test("풀면 묶인 수량이 주문 가능 수량으로 돌아온다") {
            val released = holding.reserve(Quantity(30)).release(Quantity(20))

            released.availableQuantity shouldBe Quantity(90)
            released.reservedQuantity shouldBe Quantity(10)
            shouldThrow<IllegalArgumentException> { released.release(Quantity(11)) }
        }

        test("매수 체결은 주문 가능 수량과 원가를 체결가로 더한다") {
            val bought = holding.addBought(Quantity(10), Price(12_300))

            bought.availableQuantity shouldBe Quantity(110)
            bought.costBasis shouldBe Amount(1_357_000)
            bought.averagePrice() shouldBe Price(12_336)
        }

        test("보유가 없던 종목을 사면 원가가 체결 대금이다") {
            val bought = HoldingModel.empty(AccountFixtures.USER, AccountFixtures.SYMBOL).addBought(Quantity(3), Price(12_300))

            bought.totalQuantity() shouldBe Quantity(3)
            bought.costBasis shouldBe Amount(36_900)
        }

        test("매도 체결은 묶인 수량을 줄이고 원가를 수량 비례로 내려서 뺀다") {
            val reserved = AccountFixtures.holding(available = 0, reserved = 3, costBasis = 100)

            reserved.removedCost(Quantity(1)) shouldBe Amount(33)

            val sold = reserved.removeSold(Quantity(1))

            sold.reservedQuantity shouldBe Quantity(2)
            sold.costBasis shouldBe Amount(67)
        }

        test("나눠 팔아도 다 팔면 원가는 정확히 0 이다") {
            val reserved = AccountFixtures.holding(available = 0, reserved = 3, costBasis = 100)

            val empty = reserved.removeSold(Quantity(1)).removeSold(Quantity(1)).removeSold(Quantity(1))

            empty.totalQuantity() shouldBe Quantity.ZERO
            empty.costBasis shouldBe Amount.ZERO
        }

        test("원가 비례 계산은 Long 곱셈이 넘치는 크기에서도 정확하다") {
            val large = AccountFixtures.holding(available = 0, reserved = 4_000_000_000, costBasis = 4_000_000_000_000_000)

            large.removedCost(Quantity(3_000_000_000)) shouldBe Amount(3_000_000_000_000_000)
        }

        test("묶인 수량보다 많이 팔 수 없다") {
            val reserved = holding.reserve(Quantity(30))

            shouldThrow<IllegalArgumentException> { reserved.removeSold(Quantity(31)) }
            shouldThrow<IllegalArgumentException> { reserved.removeSold(Quantity.ZERO) }
            shouldThrow<IllegalArgumentException> { reserved.removedCost(Quantity(101)) }
        }

        test("체결과 취소를 어느 순서로 반영해도 보유 종목의 끝 값이 같다") {
            val reserved = holding.reserve(Quantity(10))

            val tradeFirst = reserved.removeSold(Quantity(3)).release(Quantity(7))
            val cancelFirst = reserved.release(Quantity(7)).removeSold(Quantity(3))

            tradeFirst shouldBe cancelFirst
            tradeFirst.reservedQuantity shouldBe Quantity.ZERO
            tradeFirst.availableQuantity shouldBe Quantity(97)
        }
    })
