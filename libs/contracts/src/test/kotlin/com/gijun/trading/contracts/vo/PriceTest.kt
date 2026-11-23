package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import tools.jackson.module.kotlin.readValue

internal data class PriceHolder(
    val price: Price,
)

class PriceTest :
    FunSpec({
        test("0보다 큰 원 단위 가격은 만들 수 있다") {
            checkAll(Arb.long(min = 1L)) { value -> Price(value).value shouldBe value }
        }

        test("0 과 음수는 가격이 아니다") {
            checkAll(Arb.long(max = 0L)) { value -> shouldThrow<IllegalArgumentException> { Price(value) } }
        }

        test("가격대의 호가 단위를 안다") {
            Price(1_999).tickSize() shouldBe TickSize(1)
            Price(2_000).tickSize() shouldBe TickSize(5)
            Price(12_340).tickSize() shouldBe TickSize(10)
        }

        test("그 가격대 호가 단위의 배수인지 본다") {
            Price(1_999).isOnTick() shouldBe true
            Price(2_000).isOnTick() shouldBe true
            Price(2_001).isOnTick() shouldBe false
            Price(2_005).isOnTick() shouldBe true
            Price(12_340).isOnTick() shouldBe true
            Price(12_345).isOnTick() shouldBe false
            Price(72_300).isOnTick() shouldBe true
            Price(72_350).isOnTick() shouldBe false
            Price(312_000).isOnTick() shouldBe true
            Price(312_100).isOnTick() shouldBe false
            Price(1_000_000).isOnTick() shouldBe true
            Price(1_000_500).isOnTick() shouldBe false
        }

        test("가격 × 수량은 금액이다") {
            Price(12_340) * Quantity(10) shouldBe Amount(123_400)
            Price(12_340) * Quantity.ZERO shouldBe Amount.ZERO
        }

        test("가격 × 수량이 Long 을 넘으면 만들지 않는다") {
            shouldThrow<ArithmeticException> { Price(Long.MAX_VALUE) * Quantity(2) }
        }

        test("가격은 값으로 비교한다") {
            (Price(100) < Price(200)) shouldBe true
            listOf(Price(300), Price(100), Price(200)).sorted() shouldBe listOf(Price(100), Price(200), Price(300))
        }

        test("JSON 에서는 정수다") {
            val json = ContractJson.write(PriceHolder(Price(12_340)))

            json shouldBe """{"price":12340}"""
            ContractJson.mapper.readValue<PriceHolder>(json) shouldBe PriceHolder(Price(12_340))
        }

        test("0 · 음수 · null 은 JSON 에서 읽지 못한다") {
            listOf("""{"price":0}""", """{"price":-10}""", """{"price":null}""", "{}").forEach { json ->
                shouldThrowAny { ContractJson.mapper.readValue<PriceHolder>(json) }
            }
        }
    })
