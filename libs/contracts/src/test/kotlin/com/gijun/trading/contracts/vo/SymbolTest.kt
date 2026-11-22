package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.stringPattern
import io.kotest.property.checkAll
import tools.jackson.module.kotlin.readValue

internal data class SymbolHolder(
    val symbol: Symbol,
)

class SymbolTest :
    FunSpec({
        fun rejected(vararg values: String) =
            values.forEach { value ->
                shouldThrow<IllegalArgumentException> { Symbol(value) }
            }

        test("대문자 영숫자 2~8자는 만들 수 있다") {
            checkAll(Arb.stringPattern("[A-Z0-9]{2,8}")) { value ->
                Symbol(value).value shouldBe value
            }
        }

        test("길이가 2 미만이거나 8 초과면 만들 수 없다") {
            rejected("", "A", "ABCDEFGHI")
        }

        test("소문자는 받지 않는다") {
            rejected("trda", "Trda")
        }

        test("공백과 기호는 받지 않는다") {
            rejected(" TRDA", "TRDA ", "TR DA", "TR-A", "TR.A", "TR_A")
        }

        test("ASCII 가 아닌 글자는 받지 않는다") {
            rejected("한국전자", "ＴＲＤＡ", "TR１")
        }

        test("toString 은 값 그대로다") {
            Symbol("TRDA").toString() shouldBe "TRDA"
        }

        test("JSON 에서는 문자열이다") {
            val json = ContractJson.write(SymbolHolder(Symbol("TRDA")))

            json shouldBe """{"symbol":"TRDA"}"""
            ContractJson.mapper.readValue<SymbolHolder>(json) shouldBe SymbolHolder(Symbol("TRDA"))
        }

        test("형식이 틀린 JSON 값은 읽지 못한다") {
            shouldThrowAny { ContractJson.mapper.readValue<SymbolHolder>("""{"symbol":"trda"}""") }
        }
    })
