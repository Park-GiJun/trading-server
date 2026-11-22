package com.gijun.trading.contracts

import com.gijun.trading.contracts.message.UserRegisteredV1
import com.gijun.trading.contracts.vo.UserId
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.Instant

class ContractSnapshotTest :
    FunSpec({
        val userId = UserId("0192f0c4-7a1e-7000-8000-000000000001")
        val at = Instant.parse("2026-11-22T03:00:00.120Z")

        val registered =
            EventEnvelope.forTopic(
                topic = TradingTopics.USER_REGISTERED_V1,
                eventId = UserRegisteredV1.eventIdOf(userId),
                occurredAt = at,
                producer = "user-service",
                payload = UserRegisteredV1(userId = userId, registeredAt = at),
            )

        fun snapshot(topic: String): String =
            requireNotNull(ContractSnapshotTest::class.java.getResource("/snapshots/$topic.json")) {
                "스냅샷 파일이 없다: snapshots/$topic.json"
            }.readText()

        fun edited(
            topic: String,
            old: String,
            new: String,
        ): String {
            val original = snapshot(topic)
            val changed = original.replace(old, new)
            changed shouldNotBe original
            return changed
        }

        test("user.user.registered.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(registered))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.USER_REGISTERED_V1))

            actual shouldBe expected
        }

        test("user.user.registered.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<UserRegisteredV1>(snapshot(TradingTopics.USER_REGISTERED_V1)) shouldBe registered
        }

        test("user.user.registered.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra =
                edited(
                    TradingTopics.USER_REGISTERED_V1,
                    "\"registeredAt\":",
                    "\"newField\": \"x\", \"registeredAt\":",
                )

            ContractJson.readEnvelope<UserRegisteredV1>(withExtra).payload shouldBe registered.payload
        }

        test("user.user.registered.v1 은 registeredAt 이 빠지면 읽지 못한다") {
            val original = snapshot(TradingTopics.USER_REGISTERED_V1)
            val withoutRegisteredAt = original.replace(Regex(""",\s*"registeredAt": "[^"]+""""), "")
            withoutRegisteredAt shouldNotBe original

            shouldThrowAny { ContractJson.readEnvelope<UserRegisteredV1>(withoutRegisteredAt) }
        }

        test("user.user.registered.v1 은 registeredAt 이 null 이면 읽지 못한다") {
            val nullRegisteredAt =
                edited(
                    TradingTopics.USER_REGISTERED_V1,
                    "\"registeredAt\": \"2026-11-22T03:00:00.120Z\"",
                    "\"registeredAt\": null",
                )

            shouldThrowAny { ContractJson.readEnvelope<UserRegisteredV1>(nullRegisteredAt) }
        }

        test("user.user.registered.v1 은 userId 가 빈 문자열이면 읽지 못한다") {
            val blankUser =
                edited(
                    TradingTopics.USER_REGISTERED_V1,
                    "\"userId\": \"${userId.value}\"",
                    "\"userId\": \"\"",
                )

            shouldThrowAny { ContractJson.readEnvelope<UserRegisteredV1>(blankUser) }
        }

        test("user.user.registered.v1 의 eventId 는 F001 §7 의 규칙과 같다") {
            UserRegisteredV1.eventIdOf(UserId("u-1")) shouldBe "user-registered:u-1"
        }

        test("user.user.registered.v1 의 eventId 는 processed_event 에 들어가는 길이다") {
            UserRegisteredV1.eventIdOf(userId).length shouldBeLessThanOrEqual 64
        }
    })
