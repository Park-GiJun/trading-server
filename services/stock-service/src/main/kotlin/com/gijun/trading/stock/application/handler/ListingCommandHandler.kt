package com.gijun.trading.stock.application.handler

import com.gijun.trading.shared.application.port.outbound.TransactionPort
import com.gijun.trading.stock.application.dto.result.ListRegisteredListingsResult
import com.gijun.trading.stock.application.port.inbound.ListRegisteredListingsUseCase
import com.gijun.trading.stock.application.port.outbound.message.ListingCommandMessagePort
import com.gijun.trading.stock.application.port.outbound.persistence.ListingCommandPersistencePort
import com.gijun.trading.stock.application.port.outbound.persistence.ListingListedApplyResult
import com.gijun.trading.stock.application.port.outbound.persistence.ListingQueryPersistencePort
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import com.gijun.trading.stock.domain.listing.model.ListingModel
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Clock
import org.springframework.stereotype.Service

private val log = KotlinLogging.logger {}

@Service
class ListingCommandHandler(
    private val transactions: TransactionPort,
    private val listings: ListingCommandPersistencePort,
    private val listingQuery: ListingQueryPersistencePort,
    private val messages: ListingCommandMessagePort,
    private val clock: Clock,
) : ListRegisteredListingsUseCase {
    override suspend fun listRegisteredListings(): ListRegisteredListingsResult {
        val registered = transactions.read { listingQuery.findAllByStatus(ListingStatus.REGISTERED) }
        val listed = registered.mapNotNull { list(it) }
        return ListRegisteredListingsResult(listedSymbols = listed.map { it.symbol })
    }

    private suspend fun list(registered: ListingModel): ListingModel? {
        val listed = registered.list(clock.instant())
        val applied =
            transactions.write {
                when (listings.applyListed(listed)) {
                    ListingListedApplyResult.Applied -> {
                        messages.appendListed(listed)
                        true
                    }

                    ListingListedApplyResult.NotRegistered -> {
                        false
                    }
                }
            }
        if (!applied) return null
        log.info { "종목 상장 symbol=${listed.symbol} listedAt=${listed.listedAt}" }
        return listed
    }
}
