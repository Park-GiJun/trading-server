package com.gijun.trading.account.domain.account.model

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.account.domain.account.enums.AccountEventType
import com.gijun.trading.account.domain.account.vo.AccountEventSeq
import com.gijun.trading.account.domain.account.vo.CashDelta
import com.gijun.trading.account.domain.account.vo.QuantityDelta
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.TradeId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class AccountEventModelTest :
    FunSpec({
        val user = AccountFixtures.USER
        val symbol = AccountFixtures.SYMBOL
        val now = AccountFixtures.NOW
        val seq = AccountEventSeq.FIRST
        val tradeId = TradeId.of(symbol, EngineSequence(7))

        test("현금 시드 줄은 현금만 늘고 ref_id 는 userId 다") {
            val event = AccountEventModel.grantCash(user, seq, Amount(10_000_000), now)

            event.eventType shouldBe AccountEventType.GRANT
            event.cashDelta shouldBe CashDelta(10_000_000)
            event.symbol shouldBe null
            event.quantityDelta shouldBe QuantityDelta.ZERO
            event.refId shouldBe user.value
        }

        test("주식 시드 줄은 수량만 늘고 ref_id 는 symbol 이다") {
            val event = AccountEventModel.grantHolding(user, seq, symbol, Quantity(100), now)

            event.eventType shouldBe AccountEventType.GRANT
            event.cashDelta shouldBe CashDelta.ZERO
            event.symbol shouldBe symbol
            event.quantityDelta shouldBe QuantityDelta(100)
            event.refId shouldBe "TRDA"
        }

        test("묶기와 해제는 총량이 바뀌지 않아 델타가 0 이고 ref_id 는 orderId 다") {
            val hold = AccountEventModel.hold(user, seq, AccountFixtures.ORDER, symbol, now)
            val release = AccountEventModel.release(user, seq.next(), AccountFixtures.ORDER, symbol, now)

            hold.eventType shouldBe AccountEventType.HOLD
            release.eventType shouldBe AccountEventType.RELEASE
            listOf(hold, release).forEach { event ->
                event.cashDelta shouldBe CashDelta.ZERO
                event.quantityDelta shouldBe QuantityDelta.ZERO
                event.symbol shouldBe symbol
                event.refId shouldBe AccountFixtures.ORDER.value
            }
        }

        test("매수 정산 줄은 체결 대금만큼 현금이 줄고 수량이 는다") {
            val event = AccountEventModel.buy(user, seq, tradeId, symbol, Price(12_300), Quantity(4), now)

            event.eventType shouldBe AccountEventType.BUY
            event.cashDelta shouldBe CashDelta(-49_200)
            event.quantityDelta shouldBe QuantityDelta(4)
            event.refId shouldBe "TRDA-7"
        }

        test("매도 정산 줄은 체결 대금만큼 현금이 늘고 수량이 준다") {
            val event = AccountEventModel.sell(user, seq, tradeId, symbol, Price(12_300), Quantity(4), now)

            event.eventType shouldBe AccountEventType.SELL
            event.cashDelta shouldBe CashDelta(49_200)
            event.quantityDelta shouldBe QuantityDelta(-4)
            event.refId shouldBe "TRDA-7"
        }

        test("한 체결의 매수 줄과 매도 줄을 더하면 델타가 0 이다") {
            val buy = AccountEventModel.buy(user, seq, tradeId, symbol, Price(12_300), Quantity(4), now)
            val sell = AccountEventModel.sell(AccountFixtures.OTHER_USER, seq, tradeId, symbol, Price(12_300), Quantity(4), now)

            buy.cashDelta + sell.cashDelta shouldBe CashDelta.ZERO
            buy.quantityDelta + sell.quantityDelta shouldBe QuantityDelta.ZERO
        }

        test("종류와 맞지 않는 델타로는 만들 수 없다") {
            val grant = AccountEventModel.grantCash(user, seq, Amount(1), now)

            shouldThrow<IllegalArgumentException> { grant.copy(cashDelta = CashDelta.ZERO) }
            shouldThrow<IllegalArgumentException> { grant.copy(quantityDelta = QuantityDelta(1)) }
            shouldThrow<IllegalArgumentException> { grant.copy(eventType = AccountEventType.HOLD) }
            shouldThrow<IllegalArgumentException> { grant.copy(eventType = AccountEventType.BUY, symbol = symbol) }
            shouldThrow<IllegalArgumentException> { grant.copy(refId = " ") }
            shouldThrow<IllegalArgumentException> { grant.copy(refId = "r".repeat(65)) }
            shouldThrow<IllegalArgumentException> { AccountEventModel.grantCash(user, seq, Amount.ZERO, now) }
            shouldThrow<IllegalArgumentException> { AccountEventModel.grantHolding(user, seq, symbol, Quantity.ZERO, now) }
        }

        test("원장 seq 는 1부터다") {
            shouldThrow<IllegalArgumentException> { AccountEventSeq(0) }
            AccountEventSeq.FIRST.next() shouldBe AccountEventSeq(2)
        }
    })
