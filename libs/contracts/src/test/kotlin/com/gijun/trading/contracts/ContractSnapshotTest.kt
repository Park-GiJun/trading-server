package com.gijun.trading.contracts

import com.gijun.trading.contracts.message.ListingListedV1
import com.gijun.trading.contracts.message.UserRegisteredV1
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import io.kotest.assertions.throwables.shouldThrow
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

        val listed =
            EventEnvelope.forTopic(
                topic = TradingTopics.LISTING_LISTED_V1,
                eventId = ListingListedV1.eventIdOf(Symbol("TRDA")),
                occurredAt = at,
                producer = "stock-service",
                payload =
                    ListingListedV1(
                        symbol = Symbol("TRDA"),
                        name = "트레이드에이",
                        tickSize = 10,
                        referencePrice = 12_340,
                        listedAt = at,
                    ),
            )

        test("stock.listing.listed.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(listed))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.LISTING_LISTED_V1))

            actual shouldBe expected
        }

        test("stock.listing.listed.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<ListingListedV1>(snapshot(TradingTopics.LISTING_LISTED_V1)) shouldBe listed
        }

        test("stock.listing.listed.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.LISTING_LISTED_V1, "\"tickSize\":", "\"newField\": \"x\", \"tickSize\":")

            ContractJson.readEnvelope<ListingListedV1>(withExtra).payload shouldBe listed.payload
        }

        test("stock.listing.listed.v1 은 tickSize 가 빠지면 읽지 못한다") {
            val withoutTickSize = edited(TradingTopics.LISTING_LISTED_V1, "\"tickSize\": 10,", "")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(withoutTickSize) }
        }

        test("stock.listing.listed.v1 은 tickSize 가 null 이면 0 으로 읽지 않고 실패한다") {
            val nullTickSize = edited(TradingTopics.LISTING_LISTED_V1, "\"tickSize\": 10", "\"tickSize\": null")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(nullTickSize) }
        }

        test("stock.listing.listed.v1 은 symbol 형식이 틀리면 읽지 못한다") {
            val lowerSymbol = edited(TradingTopics.LISTING_LISTED_V1, "\"symbol\": \"TRDA\"", "\"symbol\": \"trda\"")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(lowerSymbol) }
        }

        test("stock.listing.listed.v1 은 기준가가 호가 단위의 배수가 아니면 읽지 못한다") {
            val offTick = edited(TradingTopics.LISTING_LISTED_V1, "\"referencePrice\": 12340", "\"referencePrice\": 12345")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(offTick) }
        }

        test("ListingListedV1 은 이름 · 호가 단위 · 기준가를 검증한다") {
            val valid = listed.payload

            shouldThrow<IllegalArgumentException> { valid.copy(name = " ") }
            shouldThrow<IllegalArgumentException> { valid.copy(tickSize = 0) }
            shouldThrow<IllegalArgumentException> { valid.copy(tickSize = -10) }
            shouldThrow<IllegalArgumentException> { valid.copy(referencePrice = 0) }
            shouldThrow<IllegalArgumentException> { valid.copy(tickSize = 50) }
            valid.copy(tickSize = 100, referencePrice = 100).referencePrice shouldBe 100
        }

        test("stock.listing.listed.v1 의 eventId 는 F001 §7 의 규칙과 같다") {
            ListingListedV1.eventIdOf(Symbol("TRDA")) shouldBe "listing-listed:TRDA"
        }
    })
