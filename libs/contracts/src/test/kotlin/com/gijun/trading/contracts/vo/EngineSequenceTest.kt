package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import tools.jackson.module.kotlin.readValue

internal data class EngineSequenceHolder(
    val sequence: EngineSequence,
)

class EngineSequenceTest :
    FunSpec({
        test("시퀀스는 1부터다") {
            EngineSequence.FIRST shouldBe EngineSequence(1)
            listOf(0L, -1L).forEach { value -> shouldThrow<IllegalArgumentException> { EngineSequence(value) } }
        }

        test("다음 시퀀스는 하나 크다") {
            EngineSequence(1).next() shouldBe EngineSequence(2)
            EngineSequence(41).next().next() shouldBe EngineSequence(43)
        }

        test("Long 끝에서는 다음 시퀀스를 만들지 않는다") {
            shouldThrow<ArithmeticException> { EngineSequence(Long.MAX_VALUE).next() }
        }

        test("시퀀스는 값으로 비교한다") {
            (EngineSequence(10) < EngineSequence(11)) shouldBe true
        }

        test("JSON 에서는 정수다") {
            val json = ContractJson.write(EngineSequenceHolder(EngineSequence(10)))

            json shouldBe """{"sequence":10}"""
            ContractJson.mapper.readValue<EngineSequenceHolder>(json) shouldBe EngineSequenceHolder(EngineSequence(10))
            shouldThrowAny { ContractJson.mapper.readValue<EngineSequenceHolder>("""{"sequence":0}""") }
        }
    })
