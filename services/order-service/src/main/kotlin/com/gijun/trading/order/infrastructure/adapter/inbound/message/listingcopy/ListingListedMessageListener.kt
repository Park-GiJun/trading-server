package com.gijun.trading.order.infrastructure.adapter.inbound.message.listingcopy

import com.gijun.trading.contracts.ContractJson
import com.gijun.trading.contracts.EventEnvelope
import com.gijun.trading.contracts.TradingTopics
import com.gijun.trading.contracts.message.ListingListedV1
import com.gijun.trading.order.application.dto.command.RecordListingCommand
import com.gijun.trading.order.application.port.inbound.RecordListingUseCase
import com.gijun.trading.shared.infrastructure.kafka.ContractViolationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.slf4j.MDCContext
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.Acknowledgment
import org.springframework.stereotype.Component
import tools.jackson.core.JacksonException

@Component
class ListingListedMessageListener(
    private val recordListing: RecordListingUseCase,
) {
    @KafkaListener(topics = [TradingTopics.LISTING_LISTED_V1], concurrency = "3")
    fun onListed(
        record: ConsumerRecord<String, String>,
        ack: Acknowledgment,
    ) {
        val envelope = parse(record)
        runBlocking(MDCContext()) {
            recordListing.recordListing(RecordListingCommand(eventId = envelope.eventId, symbol = envelope.payload.symbol))
        }
        ack.acknowledge()
    }

    private fun parse(record: ConsumerRecord<String, String>): EventEnvelope<ListingListedV1> {
        val envelope =
            try {
                ContractJson.readEnvelope<ListingListedV1>(record.value())
            } catch (e: JacksonException) {
                throw ContractViolationException("상장 이벤트를 읽을 수 없다 ${position(record)}", e)
            } catch (e: IllegalArgumentException) {
                throw ContractViolationException("상장 이벤트를 읽을 수 없다 ${position(record)}", e)
            }
        val expected = TradingTopics.eventTypeOf(record.topic())
        if (envelope.eventType != expected) {
            throw ContractViolationException("eventType 이 토픽과 다르다 ${envelope.eventType} != $expected ${position(record)}")
        }
        return envelope
    }

    private fun position(record: ConsumerRecord<String, String>): String =
        "topic=${record.topic()} partition=${record.partition()} offset=${record.offset()}"
}
