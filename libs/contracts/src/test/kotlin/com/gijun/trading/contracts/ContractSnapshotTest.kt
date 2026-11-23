package com.gijun.trading.contracts

import com.gijun.trading.contracts.message.CancelRequestedV1
import com.gijun.trading.contracts.message.HoldPlacedV1
import com.gijun.trading.contracts.message.HoldRejectedV1
import com.gijun.trading.contracts.message.ListingListedV1
import com.gijun.trading.contracts.message.OrderPlacedV1
import com.gijun.trading.contracts.message.OrderSubmittedV1
import com.gijun.trading.contracts.message.UserRegisteredV1
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.HoldRejectReason
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.Instant

class ContractSnapshotTest :
    FunSpec({
        val userId = UserId("0192f0c4-7a1e-7000-8000-000000000001")
        val at = Instant.parse("2026-11-22T03:00:00.120Z")
        val orderId = OrderId("0192f0c4-7a1e-7000-8000-0000000000a1")
        val orderIdField = "\"orderId\": \"${orderId.value}\""

        val registered =
            EventEnvelope.forTopic(
                topic = TradingTopics.USER_REGISTERED_V1,
                eventId = EventIds.userRegistered(userId),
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

        val listed =
            EventEnvelope.forTopic(
                topic = TradingTopics.LISTING_LISTED_V1,
                eventId = EventIds.listingListed(Symbol("TRDA")),
                occurredAt = at,
                producer = "stock-service",
                payload =
                    ListingListedV1(
                        symbol = Symbol("TRDA"),
                        name = "트레이드에이",
                        referencePrice = Price(12_340),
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
            val withExtra = edited(TradingTopics.LISTING_LISTED_V1, "\"referencePrice\":", "\"newField\": \"x\", \"referencePrice\":")

            ContractJson.readEnvelope<ListingListedV1>(withExtra).payload shouldBe listed.payload
        }

        test("stock.listing.listed.v1 은 referencePrice 가 빠지면 읽지 못한다") {
            val withoutReferencePrice = edited(TradingTopics.LISTING_LISTED_V1, "\"referencePrice\": 12340,", "")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(withoutReferencePrice) }
        }

        test("stock.listing.listed.v1 은 옛 행의 tickSize 를 무시하고 읽는다") {
            val withTickSize = edited(TradingTopics.LISTING_LISTED_V1, "\"referencePrice\":", "\"tickSize\": 10, \"referencePrice\":")

            ContractJson.readEnvelope<ListingListedV1>(withTickSize).payload shouldBe listed.payload
        }

        test("stock.listing.listed.v1 은 referencePrice 가 null 이면 0 으로 읽지 않고 실패한다") {
            val nullReferencePrice = edited(TradingTopics.LISTING_LISTED_V1, "\"referencePrice\": 12340", "\"referencePrice\": null")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(nullReferencePrice) }
        }

        test("stock.listing.listed.v1 은 symbol 형식이 틀리면 읽지 못한다") {
            val lowerSymbol = edited(TradingTopics.LISTING_LISTED_V1, "\"symbol\": \"TRDA\"", "\"symbol\": \"trda\"")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(lowerSymbol) }
        }

        test("stock.listing.listed.v1 은 기준가가 호가 단위의 배수가 아니면 읽지 못한다") {
            val offTick = edited(TradingTopics.LISTING_LISTED_V1, "\"referencePrice\": 12340", "\"referencePrice\": 12345")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(offTick) }
        }

        test("ListingListedV1 은 이름과 기준가가 그 가격대 호가에 맞는지 검증한다") {
            val valid = listed.payload

            shouldThrow<IllegalArgumentException> { valid.copy(name = " ") }
            shouldThrow<IllegalArgumentException> { valid.copy(referencePrice = Price(12_345)) }
            shouldThrow<IllegalArgumentException> { valid.copy(referencePrice = Price(2_001)) }
            valid.copy(referencePrice = Price(1_999)).referencePrice shouldBe Price(1_999)
            valid.copy(referencePrice = Price(312_000)).referencePrice shouldBe Price(312_000)
        }

        test("stock.listing.listed.v1 은 referencePrice 가 음수면 읽지 못한다") {
            val negative = edited(TradingTopics.LISTING_LISTED_V1, "\"referencePrice\": 12340", "\"referencePrice\": -12340")

            shouldThrowAny { ContractJson.readEnvelope<ListingListedV1>(negative) }
        }

        val placed =
            EventEnvelope.forTopic(
                topic = TradingTopics.ORDER_PLACED_V1,
                eventId = EventIds.orderPlaced(orderId),
                occurredAt = at,
                producer = "order-service",
                payload =
                    OrderPlacedV1(
                        orderId = orderId,
                        userId = userId,
                        symbol = Symbol("TRDA"),
                        side = Side.BUY,
                        type = OrderType.LIMIT,
                        price = Price(12_340),
                        quantity = Quantity(10),
                    ),
            )

        test("order.order.placed.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(placed))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.ORDER_PLACED_V1))

            actual shouldBe expected
        }

        test("order.order.placed.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<OrderPlacedV1>(snapshot(TradingTopics.ORDER_PLACED_V1)) shouldBe placed
        }

        test("order.order.placed.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.ORDER_PLACED_V1, "\"price\":", "\"newField\": \"x\", \"price\":")

            ContractJson.readEnvelope<OrderPlacedV1>(withExtra).payload shouldBe placed.payload
        }

        test("order.order.placed.v1 은 side 가 빠지면 읽지 못한다") {
            val withoutSide = edited(TradingTopics.ORDER_PLACED_V1, "\"side\": \"BUY\",", "")

            shouldThrowAny { ContractJson.readEnvelope<OrderPlacedV1>(withoutSide) }
        }

        test("order.order.placed.v1 은 quantity 가 빠지면 읽지 못한다") {
            val original = snapshot(TradingTopics.ORDER_PLACED_V1)
            val withoutQuantity = original.replace(Regex(""",\s*"quantity": \d+"""), "")
            withoutQuantity shouldNotBe original

            shouldThrowAny { ContractJson.readEnvelope<OrderPlacedV1>(withoutQuantity) }
        }

        test("order.order.placed.v1 은 price 가 null 이면 0 으로 읽지 않고 실패한다") {
            val nullPrice = edited(TradingTopics.ORDER_PLACED_V1, "\"price\": 12340", "\"price\": null")

            shouldThrowAny { ContractJson.readEnvelope<OrderPlacedV1>(nullPrice) }
        }

        test("order.order.placed.v1 은 price 가 0 이면 읽지 못한다") {
            val zeroPrice = edited(TradingTopics.ORDER_PLACED_V1, "\"price\": 12340", "\"price\": 0")

            shouldThrowAny { ContractJson.readEnvelope<OrderPlacedV1>(zeroPrice) }
        }

        test("order.order.placed.v1 은 quantity 가 0 이면 읽지 못한다") {
            val zeroQuantity = edited(TradingTopics.ORDER_PLACED_V1, "\"quantity\": 10", "\"quantity\": 0")

            shouldThrowAny { ContractJson.readEnvelope<OrderPlacedV1>(zeroQuantity) }
        }

        test("order.order.placed.v1 은 quantity 가 음수면 읽지 못한다") {
            val negativeQuantity = edited(TradingTopics.ORDER_PLACED_V1, "\"quantity\": 10", "\"quantity\": -1")

            shouldThrowAny { ContractJson.readEnvelope<OrderPlacedV1>(negativeQuantity) }
        }

        test("order.order.placed.v1 은 orderId 가 UUID 가 아니면 읽지 못한다") {
            val badOrderId = edited(TradingTopics.ORDER_PLACED_V1, orderIdField, "\"orderId\": \"o-1\"")

            shouldThrowAny { ContractJson.readEnvelope<OrderPlacedV1>(badOrderId) }
        }

        test("order.order.placed.v1 은 side 가 모르는 값이면 읽지 못한다") {
            val unknownSide = edited(TradingTopics.ORDER_PLACED_V1, "\"side\": \"BUY\"", "\"side\": \"HOLD\"")

            shouldThrowAny { ContractJson.readEnvelope<OrderPlacedV1>(unknownSide) }
        }

        test("OrderPlacedV1 은 주문 수량이 0보다 커야 한다") {
            shouldThrow<IllegalArgumentException> { placed.payload.copy(quantity = Quantity.ZERO) }
            placed.payload.copy(quantity = Quantity(1)).quantity shouldBe Quantity(1)
        }

        val submitted =
            EventEnvelope.forTopic(
                topic = TradingTopics.ORDER_SUBMITTED_V1,
                eventId = EventIds.orderSubmitted(orderId),
                occurredAt = at,
                producer = "order-service",
                payload =
                    OrderSubmittedV1(
                        orderId = orderId,
                        userId = userId,
                        symbol = Symbol("TRDA"),
                        side = Side.SELL,
                        type = OrderType.LIMIT,
                        price = Price(12_340),
                        quantity = Quantity(10),
                    ),
            )

        test("order.order.submitted.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(submitted))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.ORDER_SUBMITTED_V1))

            actual shouldBe expected
        }

        test("order.order.submitted.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<OrderSubmittedV1>(snapshot(TradingTopics.ORDER_SUBMITTED_V1)) shouldBe submitted
        }

        test("order.order.submitted.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.ORDER_SUBMITTED_V1, "\"price\":", "\"newField\": \"x\", \"price\":")

            ContractJson.readEnvelope<OrderSubmittedV1>(withExtra).payload shouldBe submitted.payload
        }

        test("order.order.submitted.v1 은 type 이 빠지면 읽지 못한다") {
            val withoutType = edited(TradingTopics.ORDER_SUBMITTED_V1, "\"type\": \"LIMIT\",", "")

            shouldThrowAny { ContractJson.readEnvelope<OrderSubmittedV1>(withoutType) }
        }

        test("order.order.submitted.v1 은 type 이 모르는 값이면 읽지 못한다") {
            val unknownType = edited(TradingTopics.ORDER_SUBMITTED_V1, "\"type\": \"LIMIT\"", "\"type\": \"STOP\"")

            shouldThrowAny { ContractJson.readEnvelope<OrderSubmittedV1>(unknownType) }
        }

        test("order.order.submitted.v1 은 symbol 형식이 틀리면 읽지 못한다") {
            val lowerSymbol = edited(TradingTopics.ORDER_SUBMITTED_V1, "\"symbol\": \"TRDA\"", "\"symbol\": \"trda\"")

            shouldThrowAny { ContractJson.readEnvelope<OrderSubmittedV1>(lowerSymbol) }
        }

        test("order.order.submitted.v1 은 quantity 가 0 이면 읽지 못한다") {
            val zeroQuantity = edited(TradingTopics.ORDER_SUBMITTED_V1, "\"quantity\": 10", "\"quantity\": 0")

            shouldThrowAny { ContractJson.readEnvelope<OrderSubmittedV1>(zeroQuantity) }
        }

        test("order.order.submitted.v1 은 price 가 null 이면 읽지 못한다") {
            val nullPrice = edited(TradingTopics.ORDER_SUBMITTED_V1, "\"price\": 12340", "\"price\": null")

            shouldThrowAny { ContractJson.readEnvelope<OrderSubmittedV1>(nullPrice) }
        }

        test("OrderSubmittedV1 은 주문 수량이 0보다 커야 한다") {
            shouldThrow<IllegalArgumentException> { submitted.payload.copy(quantity = Quantity.ZERO) }
        }

        test("OrderPlacedV1 과 OrderSubmittedV1 은 필드가 같아도 다른 타입이다") {
            val read = ContractJson.readEnvelope<OrderSubmittedV1>(snapshot(TradingTopics.ORDER_PLACED_V1)).payload

            read shouldBe submitted.payload.copy(side = Side.BUY)
            (read as Any) shouldNotBe placed.payload
        }

        val cancelRequested =
            EventEnvelope.forTopic(
                topic = TradingTopics.CANCEL_REQUESTED_V1,
                eventId = EventIds.cancelRequested(orderId),
                occurredAt = at,
                producer = "order-service",
                payload = CancelRequestedV1(orderId = orderId, symbol = Symbol("TRDA"), requestedAt = at),
            )

        test("order.cancel.requested.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(cancelRequested))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.CANCEL_REQUESTED_V1))

            actual shouldBe expected
        }

        test("order.cancel.requested.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<CancelRequestedV1>(snapshot(TradingTopics.CANCEL_REQUESTED_V1)) shouldBe cancelRequested
        }

        test("order.cancel.requested.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.CANCEL_REQUESTED_V1, "\"symbol\":", "\"newField\": \"x\", \"symbol\":")

            ContractJson.readEnvelope<CancelRequestedV1>(withExtra).payload shouldBe cancelRequested.payload
        }

        test("order.cancel.requested.v1 은 requestedAt 이 빠지면 읽지 못한다") {
            val original = snapshot(TradingTopics.CANCEL_REQUESTED_V1)
            val withoutRequestedAt = original.replace(Regex(""",\s*"requestedAt": "[^"]+""""), "")
            withoutRequestedAt shouldNotBe original

            shouldThrowAny { ContractJson.readEnvelope<CancelRequestedV1>(withoutRequestedAt) }
        }

        test("order.cancel.requested.v1 은 requestedAt 이 null 이면 읽지 못한다") {
            val nullRequestedAt =
                edited(TradingTopics.CANCEL_REQUESTED_V1, "\"requestedAt\": \"2026-11-22T03:00:00.120Z\"", "\"requestedAt\": null")

            shouldThrowAny { ContractJson.readEnvelope<CancelRequestedV1>(nullRequestedAt) }
        }

        test("order.cancel.requested.v1 은 requestedAt 이 시각이 아니면 읽지 못한다") {
            val notInstant =
                edited(TradingTopics.CANCEL_REQUESTED_V1, "\"requestedAt\": \"2026-11-22T03:00:00.120Z\"", "\"requestedAt\": \"yesterday\"")

            shouldThrowAny { ContractJson.readEnvelope<CancelRequestedV1>(notInstant) }
        }

        test("order.cancel.requested.v1 은 symbol 형식이 틀리면 읽지 못한다") {
            val lowerSymbol = edited(TradingTopics.CANCEL_REQUESTED_V1, "\"symbol\": \"TRDA\"", "\"symbol\": \"trda\"")

            shouldThrowAny { ContractJson.readEnvelope<CancelRequestedV1>(lowerSymbol) }
        }

        test("order.cancel.requested.v1 은 orderId 가 UUID 가 아니면 읽지 못한다") {
            val badOrderId = edited(TradingTopics.CANCEL_REQUESTED_V1, orderIdField, "\"orderId\": \"o-1\"")

            shouldThrowAny { ContractJson.readEnvelope<CancelRequestedV1>(badOrderId) }
        }

        val holdRejected =
            EventEnvelope.forTopic(
                topic = TradingTopics.HOLD_REJECTED_V1,
                eventId = EventIds.holdRejected(orderId),
                occurredAt = at,
                producer = "account-service",
                payload = HoldRejectedV1(orderId = orderId, userId = userId, reason = HoldRejectReason.INSUFFICIENT_CASH),
            )

        test("account.hold.rejected.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(holdRejected))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.HOLD_REJECTED_V1))

            actual shouldBe expected
        }

        test("account.hold.rejected.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<HoldRejectedV1>(snapshot(TradingTopics.HOLD_REJECTED_V1)) shouldBe holdRejected
        }

        test("account.hold.rejected.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.HOLD_REJECTED_V1, "\"reason\":", "\"newField\": \"x\", \"reason\":")

            ContractJson.readEnvelope<HoldRejectedV1>(withExtra).payload shouldBe holdRejected.payload
        }

        test("account.hold.rejected.v1 은 reason 이 빠지면 읽지 못한다") {
            val original = snapshot(TradingTopics.HOLD_REJECTED_V1)
            val withoutReason = original.replace(Regex(""",\s*"reason": "[^"]+""""), "")
            withoutReason shouldNotBe original

            shouldThrowAny { ContractJson.readEnvelope<HoldRejectedV1>(withoutReason) }
        }

        test("account.hold.rejected.v1 은 reason 이 null 이면 읽지 못한다") {
            val nullReason = edited(TradingTopics.HOLD_REJECTED_V1, "\"reason\": \"INSUFFICIENT_CASH\"", "\"reason\": null")

            shouldThrowAny { ContractJson.readEnvelope<HoldRejectedV1>(nullReason) }
        }

        test("account.hold.rejected.v1 은 reason 이 모르는 값이면 읽지 못한다") {
            val unknownReason = edited(TradingTopics.HOLD_REJECTED_V1, "\"reason\": \"INSUFFICIENT_CASH\"", "\"reason\": \"MARKET_CLOSED\"")

            shouldThrowAny { ContractJson.readEnvelope<HoldRejectedV1>(unknownReason) }
        }

        test("account.hold.rejected.v1 은 세 사유 모두 왕복한다") {
            HoldRejectReason.entries.forEach { reason ->
                val envelope = holdRejected.copy(payload = holdRejected.payload.copy(reason = reason))

                ContractJson.readEnvelope<HoldRejectedV1>(ContractJson.write(envelope)) shouldBe envelope
            }
        }

        val holdPlaced =
            EventEnvelope.forTopic(
                topic = TradingTopics.HOLD_PLACED_V1,
                eventId = EventIds.holdPlaced(orderId),
                occurredAt = at,
                producer = "account-service",
                payload = HoldPlacedV1.buy(orderId = orderId, userId = userId, heldAmount = Price(12_340) * Quantity(10)),
            )

        test("account.hold.placed.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(holdPlaced))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.HOLD_PLACED_V1))

            actual shouldBe expected
        }

        test("account.hold.placed.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<HoldPlacedV1>(snapshot(TradingTopics.HOLD_PLACED_V1)) shouldBe holdPlaced
        }

        test("account.hold.placed.v1 매수의 heldAmount 는 JSON 정수다") {
            val heldAmount =
                ContractJson.mapper
                    .readTree(ContractJson.write(holdPlaced))
                    .get("payload")
                    .get("heldAmount")

            heldAmount.isIntegralNumber shouldBe true
            heldAmount.asLong() shouldBe 123_400
        }

        test("account.hold.placed.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.HOLD_PLACED_V1, "\"side\":", "\"newField\": \"x\", \"side\":")

            ContractJson.readEnvelope<HoldPlacedV1>(withExtra).payload shouldBe holdPlaced.payload
        }

        test("account.hold.placed.v1 은 매수에서 heldAmount 가 빠지면 읽지 못한다") {
            val withoutAmount = edited(TradingTopics.HOLD_PLACED_V1, "\"heldAmount\": 123400,", "")

            shouldThrowAny { ContractJson.readEnvelope<HoldPlacedV1>(withoutAmount) }
        }

        test("account.hold.placed.v1 은 매수에서 heldAmount 가 null 이면 읽지 못한다") {
            val nullAmount = edited(TradingTopics.HOLD_PLACED_V1, "\"heldAmount\": 123400", "\"heldAmount\": null")

            shouldThrowAny { ContractJson.readEnvelope<HoldPlacedV1>(nullAmount) }
        }

        test("account.hold.placed.v1 은 매수에서 heldAmount 가 0 이면 읽지 못한다") {
            val zeroAmount = edited(TradingTopics.HOLD_PLACED_V1, "\"heldAmount\": 123400", "\"heldAmount\": 0")

            shouldThrowAny { ContractJson.readEnvelope<HoldPlacedV1>(zeroAmount) }
        }

        test("account.hold.placed.v1 은 heldQuantity 가 빠져도 매수는 읽는다") {
            val original = snapshot(TradingTopics.HOLD_PLACED_V1)
            val withoutQuantity = original.replace(Regex(""",\s*"heldQuantity": null"""), "")
            withoutQuantity shouldNotBe original

            ContractJson.readEnvelope<HoldPlacedV1>(withoutQuantity).payload shouldBe holdPlaced.payload
        }

        test("account.hold.placed.v1 은 매수에 heldQuantity 가 있으면 읽지 못한다") {
            val withQuantity = edited(TradingTopics.HOLD_PLACED_V1, "\"heldQuantity\": null", "\"heldQuantity\": 10")

            shouldThrowAny { ContractJson.readEnvelope<HoldPlacedV1>(withQuantity) }
        }

        test("account.hold.placed.v1 매도 이벤트도 왕복하고 heldAmount 는 null 로 나간다") {
            val sell = holdPlaced.copy(payload = HoldPlacedV1.sell(orderId = orderId, userId = userId, heldQuantity = Quantity(10)))
            val json = ContractJson.write(sell)
            val payload = ContractJson.mapper.readTree(json).get("payload")

            payload.get("heldAmount").isNull shouldBe true
            payload.get("heldQuantity").asLong() shouldBe 10
            ContractJson.readEnvelope<HoldPlacedV1>(json) shouldBe sell
        }

        test("HoldPlacedV1 은 side 와 금액 · 수량의 짝을 검증한다") {
            shouldThrow<IllegalArgumentException> { HoldPlacedV1(orderId, userId, Side.BUY, null, null) }
            shouldThrow<IllegalArgumentException> { HoldPlacedV1(orderId, userId, Side.BUY, Amount.ZERO, null) }
            shouldThrow<IllegalArgumentException> { HoldPlacedV1(orderId, userId, Side.BUY, Amount(100), Quantity(1)) }
            shouldThrow<IllegalArgumentException> { HoldPlacedV1(orderId, userId, Side.SELL, null, null) }
            shouldThrow<IllegalArgumentException> { HoldPlacedV1(orderId, userId, Side.SELL, null, Quantity.ZERO) }
            shouldThrow<IllegalArgumentException> { HoldPlacedV1(orderId, userId, Side.SELL, Amount(100), Quantity(1)) }
        }
    })
