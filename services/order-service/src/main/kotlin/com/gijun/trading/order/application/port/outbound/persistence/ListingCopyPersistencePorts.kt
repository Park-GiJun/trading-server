package com.gijun.trading.order.application.port.outbound.persistence

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel

interface ListingCopyQueryPersistencePort {
    suspend fun findBySymbol(symbol: Symbol): ListingCopyModel?
}

interface ListingCopyCommandPersistencePort {
    suspend fun upsert(model: ListingCopyModel)
}
