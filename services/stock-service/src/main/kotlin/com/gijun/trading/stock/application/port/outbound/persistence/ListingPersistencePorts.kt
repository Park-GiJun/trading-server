package com.gijun.trading.stock.application.port.outbound.persistence

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import com.gijun.trading.stock.domain.listing.model.ListingModel

sealed interface ListingListedApplyResult {
    data object Applied : ListingListedApplyResult

    data object NotRegistered : ListingListedApplyResult
}

interface ListingCommandPersistencePort {
    suspend fun applyListed(listing: ListingModel): ListingListedApplyResult
}

interface ListingQueryPersistencePort {
    suspend fun findBySymbol(symbol: Symbol): ListingModel?

    suspend fun findAllByStatus(status: ListingStatus): List<ListingModel>
}
