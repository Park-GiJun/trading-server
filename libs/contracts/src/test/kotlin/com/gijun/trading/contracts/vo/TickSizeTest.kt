package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import tools.jackson.module.kotlin.readValue

internal data class TickSizeHolder(
    val tickSize: TickSize,
)

class TickSizeTest :
    FunSpec({
        test("0보다 큰 호가 단위는 만들 수 있다") {
            TickSize(1).value shouldBe 1
            TickSize(100).value shouldBe 100
        }

        test("0 과 음수는 호가 단위가 아니다") {
            listOf(0L, -1L, Long.MIN_VALUE).forEach { value -> shouldThrow<IllegalArgumentException> { TickSize(value) } }
        }

        test("호가 단위는 가격대가 정한다 (ADR-0010)") {
            listOf(
                1L to 1L,
                1_999L to 1L,
                2_000L to 5L,
                4_999L to 5L,
                5_000L to 10L,
                19_999L to 10L,
                20_000L to 50L,
                49_999L to 50L,
                50_000L to 100L,
                199_999L to 100L,
                200_000L to 500L,
                499_999L to 500L,
                500_000L to 1_000L,
                Long.MAX_VALUE to 1_000L,
            ).forEach { (price, tick) -> TickSize.of(Price(price)) shouldBe TickSize(tick) }
        }

        test("JSON 에서는 정수다") {
            val json = ContractJson.write(TickSizeHolder(TickSize(10)))

            json shouldBe """{"tickSize":10}"""
            ContractJson.mapper.readValue<TickSizeHolder>(json) shouldBe TickSizeHolder(TickSize(10))
            shouldThrowAny { ContractJson.mapper.readValue<TickSizeHolder>("""{"tickSize":0}""") }
        }
    })
