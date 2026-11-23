package com.gijun.trading.contracts.vo

import com.gijun.trading.contracts.ContractJson
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.uuid
import io.kotest.property.checkAll
import tools.jackson.module.kotlin.readValue

internal data class OrderIdHolder(
    val orderId: OrderId,
)

class OrderIdTest :
    FunSpec({
        val id = "0192f0c4-7a1e-7000-8000-0000000000a1"

        fun rejected(vararg values: String) =
            values.forEach { value ->
                shouldThrow<IllegalArgumentException> { OrderId(value) }
            }

        test("소문자 UUID 는 만들 수 있다") {
            checkAll(Arb.uuid()) { uuid ->
                OrderId(uuid.toString()).value shouldBe uuid.toString()
            }
        }

        test("대문자는 받지 않는다") {
            rejected(id.uppercase(), "0192f0c4-7a1e-7000-8000-0000000000A1")
        }

        test("UUID 모양이 아니면 받지 않는다") {
            rejected("", "o-1", id.replace("-", ""), "1-1-1-1-1", id + "0", id.dropLast(1), "0192f0c4_7a1e_7000_8000_0000000000a1")
        }

        test("공백은 받지 않는다") {
            rejected(" $id", "$id ", id.replaceFirst("-", " "))
        }

        test("toString 은 값 그대로다") {
            OrderId(id).toString() shouldBe id
        }

        test("JSON 에서는 문자열이다") {
            val json = ContractJson.write(OrderIdHolder(OrderId(id)))

            json shouldBe """{"orderId":"$id"}"""
            ContractJson.mapper.readValue<OrderIdHolder>(json) shouldBe OrderIdHolder(OrderId(id))
        }

        test("형식이 틀린 JSON 값은 읽지 못한다") {
            shouldThrowAny { ContractJson.mapper.readValue<OrderIdHolder>("""{"orderId":"o-1"}""") }
            shouldThrowAny { ContractJson.mapper.readValue<OrderIdHolder>("""{"orderId":"${id.uppercase()}"}""") }
        }
    })
