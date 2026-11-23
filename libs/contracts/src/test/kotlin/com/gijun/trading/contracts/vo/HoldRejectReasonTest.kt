package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import tools.jackson.module.kotlin.readValue

class HoldRejectReasonTest :
    FunSpec({
        test("값은 F001 §7 과 같다") {
            HoldRejectReason.entries.map { it.name } shouldBe listOf("INSUFFICIENT_CASH", "INSUFFICIENT_QUANTITY", "ACCOUNT_NOT_OPENED")
        }

        test("JSON 에서는 이름 문자열이다") {
            ContractJson.write(HoldRejectReason.INSUFFICIENT_CASH) shouldBe "\"INSUFFICIENT_CASH\""
            ContractJson.mapper.readValue<HoldRejectReason>("\"ACCOUNT_NOT_OPENED\"") shouldBe HoldRejectReason.ACCOUNT_NOT_OPENED
        }

        test("모르는 값과 소문자는 읽지 못한다") {
            shouldThrowAny { ContractJson.mapper.readValue<HoldRejectReason>("\"UNKNOWN\"") }
            shouldThrowAny { ContractJson.mapper.readValue<HoldRejectReason>("\"insufficient_cash\"") }
        }
    })
