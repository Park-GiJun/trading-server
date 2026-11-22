package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import tools.jackson.module.kotlin.readValue

class SideTest :
    FunSpec({
        test("값은 F001 §3 과 같다") {
            Side.entries.map { it.name } shouldBe listOf("BUY", "SELL")
        }

        test("JSON 에서는 이름 문자열이다") {
            ContractJson.write(Side.BUY) shouldBe "\"BUY\""
            ContractJson.mapper.readValue<Side>("\"SELL\"") shouldBe Side.SELL
        }

        test("모르는 값과 소문자는 읽지 못한다") {
            shouldThrowAny { ContractJson.mapper.readValue<Side>("\"HOLD\"") }
            shouldThrowAny { ContractJson.mapper.readValue<Side>("\"buy\"") }
        }
    })
