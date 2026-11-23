package com.gijun.trading.stock.infrastructure.adapter.outbound.message.listing

import com.gijun.trading.contracts.ContractJson
import com.gijun.trading.contracts.EventEnvelope
import com.gijun.trading.contracts.EventIds
import com.gijun.trading.contracts.TradingTopics
import com.gijun.trading.contracts.message.ListingListedV1
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxAppender
import com.gijun.trading.stock.application.port.outbound.message.ListingCommandMessagePort
import com.gijun.trading.stock.domain.listing.model.ListingModel
import org.springframework.stereotype.Component

@Component
class ListingCommandMessageAdapter(
    private val outbox: OutboxAppender,
) : ListingCommandMessagePort {
    override suspend fun appendListed(listing: ListingModel) {
        val listedAt = checkNotNull(listing.listedAt) { "상장 시각이 없는 종목은 상장 이벤트를 낼 수 없다: ${listing.symbol}" }
        val envelope =
            EventEnvelope.forTopic(
                topic = TradingTopics.LISTING_LISTED_V1,
                eventId = EventIds.listingListed(listing.symbol),
                occurredAt = listedAt,
                producer = PRODUCER,
                payload =
                    ListingListedV1(
                        symbol = listing.symbol,
                        name = listing.name,
                        tickSize = listing.tickSize,
                        referencePrice = listing.referencePrice,
                        listedAt = listedAt,
                    ),
            )
        outbox.append(
            topic = TradingTopics.LISTING_LISTED_V1,
            key = listing.symbol.value,
            payload = ContractJson.write(envelope),
        )
    }

    private companion object {
        const val PRODUCER = "stock-service"
    }
}
