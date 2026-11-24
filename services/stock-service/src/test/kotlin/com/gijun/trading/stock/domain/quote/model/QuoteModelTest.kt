package com.gijun.trading.stock.domain.quote.model

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class QuoteModelTest :
    FunSpec({
        val symbol = Symbol("WHAL")
        val seoul = ZoneId.of("Asia/Seoul")
        val morning = Instant.parse("2026-11-22T03:00:00Z")

        fun tradeId(sequence: Long): TradeId = TradeId.of(symbol, EngineSequence(sequence))

        val opened = QuoteModel.opened(symbol, tradeId(5), Price(2_340), Quantity(10), morning, seoul)

        test("첫 체결로 생긴 시세는 시가 · 고가 · 저가 · 현재가가 모두 체결가다") {
            opened.lastPrice shouldBe Price(2_340)
            opened.lastTradeId shouldBe tradeId(5)
            opened.dayOpen shouldBe Price(2_340)
            opened.dayHigh shouldBe Price(2_340)
            opened.dayLow shouldBe Price(2_340)
            opened.dayVolume shouldBe Quantity(10)
            opened.tradingDate shouldBe LocalDate.of(2026, 11, 22)
        }

        test("같은 날의 체결은 현재가를 바꾸고 고가 · 저가 · 거래량을 쌓는다") {
            val up = opened.applyTrade(tradeId(6), Price(2_360), Quantity(3), morning.plusSeconds(1), seoul)
            val down = up.applyTrade(tradeId(7), Price(2_320), Quantity(2), morning.plusSeconds(2), seoul)

            up.lastPrice shouldBe Price(2_360)
            up.dayHigh shouldBe Price(2_360)
            up.dayLow shouldBe Price(2_340)
            down.lastPrice shouldBe Price(2_320)
            down.lastTradeId shouldBe tradeId(7)
            down.dayOpen shouldBe Price(2_340)
            down.dayHigh shouldBe Price(2_360)
            down.dayLow shouldBe Price(2_320)
            down.dayVolume shouldBe Quantity(15)
            down.tradingDate shouldBe opened.tradingDate
        }

        test("마지막 체결보다 오래됐거나 같은 체결은 무시한다") {
            opened.applyTrade(tradeId(5), Price(2_400), Quantity(1), morning, seoul) shouldBe opened
            opened.applyTrade(tradeId(4), Price(2_400), Quantity(1), morning, seoul) shouldBe opened
            opened.isBehind(tradeId(6)) shouldBe true
            opened.isBehind(tradeId(5)) shouldBe false
        }

        test("시퀀스는 문자열이 아니라 숫자로 견준다") {
            val nine = QuoteModel.opened(symbol, tradeId(9), Price(2_340), Quantity(1), morning, seoul)

            nine.applyTrade(tradeId(10), Price(2_345), Quantity(1), morning, seoul).lastTradeId shouldBe tradeId(10)
        }

        test("Asia/Seoul 날짜가 바뀐 뒤의 첫 체결은 당일 값을 새로 시작한다") {
            val beforeMidnight = Instant.parse("2026-11-22T14:59:59Z")
            val afterMidnight = Instant.parse("2026-11-22T15:00:00Z")
            val lateNight = opened.applyTrade(tradeId(6), Price(2_360), Quantity(3), beforeMidnight, seoul)

            lateNight.tradingDate shouldBe LocalDate.of(2026, 11, 22)
            lateNight.dayVolume shouldBe Quantity(13)

            val nextDay = lateNight.applyTrade(tradeId(7), Price(2_350), Quantity(4), afterMidnight, seoul)

            nextDay.tradingDate shouldBe LocalDate.of(2026, 11, 23)
            nextDay.dayOpen shouldBe Price(2_350)
            nextDay.dayHigh shouldBe Price(2_350)
            nextDay.dayLow shouldBe Price(2_350)
            nextDay.dayVolume shouldBe Quantity(4)
            nextDay.lastTradeId shouldBe tradeId(7)
        }

        test("날짜 경계는 넘겨받은 시간대로 정한다") {
            val instant = Instant.parse("2026-11-22T15:00:00Z")

            QuoteModel.tradingDateOf(instant, seoul) shouldBe LocalDate.of(2026, 11, 23)
            QuoteModel.tradingDateOf(instant, ZoneId.of("UTC")) shouldBe LocalDate.of(2026, 11, 22)
        }

        test("다른 종목의 체결이나 수량이 0 인 체결은 받지 않는다") {
            val other = TradeId.of(Symbol("DKBI"), EngineSequence(6))

            shouldThrow<IllegalArgumentException> { opened.applyTrade(other, Price(2_340), Quantity(1), morning, seoul) }
            shouldThrow<IllegalArgumentException> { opened.applyTrade(tradeId(6), Price(2_340), Quantity.ZERO, morning, seoul) }
            shouldThrow<IllegalArgumentException> { QuoteModel.opened(symbol, other, Price(2_340), Quantity(1), morning, seoul) }
        }

        test("시가와 현재가는 저가와 고가 사이여야 한다") {
            shouldThrow<IllegalArgumentException> { opened.copy(dayLow = Price(2_345)) }
            shouldThrow<IllegalArgumentException> { opened.copy(dayHigh = Price(2_335)) }
            shouldThrow<IllegalArgumentException> { opened.copy(lastPrice = Price(2_345)) }
            shouldThrow<IllegalArgumentException> { opened.copy(dayVolume = Quantity.ZERO) }
        }
    })
