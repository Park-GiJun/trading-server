package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import tools.jackson.module.kotlin.readValue

class BookLevelTest :
    FunSpec({
        test("호가에 맞는 가격과 0보다 큰 수량이면 만들 수 있다") {
            BookLevel(Price(12_340), Quantity(8)).quantity shouldBe Quantity(8)
            BookLevel(Price(1_999), Quantity(1)).price shouldBe Price(1_999)
        }

        test("수량이 0 이면 호가 한 줄이 아니다") {
            shouldThrow<IllegalArgumentException> { BookLevel(Price(12_340), Quantity.ZERO) }
        }

        test("가격이 그 가격대 호가에 맞지 않으면 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { BookLevel(Price(12_345), Quantity(1)) }
            shouldThrow<IllegalArgumentException> { BookLevel(Price(2_001), Quantity(1)) }
        }

        test("JSON 에서는 price · quantity 정수 두 개다") {
            val json = ContractJson.write(BookLevel(Price(12_340), Quantity(8)))

            json shouldBe """{"price":12340,"quantity":8}"""
            ContractJson.mapper.readValue<BookLevel>(json) shouldBe BookLevel(Price(12_340), Quantity(8))
        }

        test("빠진 값 · 0 · 음수는 JSON 에서 읽지 못한다") {
            listOf("""{"price":12340}""", """{"quantity":8}""", """{"price":12340,"quantity":0}""", """{"price":-10,"quantity":8}""")
                .forEach { json -> shouldThrowAny { ContractJson.mapper.readValue<BookLevel>(json) } }
        }
    })
