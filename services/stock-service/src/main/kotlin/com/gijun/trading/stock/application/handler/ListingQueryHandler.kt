package com.gijun.trading.stock.application.handler

import com.gijun.trading.shared.application.port.outbound.TransactionPort
import com.gijun.trading.stock.application.dto.query.GetListingQuery
import com.gijun.trading.stock.application.dto.result.ListingResult
import com.gijun.trading.stock.application.port.inbound.GetListingUseCase
import com.gijun.trading.stock.application.port.inbound.GetListingsUseCase
import com.gijun.trading.stock.application.port.outbound.persistence.ListingQueryPersistencePort
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import com.gijun.trading.stock.shared.domain.exception.ListingNotFoundException
import org.springframework.stereotype.Service

@Service
class ListingQueryHandler(
    private val transactions: TransactionPort,
    private val listings: ListingQueryPersistencePort,
) : GetListingsUseCase,
    GetListingUseCase {
    override suspend fun getListings(): List<ListingResult> =
        transactions.read { listings.findAllByStatus(ListingStatus.LISTED) }.map(ListingResult::from)

    override suspend fun getListing(query: GetListingQuery): ListingResult {
        val listing =
            transactions
                .read { listings.findBySymbol(query.symbol) }
                ?.takeIf { it.isTradable() }
                ?: throw ListingNotFoundException(query.symbol.value)
        return ListingResult.from(listing)
    }
}
