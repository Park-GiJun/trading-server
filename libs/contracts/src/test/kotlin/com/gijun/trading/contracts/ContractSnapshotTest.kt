package com.gijun.trading.contracts

import com.gijun.trading.contracts.message.BookChangedV1
import com.gijun.trading.contracts.message.CancelRequestedV1
import com.gijun.trading.contracts.message.HoldPlacedV1
import com.gijun.trading.contracts.message.HoldRejectedV1
import com.gijun.trading.contracts.message.ListingListedV1
import com.gijun.trading.contracts.message.OrderCancelledV1
import com.gijun.trading.contracts.message.OrderPlacedV1
import com.gijun.trading.contracts.message.OrderSubmittedV1
import com.gijun.trading.contracts.message.TradeExecutedV1
import com.gijun.trading.contracts.message.UserRegisteredV1
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.BookLevel
import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.HoldRejectReason
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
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

        val sellOrderId = OrderId("0192f0c4-7a1e-7000-8000-0000000000a2")
        val sellerUserId = UserId("0192f0c4-7a1e-7000-8000-000000000002")

        val executed =
            EventEnvelope.forTopic(
                topic = TradingTopics.TRADE_EXECUTED_V1,
                eventId = EventIds.tradeExecuted(TradeId("TRDA-42")),
                occurredAt = at,
                producer = "engine-service",
                payload =
                    TradeExecutedV1(
                        tradeId = TradeId("TRDA-42"),
                        symbol = Symbol("TRDA"),
                        sequence = EngineSequence(42),
                        price = Price(12_340),
                        quantity = Quantity(10),
                        buyOrderId = orderId,
                        sellOrderId = sellOrderId,
                        buyerUserId = userId,
                        sellerUserId = sellerUserId,
                        makerSide = Side.SELL,
                        executedAt = at,
                    ),
            )

        test("engine.trade.executed.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(executed))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.TRADE_EXECUTED_V1))

            actual shouldBe expected
        }

        test("engine.trade.executed.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<TradeExecutedV1>(snapshot(TradingTopics.TRADE_EXECUTED_V1)) shouldBe executed
        }

        test("engine.trade.executed.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.TRADE_EXECUTED_V1, "\"price\":", "\"newField\": \"x\", \"price\":")

            ContractJson.readEnvelope<TradeExecutedV1>(withExtra).payload shouldBe executed.payload
        }

        test("engine.trade.executed.v1 은 makerSide 가 빠지면 읽지 못한다") {
            val withoutMakerSide = edited(TradingTopics.TRADE_EXECUTED_V1, "\"makerSide\": \"SELL\",", "")

            shouldThrowAny { ContractJson.readEnvelope<TradeExecutedV1>(withoutMakerSide) }
        }

        test("engine.trade.executed.v1 은 sequence 가 null 이면 읽지 못한다") {
            val nullSequence = edited(TradingTopics.TRADE_EXECUTED_V1, "\"sequence\": 42", "\"sequence\": null")

            shouldThrowAny { ContractJson.readEnvelope<TradeExecutedV1>(nullSequence) }
        }

        test("engine.trade.executed.v1 은 tradeId 가 symbol · sequence 와 맞지 않으면 읽지 못한다") {
            val mismatched = edited(TradingTopics.TRADE_EXECUTED_V1, "\"tradeId\": \"TRDA-42\"", "\"tradeId\": \"TRDA-41\"")

            shouldThrowAny { ContractJson.readEnvelope<TradeExecutedV1>(mismatched) }
        }

        test("engine.trade.executed.v1 은 체결가가 그 가격대 호가에 맞지 않으면 읽지 못한다") {
            val offTick = edited(TradingTopics.TRADE_EXECUTED_V1, "\"price\": 12340", "\"price\": 12345")

            shouldThrowAny { ContractJson.readEnvelope<TradeExecutedV1>(offTick) }
        }

        test("engine.trade.executed.v1 은 quantity 가 0 이면 읽지 못한다") {
            val zeroQuantity = edited(TradingTopics.TRADE_EXECUTED_V1, "\"quantity\": 10", "\"quantity\": 0")

            shouldThrowAny { ContractJson.readEnvelope<TradeExecutedV1>(zeroQuantity) }
        }

        test("engine.trade.executed.v1 은 sellOrderId 가 UUID 가 아니면 읽지 못한다") {
            val badOrderId =
                edited(TradingTopics.TRADE_EXECUTED_V1, "\"sellOrderId\": \"${sellOrderId.value}\"", "\"sellOrderId\": \"o-2\"")

            shouldThrowAny { ContractJson.readEnvelope<TradeExecutedV1>(badOrderId) }
        }

        test("TradeExecutedV1 은 tradeId · 매수 매도 주문 · 수량을 검증하고 자기 체결은 받는다") {
            val valid = executed.payload

            shouldThrow<IllegalArgumentException> { valid.copy(sequence = EngineSequence(43)) }
            shouldThrow<IllegalArgumentException> { valid.copy(symbol = Symbol("MOON")) }
            shouldThrow<IllegalArgumentException> { valid.copy(sellOrderId = orderId) }
            shouldThrow<IllegalArgumentException> { valid.copy(quantity = Quantity.ZERO) }
            valid.copy(sellerUserId = userId).sellerUserId shouldBe userId
        }

        val cancelled =
            EventEnvelope.forTopic(
                topic = TradingTopics.ORDER_CANCELLED_V1,
                eventId = EventIds.orderCancelled(orderId),
                occurredAt = at,
                producer = "engine-service",
                payload =
                    OrderCancelledV1(
                        orderId = orderId,
                        userId = userId,
                        symbol = Symbol("TRDA"),
                        side = Side.BUY,
                        cancelledQuantity = Quantity(7),
                        filledQuantity = Quantity(3),
                        sequence = EngineSequence(43),
                    ),
            )

        test("engine.order.cancelled.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(cancelled))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.ORDER_CANCELLED_V1))

            actual shouldBe expected
        }

        test("engine.order.cancelled.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<OrderCancelledV1>(snapshot(TradingTopics.ORDER_CANCELLED_V1)) shouldBe cancelled
        }

        test("engine.order.cancelled.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.ORDER_CANCELLED_V1, "\"side\":", "\"newField\": \"x\", \"side\":")

            ContractJson.readEnvelope<OrderCancelledV1>(withExtra).payload shouldBe cancelled.payload
        }

        test("engine.order.cancelled.v1 은 filledQuantity 가 빠지면 읽지 못한다") {
            val withoutFilled = edited(TradingTopics.ORDER_CANCELLED_V1, "\"filledQuantity\": 3,", "")

            shouldThrowAny { ContractJson.readEnvelope<OrderCancelledV1>(withoutFilled) }
        }

        test("engine.order.cancelled.v1 은 sequence 가 빠지면 읽지 못한다") {
            val original = snapshot(TradingTopics.ORDER_CANCELLED_V1)
            val withoutSequence = original.replace(Regex(""",\s*"sequence": \d+"""), "")
            withoutSequence shouldNotBe original

            shouldThrowAny { ContractJson.readEnvelope<OrderCancelledV1>(withoutSequence) }
        }

        test("engine.order.cancelled.v1 은 cancelledQuantity 가 0 이면 읽지 못한다") {
            val zeroCancelled = edited(TradingTopics.ORDER_CANCELLED_V1, "\"cancelledQuantity\": 7", "\"cancelledQuantity\": 0")

            shouldThrowAny { ContractJson.readEnvelope<OrderCancelledV1>(zeroCancelled) }
        }

        test("engine.order.cancelled.v1 은 filledQuantity 가 0 이어도 읽는다") {
            val noneFilled = edited(TradingTopics.ORDER_CANCELLED_V1, "\"filledQuantity\": 3", "\"filledQuantity\": 0")

            ContractJson.readEnvelope<OrderCancelledV1>(noneFilled).payload.filledQuantity shouldBe Quantity.ZERO
        }

        test("engine.order.cancelled.v1 은 filledQuantity 가 음수면 읽지 못한다") {
            val negativeFilled = edited(TradingTopics.ORDER_CANCELLED_V1, "\"filledQuantity\": 3", "\"filledQuantity\": -1")

            shouldThrowAny { ContractJson.readEnvelope<OrderCancelledV1>(negativeFilled) }
        }

        test("OrderCancelledV1 은 취소 수량이 0보다 커야 한다") {
            shouldThrow<IllegalArgumentException> { cancelled.payload.copy(cancelledQuantity = Quantity.ZERO) }
        }

        fun level(
            price: Long,
            quantity: Long,
        ): BookLevel = BookLevel(Price(price), Quantity(quantity))

        val bookChanged =
            EventEnvelope.forTopic(
                topic = TradingTopics.BOOK_CHANGED_V1,
                eventId = EventIds.bookChanged(Symbol("TRDA"), EngineSequence(43)),
                occurredAt = at,
                producer = "engine-service",
                payload =
                    BookChangedV1(
                        symbol = Symbol("TRDA"),
                        sequence = EngineSequence(43),
                        bids = listOf(level(12_330, 15), level(12_320, 4)),
                        asks = listOf(level(12_340, 8), level(12_350, 20)),
                    ),
            )

        test("engine.book.changed.v1 직렬화 결과가 스냅샷과 같다") {
            val actual = ContractJson.mapper.readTree(ContractJson.write(bookChanged))
            val expected = ContractJson.mapper.readTree(snapshot(TradingTopics.BOOK_CHANGED_V1))

            actual shouldBe expected
        }

        test("engine.book.changed.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<BookChangedV1>(snapshot(TradingTopics.BOOK_CHANGED_V1)) shouldBe bookChanged
        }

        test("engine.book.changed.v1 은 모르는 필드가 추가돼도 읽는다") {
            val withExtra = edited(TradingTopics.BOOK_CHANGED_V1, "\"bids\":", "\"newField\": \"x\", \"bids\":")

            ContractJson.readEnvelope<BookChangedV1>(withExtra).payload shouldBe bookChanged.payload
        }

        test("engine.book.changed.v1 은 호가 한 줄에 모르는 필드가 있어도 읽는다") {
            val withExtra =
                edited(
                    TradingTopics.BOOK_CHANGED_V1,
                    "{ \"price\": 12330, \"quantity\": 15 }",
                    "{ \"price\": 12330, \"quantity\": 15, \"orders\": 3 }",
                )

            ContractJson.readEnvelope<BookChangedV1>(withExtra).payload shouldBe bookChanged.payload
        }

        test("engine.book.changed.v1 은 빈 쪽을 빈 배열로 읽는다") {
            val emptyBids =
                edited(
                    TradingTopics.BOOK_CHANGED_V1,
                    "[\n      { \"price\": 12330, \"quantity\": 15 },\n      { \"price\": 12320, \"quantity\": 4 }\n    ]",
                    "[]",
                )

            ContractJson.readEnvelope<BookChangedV1>(emptyBids).payload.bids shouldBe emptyList()
        }

        test("engine.book.changed.v1 은 asks 가 빠지면 읽지 못한다") {
            val original = snapshot(TradingTopics.BOOK_CHANGED_V1)
            val withoutAsks = original.replace(Regex(""",\s*"asks": \[[^\]]*\]"""), "")
            withoutAsks shouldNotBe original

            shouldThrowAny { ContractJson.readEnvelope<BookChangedV1>(withoutAsks) }
        }

        test("engine.book.changed.v1 은 bids 가 null 이면 읽지 못한다") {
            val nullBids =
                edited(
                    TradingTopics.BOOK_CHANGED_V1,
                    "[\n      { \"price\": 12330, \"quantity\": 15 },\n      { \"price\": 12320, \"quantity\": 4 }\n    ]",
                    "null",
                )

            shouldThrowAny { ContractJson.readEnvelope<BookChangedV1>(nullBids) }
        }

        test("engine.book.changed.v1 은 호가 수량이 0 이면 읽지 못한다") {
            val zeroLevel =
                edited(TradingTopics.BOOK_CHANGED_V1, "{ \"price\": 12320, \"quantity\": 4 }", "{ \"price\": 12320, \"quantity\": 0 }")

            shouldThrowAny { ContractJson.readEnvelope<BookChangedV1>(zeroLevel) }
        }

        test("engine.book.changed.v1 은 bids 가 높은 가격부터가 아니면 읽지 못한다") {
            val ascendingBids = edited(TradingTopics.BOOK_CHANGED_V1, "\"price\": 12320", "\"price\": 12340")

            shouldThrowAny { ContractJson.readEnvelope<BookChangedV1>(ascendingBids) }
        }

        test("BookChangedV1 은 정렬 · 겹침 · 깊이 · 엇갈림을 검증한다") {
            val valid = bookChanged.payload

            shouldThrow<IllegalArgumentException> { valid.copy(bids = listOf(level(12_320, 4), level(12_330, 15))) }
            shouldThrow<IllegalArgumentException> { valid.copy(bids = listOf(level(12_330, 15), level(12_330, 4))) }
            shouldThrow<IllegalArgumentException> { valid.copy(asks = listOf(level(12_350, 20), level(12_340, 8))) }
            shouldThrow<IllegalArgumentException> { valid.copy(asks = listOf(level(12_330, 8))) }
            shouldThrow<IllegalArgumentException> {
                valid.copy(asks = (1..BookChangedV1.DEPTH + 1).map { level(12_340L + it * 10, 1) })
            }
            valid.copy(bids = emptyList(), asks = emptyList()).bids shouldBe emptyList()
            valid.copy(asks = (1..BookChangedV1.DEPTH).map { level(12_340L + it * 10, 1) }).asks.size shouldBe BookChangedV1.DEPTH
        }

        test("BookChangedV1 의 호가 가격은 가격대 경계를 넘나들어도 된다") {
            BookChangedV1(
                symbol = Symbol("TRDA"),
                sequence = EngineSequence(1),
                bids = listOf(level(1_999, 1), level(1_998, 1)),
                asks = listOf(level(2_000, 1), level(2_005, 1)),
            ).asks.map { it.price } shouldBe listOf(Price(2_000), Price(2_005))
        }
    })
