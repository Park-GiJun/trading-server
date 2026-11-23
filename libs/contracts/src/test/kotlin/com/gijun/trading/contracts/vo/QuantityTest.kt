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

internal data class QuantityHolder(
    val quantity: Quantity,
)

class QuantityTest :
    FunSpec({
        test("0 이상의 주 단위 수량은 만들 수 있다") {
            checkAll(Arb.long(min = 0L)) { value -> Quantity(value).value shouldBe value }
        }

        test("음수 수량은 만들 수 없다") {
            checkAll(Arb.long(max = -1L)) { value -> shouldThrow<IllegalArgumentException> { Quantity(value) } }
        }

        test("0 인지 양수인지 본다") {
            Quantity.ZERO.isZero() shouldBe true
            Quantity.ZERO.isPositive() shouldBe false
            Quantity(1).isZero() shouldBe false
            Quantity(1).isPositive() shouldBe true
        }

        test("더하고 뺀다") {
            Quantity(7) + Quantity(3) shouldBe Quantity(10)
            Quantity(10) - Quantity(3) shouldBe Quantity(7)
            Quantity(10) - Quantity(10) shouldBe Quantity.ZERO
        }

        test("빼서 음수가 되면 만들지 않는다") {
            shouldThrow<IllegalArgumentException> { Quantity(3) - Quantity(4) }
        }

        test("더해서 Long 을 넘으면 만들지 않는다") {
            shouldThrow<ArithmeticException> { Quantity(Long.MAX_VALUE) + Quantity(1) }
        }

        test("수량은 값으로 비교한다") {
            (Quantity(1) < Quantity(2)) shouldBe true
            (Quantity(2) >= Quantity(2)) shouldBe true
        }

        test("JSON 에서는 정수다") {
            val json = ContractJson.write(QuantityHolder(Quantity(10)))

            json shouldBe """{"quantity":10}"""
            ContractJson.mapper.readValue<QuantityHolder>(json) shouldBe QuantityHolder(Quantity(10))
            ContractJson.mapper.readValue<QuantityHolder>("""{"quantity":0}""") shouldBe QuantityHolder(Quantity.ZERO)
        }

        test("음수 · null 은 JSON 에서 읽지 못한다") {
            listOf("""{"quantity":-1}""", """{"quantity":null}""", "{}").forEach { json ->
                shouldThrowAny { ContractJson.mapper.readValue<QuantityHolder>(json) }
            }
        }
    })
