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

internal data class AmountHolder(
    val amount: Amount,
)

class AmountTest :
    FunSpec({
        test("0 이상의 원 단위 금액은 만들 수 있다") {
            checkAll(Arb.long(min = 0L)) { value -> Amount(value).value shouldBe value }
        }

        test("음수 금액은 만들 수 없다") {
            checkAll(Arb.long(max = -1L)) { value -> shouldThrow<IllegalArgumentException> { Amount(value) } }
        }

        test("더하고 뺀다") {
            Amount(10_000_000) + Amount(123_400) shouldBe Amount(10_123_400)
            Amount(123_400) - Amount(23_400) shouldBe Amount(100_000)
            (Amount(5) - Amount(5)).isZero() shouldBe true
        }

        test("빼서 음수가 되면 만들지 않는다") {
            shouldThrow<IllegalArgumentException> { Amount(100) - Amount(101) }
        }

        test("더해서 Long 을 넘으면 만들지 않는다") {
            shouldThrow<ArithmeticException> { Amount(Long.MAX_VALUE) + Amount(1) }
        }

        test("금액은 값으로 비교한다") {
            (Amount(123_400) <= Amount(10_000_000)) shouldBe true
            (Amount(1) > Amount.ZERO) shouldBe true
        }

        test("JSON 에서는 정수다") {
            val json = ContractJson.write(AmountHolder(Amount(123_400)))

            json shouldBe """{"amount":123400}"""
            ContractJson.mapper.readValue<AmountHolder>(json) shouldBe AmountHolder(Amount(123_400))
        }

        test("음수 · null 은 JSON 에서 읽지 못한다") {
            listOf("""{"amount":-1}""", """{"amount":null}""", "{}").forEach { json ->
                shouldThrowAny { ContractJson.mapper.readValue<AmountHolder>(json) }
            }
        }
    })
