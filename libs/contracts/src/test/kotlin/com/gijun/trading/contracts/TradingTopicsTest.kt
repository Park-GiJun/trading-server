package com.gijun.trading.contracts

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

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

        test("파티션 수는 F001 §7 의 표와 같다") {
            TradingTopics.PARTITIONS shouldBe
                mapOf(
                    "user.user.registered.v1" to 3,
                    "stock.listing.listed.v1" to 3,
                    "order.order.placed.v1" to 6,
                    "account.hold.placed.v1" to 6,
                    "account.hold.rejected.v1" to 6,
                    "order.order.submitted.v1" to 6,
                    "order.cancel.requested.v1" to 6,
                    "engine.trade.executed.v1" to 6,
                    "engine.order.cancelled.v1" to 6,
                    "engine.book.changed.v1" to 6,
                )
        }

        test("withDlt 는 토픽과 그 DLT 를 같은 파티션 수로 낸다") {
            TradingTopics.withDlt(TradingTopics.TRADE_EXECUTED_V1) shouldBe
                mapOf(
                    "engine.trade.executed.v1" to 6,
                    "engine.trade.executed.v1.DLT" to 6,
                )
        }

        test("withDlt 는 여러 토픽을 각자의 파티션 수로 낸다") {
            TradingTopics.withDlt(TradingTopics.USER_REGISTERED_V1, TradingTopics.ORDER_PLACED_V1) shouldBe
                mapOf(
                    "user.user.registered.v1" to 3,
                    "user.user.registered.v1.DLT" to 3,
                    "order.order.placed.v1" to 6,
                    "order.order.placed.v1.DLT" to 6,
                )
        }

        test("withDlt 에 같은 토픽을 두 번 주면 한 쌍만 낸다") {
            TradingTopics.withDlt(TradingTopics.HOLD_PLACED_V1, TradingTopics.HOLD_PLACED_V1).size shouldBe 2
        }

        test("withDlt 는 계약에 없는 토픽을 받지 않는다") {
            val e = shouldThrow<IllegalArgumentException> { TradingTopics.withDlt("sample.thing.happened.v1") }
            e.message shouldContain "sample.thing.happened.v1"
        }

        test("withDlt 에 아무것도 주지 않으면 빈 맵이다") {
            TradingTopics.withDlt() shouldBe emptyMap()
        }
    })
