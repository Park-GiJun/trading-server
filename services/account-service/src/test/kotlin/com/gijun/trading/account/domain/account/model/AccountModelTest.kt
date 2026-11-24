package com.gijun.trading.account.domain.account.model

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class AccountModelTest :
    FunSpec({
        val account = AccountFixtures.account(available = 1_000_000)

        test("개설한 계좌는 시드 현금이 전부 주문 가능 현금이고 version 은 0 이다") {
            val opened = AccountModel.open(AccountFixtures.USER, Amount(10_000_000), AccountFixtures.NOW)

            opened.availableCash shouldBe Amount(10_000_000)
            opened.reservedCash shouldBe Amount.ZERO
            opened.openedAt shouldBe AccountFixtures.NOW
            opened.version shouldBe 0
        }

        test("묶으면 주문 가능 현금이 묶인 현금으로 옮겨 가고 합은 그대로다") {
            val reserved = account.reserve(Amount(123_400))

            reserved.availableCash shouldBe Amount(876_600)
            reserved.reservedCash shouldBe Amount(123_400)
            reserved.totalCash() shouldBe account.totalCash()
        }

        test("주문 가능 현금만큼은 묶을 수 있고 1원이라도 넘으면 묶을 수 없다") {
            account.canReserve(Amount(1_000_000)) shouldBe true
            account.canReserve(Amount(1_000_001)) shouldBe false
            shouldThrow<IllegalArgumentException> { account.reserve(Amount(1_000_001)) }
        }

        test("풀면 묶인 현금이 주문 가능 현금으로 돌아온다") {
            val released = account.reserve(Amount(123_400)).release(Amount(86_380))

            released.availableCash shouldBe Amount(962_980)
            released.reservedCash shouldBe Amount(37_020)
            shouldThrow<IllegalArgumentException> { released.release(Amount(37_021)) }
        }

        test("매수 정산은 지정가로 묶은 만큼 풀고 체결가와의 차액을 돌려준다") {
            val held = account.reserve(Price(12_340) * Quantity(10))

            val settled = held.settleBuy(limitPrice = Price(12_340), tradePrice = Price(12_300), quantity = Quantity(4))

            settled.reservedCash shouldBe Amount(74_040)
            settled.availableCash shouldBe Amount(876_600 + 160)
            settled.totalCash() shouldBe Amount(1_000_000 - 49_200)
        }

        test("지정가와 체결가가 같으면 돌려줄 차액이 없다") {
            val held = account.reserve(Amount(123_400))

            val settled = held.settleBuy(limitPrice = Price(12_340), tradePrice = Price(12_340), quantity = Quantity(10))

            settled.availableCash shouldBe held.availableCash
            settled.reservedCash shouldBe Amount.ZERO
        }

        test("매수 체결가가 지정가보다 높거나 묶인 현금보다 많이 정산하면 거부한다") {
            val held = account.reserve(Amount(123_400))

            shouldThrow<IllegalArgumentException> { held.settleBuy(Price(12_340), Price(12_350), Quantity(1)) }
            shouldThrow<IllegalArgumentException> { held.settleBuy(Price(12_340), Price(12_340), Quantity(11)) }
            shouldThrow<IllegalArgumentException> { held.settleBuy(Price(12_340), Price(12_340), Quantity.ZERO) }
        }

        test("매도 정산은 체결 대금을 주문 가능 현금에 더한다") {
            val settled = account.settleSell(tradePrice = Price(12_300), quantity = Quantity(4))

            settled.availableCash shouldBe Amount(1_049_200)
            settled.reservedCash shouldBe Amount.ZERO
        }

        test("한 체결의 매수 정산과 매도 정산을 더하면 현금 총량이 그대로다") {
            val buyer = AccountFixtures.account(available = 1_000_000).reserve(Amount(123_400))
            val seller = AccountFixtures.account(userId = AccountFixtures.OTHER_USER, available = 500_000)

            val buyerAfter = buyer.settleBuy(Price(12_340), Price(12_300), Quantity(10))
            val sellerAfter = seller.settleSell(Price(12_300), Quantity(10))

            buyerAfter.totalCash() + sellerAfter.totalCash() shouldBe buyer.totalCash() + seller.totalCash()
        }

        test("체결과 취소를 어느 순서로 반영해도 계좌의 끝 값이 같다") {
            val held = account.reserve(Price(12_340) * Quantity(10))
            val cancelAmount = Price(12_340) * Quantity(7)

            val tradeFirst = held.settleBuy(Price(12_340), Price(12_300), Quantity(3)).release(cancelAmount)
            val cancelFirst = held.release(cancelAmount).settleBuy(Price(12_340), Price(12_300), Quantity(3))

            tradeFirst shouldBe cancelFirst
            tradeFirst.reservedCash shouldBe Amount.ZERO
        }

        test("version 은 음수일 수 없다") {
            shouldThrow<IllegalArgumentException> { account.copy(version = -1) }
        }
    })
