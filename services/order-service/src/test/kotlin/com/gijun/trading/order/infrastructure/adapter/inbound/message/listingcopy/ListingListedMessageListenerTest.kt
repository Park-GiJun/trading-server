package com.gijun.trading.order.infrastructure.adapter.inbound.message.listingcopy

import com.gijun.trading.contracts.ContractJson
import com.gijun.trading.contracts.EventEnvelope
import com.gijun.trading.contracts.TradingTopics
import com.gijun.trading.contracts.message.ListingListedV1
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.application.dto.command.RecordListingCommand
import com.gijun.trading.order.application.port.inbound.RecordListingUseCase
import com.gijun.trading.shared.infrastructure.kafka.ContractViolationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import java.time.Instant
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.kafka.support.Acknowledgment

private class RecordingUseCase(
    private val failure: Throwable? = null,
) : RecordListingUseCase {
    val commands = mutableListOf<RecordListingCommand>()

    override suspend fun recordListing(command: RecordListingCommand) {
        failure?.let { throw it }
        commands += command
    }
}

private class CountingAck : Acknowledgment {
    var count = 0

    override fun acknowledge() {
        count += 1
    }
}

class ListingListedMessageListenerTest :
    FunSpec({
        val validJson =
            ContractJson.write(
                EventEnvelope.forTopic(
                    topic = TradingTopics.LISTING_LISTED_V1,
                    eventId = "listing-listed:TRDA",
                    occurredAt = Instant.EPOCH,
                    producer = "stock-service",
                    payload =
                        ListingListedV1(
                            symbol = Symbol("TRDA"),
                            name = "트레이다",
                            referencePrice = Price(12_340),
                            listedAt = Instant.EPOCH,
                        ),
                ),
            )

        fun record(value: String): ConsumerRecord<String, String> = ConsumerRecord(TradingTopics.LISTING_LISTED_V1, 0, 0L, "TRDA", value)

        test("정상 상장 이벤트는 eventId 와 symbol 로 커맨드를 만들고 처리 뒤 ack 한다") {
            val useCase = RecordingUseCase()
            val ack = CountingAck()

            ListingListedMessageListener(useCase).onListed(record(validJson), ack)

            useCase.commands shouldBe listOf(RecordListingCommand(eventId = "listing-listed:TRDA", symbol = Symbol("TRDA")))
            ack.count shouldBe 1
        }

        context("계약을 어긴 레코드는 ContractViolationException 이고 처리도 ack 도 하지 않는다") {
            withData(
                nameFn = { it.first },
                "깨진 JSON" to "{not json",
                "빈 name" to validJson.replace("\"트레이다\"", "\"\""),
                "호가 단위에 맞지 않는 referencePrice" to validJson.replace("12340", "12343"),
                "소문자 symbol" to validJson.replace("\"TRDA\"", "\"trda\""),
                "토픽과 다른 eventType" to validJson.replace("stock.listing.listed", "stock.listing.delisted"),
            ) { (_, value) ->
                val useCase = RecordingUseCase()
                val ack = CountingAck()

                shouldThrow<ContractViolationException> {
                    ListingListedMessageListener(useCase).onListed(record(value), ack)
                }

                useCase.commands.shouldBeEmpty()
                ack.count shouldBe 0
            }
        }

        test("처리 중 오류는 감싸지 않고 그대로 던지며 ack 하지 않는다") {
            val failure = IllegalStateException("db down")
            val ack = CountingAck()

            val thrown =
                shouldThrow<IllegalStateException> {
                    ListingListedMessageListener(RecordingUseCase(failure)).onListed(record(validJson), ack)
                }

            thrown shouldBeSameInstanceAs failure
            ack.count shouldBe 0
        }
    })
