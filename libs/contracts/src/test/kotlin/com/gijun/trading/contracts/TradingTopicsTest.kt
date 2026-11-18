package com.gijun.trading.contracts

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class TradingTopicsTest :
    FunSpec({
        test("eventType 은 토픽 이름에서 .v<N> 을 뺀 것이다") {
            TradingTopics.eventTypeOf("sample.thing.happened.v1") shouldBe "sample.thing.happened"
        }

        test("schemaVersion 은 토픽의 v<N> 과 같다") {
            TradingTopics.schemaVersionOf("sample.thing.happened.v2") shouldBe 2
        }

        test("버전이 없는 토픽 이름은 받지 않는다") {
            shouldThrow<IllegalArgumentException> { TradingTopics.eventTypeOf("sample.thing.happened") }
        }

        test("DLT 이름은 spring-kafka 기본 접미사를 붙인 것이다") {
            TradingTopics.dltOf("sample.thing.happened.v1") shouldBe "sample.thing.happened.v1.DLT"
        }

        test("모든 토픽 상수에 파티션 수가 정해져 있다") {
            val declared =
                TradingTopics::class.java.declaredFields
                    .filter { it.type == String::class.java && it.name.endsWith("_V1") }
                    .map { it.get(null) as String }
                    .toSet()

            TradingTopics.PARTITIONS.keys shouldBe declared
        }
    })
