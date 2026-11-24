package com.gijun.trading.stock.domain.candle.model

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class CandleModelTest :
    FunSpec({
        val symbol = Symbol("WHAL")
        val bucket = Instant.parse("2026-11-22T03:07:00Z")
        val opened = CandleModel.opened(symbol, Price(2_340), Quantity(10), bucket.plusMillis(12_345))

        test("분의 첫 체결로 생긴 캔들은 시가 · 고가 · 저가 · 종가가 모두 체결가이고 분의 시작에 놓인다") {
            opened.bucketStart shouldBe bucket
            opened.open shouldBe Price(2_340)
            opened.high shouldBe Price(2_340)
            opened.low shouldBe Price(2_340)
            opened.close shouldBe Price(2_340)
            opened.volume shouldBe Quantity(10)
        }

        test("같은 분의 체결은 종가를 바꾸고 고가 · 저가 · 거래량을 쌓으며 시가는 그대로다") {
            val candle =
                opened
                    .add(Price(2_360), Quantity(3), bucket.plusSeconds(20))
                    .add(Price(2_320), Quantity(2), bucket.plusSeconds(40))
                    .add(Price(2_345), Quantity(1), bucket.plusSeconds(59))

            candle.open shouldBe Price(2_340)
            candle.high shouldBe Price(2_360)
            candle.low shouldBe Price(2_320)
            candle.close shouldBe Price(2_345)
            candle.volume shouldBe Quantity(16)
            candle.bucketStart shouldBe bucket
        }

        test("분의 경계는 59.999초까지 같은 캔들이고 다음 분은 다른 캔들이다") {
            opened.covers(bucket) shouldBe true
            opened.covers(bucket.plusMillis(59_999)) shouldBe true
            opened.covers(bucket.plusSeconds(60)) shouldBe false
            opened.covers(bucket.minusMillis(1)) shouldBe false
            CandleModel.bucketStartOf(bucket.plusSeconds(60)) shouldBe bucket.plusSeconds(60)
        }

        test("다른 분의 체결이나 수량이 0 인 체결은 더하지 않는다") {
            shouldThrow<IllegalArgumentException> { opened.add(Price(2_340), Quantity(1), bucket.plusSeconds(60)) }
            shouldThrow<IllegalArgumentException> { opened.add(Price(2_340), Quantity.ZERO, bucket) }
        }

        test("분의 시작이 아닌 bucketStart 나 범위를 벗어난 값으로는 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { opened.copy(bucketStart = bucket.plusSeconds(1)) }
            shouldThrow<IllegalArgumentException> { opened.copy(low = Price(2_345)) }
            shouldThrow<IllegalArgumentException> { opened.copy(high = Price(2_335)) }
            shouldThrow<IllegalArgumentException> { opened.copy(close = Price(2_345)) }
            shouldThrow<IllegalArgumentException> { opened.copy(volume = Quantity.ZERO) }
        }
    })
