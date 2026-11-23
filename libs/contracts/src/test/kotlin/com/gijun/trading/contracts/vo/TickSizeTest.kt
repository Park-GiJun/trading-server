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

        test("JSON 에서는 정수다") {
            val json = ContractJson.write(TickSizeHolder(TickSize(10)))

            json shouldBe """{"tickSize":10}"""
            ContractJson.mapper.readValue<TickSizeHolder>(json) shouldBe TickSizeHolder(TickSize(10))
            shouldThrowAny { ContractJson.mapper.readValue<TickSizeHolder>("""{"tickSize":0}""") }
        }
    })
