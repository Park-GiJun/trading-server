package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import tools.jackson.module.kotlin.readValue

internal data class TradeIdHolder(
    val tradeId: TradeId,
)

class TradeIdTest :
    FunSpec({
        test("tradeId 는 <symbol>-<sequence> 다") {
            TradeId.of(Symbol("TRDA"), EngineSequence(42)).value shouldBe "TRDA-42"
            TradeId.of(Symbol("ABCDEFGH"), EngineSequence(Long.MAX_VALUE)).value shouldBe "ABCDEFGH-9223372036854775807"
        }

        test("모양이 맞으면 문자열에서 만들 수 있다") {
            TradeId("TRDA-1").value shouldBe "TRDA-1"
            TradeId("A1-10").value shouldBe "A1-10"
        }

        test("모양이 틀리면 만들 수 없다") {
            listOf(
                "",
                "TRDA",
                "TRDA-",
                "-1",
                "TRDA-0",
                "TRDA-01",
                "trda-1",
                "TRDA-1a",
                "TRDA--1",
                "T-1",
                "ABCDEFGHI-1",
                "TRDA_1",
                " TRDA-1",
            ).forEach { value -> shouldThrow<IllegalArgumentException> { TradeId(value) } }
        }

        test("tradeId 에서 종목과 시퀀스를 꺼낼 수 있다") {
            val tradeId = TradeId.of(Symbol("A1B2"), EngineSequence(Long.MAX_VALUE))

            tradeId.symbol() shouldBe Symbol("A1B2")
            tradeId.sequence() shouldBe EngineSequence(Long.MAX_VALUE)
            TradeId("TRDA-42").sequence() shouldBe EngineSequence(42)
        }

        test("toString 은 값 그대로다") {
            TradeId("TRDA-42").toString() shouldBe "TRDA-42"
        }

        test("JSON 에서는 문자열이다") {
            val json = ContractJson.write(TradeIdHolder(TradeId("TRDA-42")))

            json shouldBe """{"tradeId":"TRDA-42"}"""
            ContractJson.mapper.readValue<TradeIdHolder>(json) shouldBe TradeIdHolder(TradeId("TRDA-42"))
            shouldThrowAny { ContractJson.mapper.readValue<TradeIdHolder>("""{"tradeId":"TRDA-0"}""") }
        }
    })
