package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import tools.jackson.module.kotlin.readValue

class OrderTypeTest :
    FunSpec({
        test("값은 F001 §3 과 같다") {
            OrderType.entries.map { it.name } shouldBe listOf("LIMIT", "MARKET")
        }

        test("JSON 에서는 이름 문자열이다") {
            ContractJson.write(OrderType.LIMIT) shouldBe "\"LIMIT\""
            ContractJson.mapper.readValue<OrderType>("\"MARKET\"") shouldBe OrderType.MARKET
        }

        test("모르는 값과 소문자는 읽지 못한다") {
            shouldThrowAny { ContractJson.mapper.readValue<OrderType>("\"STOP\"") }
            shouldThrowAny { ContractJson.mapper.readValue<OrderType>("\"limit\"") }
        }
    })
