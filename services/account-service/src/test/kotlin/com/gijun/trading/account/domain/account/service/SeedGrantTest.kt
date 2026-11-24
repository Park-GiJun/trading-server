package com.gijun.trading.account.domain.account.service

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.account.domain.account.enums.AccountEventType
import com.gijun.trading.account.domain.account.vo.CashDelta
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class SeedGrantTest :
    FunSpec({
        val user = AccountFixtures.USER
        val now = AccountFixtures.NOW
        val cash = Amount(10_000_000)
        val perListing = Quantity(100)
        val listings =
            listOf(
                AccountFixtures.listingCopy(symbol = "WHAL", referencePrice = 2_340),
                AccountFixtures.listingCopy(symbol = "DKBI", referencePrice = 312_000),
            )

        test("현금 시드는 전부 주문 가능 현금이 된다") {
            val result = SeedGrant.grant(user, cash, perListing, listings, now)

            result.account.userId shouldBe user
            result.account.availableCash shouldBe cash
            result.account.reservedCash shouldBe Amount.ZERO
            result.account.openedAt shouldBe now
        }

        test("상장 종목마다 시작 주식을 주고 원가는 기준가 x 수량이다") {
            val result = SeedGrant.grant(user, cash, perListing, listings, now)

            result.holdings.map { it.symbol.value } shouldContainExactly listOf("DKBI", "WHAL")
            result.holdings.forEach { holding ->
                holding.userId shouldBe user
                holding.availableQuantity shouldBe perListing
                holding.reservedQuantity shouldBe Quantity.ZERO
            }
            result.holdings.map { it.costBasis } shouldContainExactly listOf(Amount(31_200_000), Amount(234_000))
            result.holdings.map { it.averagePrice() } shouldContainExactly listOf(Price(312_000), Price(2_340))
        }

        test("원장은 현금 한 줄 다음에 종목마다 한 줄이고 seq 가 1부터 이어진다") {
            val result = SeedGrant.grant(user, cash, perListing, listings, now)

            result.events.map { it.seq.value } shouldContainExactly listOf(1L, 2L, 3L)
            result.events.map { it.eventType }.distinct() shouldContainExactly listOf(AccountEventType.GRANT)
            result.events.map { it.refId } shouldContainExactly listOf(user.value, "DKBI", "WHAL")
            result.events.map { it.occurredAt }.distinct() shouldContainExactly listOf(now)
        }

        test("원장의 델타 합이 계좌와 보유 종목의 총량과 같다") {
            val result = SeedGrant.grant(user, cash, perListing, listings, now)

            result.events
                .map { it.cashDelta }
                .reduce(CashDelta::plus)
                .value shouldBe result.account.totalCash().value
            result.holdings.forEach { holding ->
                result.events
                    .filter { it.symbol == holding.symbol }
                    .sumOf { it.quantityDelta.value } shouldBe holding.totalQuantity().value
            }
        }

        test("상장 종목이 없으면 현금만 받는다") {
            val result = SeedGrant.grant(user, cash, perListing, emptyList(), now)

            result.holdings shouldBe emptyList()
            result.events.size shouldBe 1
            result.events.single().refId shouldBe user.value
        }

        test("현금 시드가 0 이면 현금 줄이 없고 종목 줄이 seq 1 부터다") {
            val result = SeedGrant.grant(user, Amount.ZERO, perListing, listings, now)

            result.account.availableCash shouldBe Amount.ZERO
            result.events.map { it.seq.value } shouldContainExactly listOf(1L, 2L)
            result.events.map { it.refId } shouldContainExactly listOf("DKBI", "WHAL")
        }

        test("종목당 수량이 0 이면 보유 종목도 종목 줄도 없다") {
            val result = SeedGrant.grant(user, cash, Quantity.ZERO, listings, now)

            result.holdings shouldBe emptyList()
            result.events.size shouldBe 1
        }

        test("같은 입력이면 종목 사본의 순서와 상관없이 결과가 같다") {
            SeedGrant.grant(user, cash, perListing, listings, now) shouldBe
                SeedGrant.grant(user, cash, perListing, listings.reversed(), now)
        }

        test("종목 사본이 겹치면 거부한다") {
            shouldThrow<IllegalArgumentException> { SeedGrant.grant(user, cash, perListing, listings + listings.first(), now) }
        }

        test("원가가 Long 을 넘으면 지급하지 않는다") {
            shouldThrow<ArithmeticException> {
                SeedGrant.grant(user, cash, Quantity(Long.MAX_VALUE), listings, now)
            }
        }
    })
