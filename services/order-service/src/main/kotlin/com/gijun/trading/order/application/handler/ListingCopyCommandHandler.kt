package com.gijun.trading.order.application.handler

import com.gijun.trading.order.application.dto.command.RecordListingCommand
import com.gijun.trading.order.application.port.inbound.RecordListingUseCase
import com.gijun.trading.order.application.port.outbound.persistence.ListingCopyCommandPersistencePort
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel
import com.gijun.trading.shared.application.port.outbound.ProcessedEventPersistencePort
import com.gijun.trading.shared.application.port.outbound.TransactionPort
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

private val log = KotlinLogging.logger {}

@Service
class ListingCopyCommandHandler(
    private val transactions: TransactionPort,
    private val processedEvents: ProcessedEventPersistencePort,
    private val listingCopies: ListingCopyCommandPersistencePort,
) : RecordListingUseCase {
    override suspend fun recordListing(command: RecordListingCommand) {
        val recorded =
            transactions.write {
                if (!processedEvents.markProcessed(CONSUMER, command.eventId)) return@write false
                listingCopies.upsert(ListingCopyModel.listed(command.symbol))
                true
            }
        if (recorded) {
            log.info { "종목 사본 반영 symbol=${command.symbol} eventId=${command.eventId}" }
        } else {
            log.info { "이미 처리한 상장 이벤트 건너뜀 symbol=${command.symbol} eventId=${command.eventId}" }
        }
    }

    companion object {
        const val CONSUMER = "order-service.listing-listed"
    }
}
