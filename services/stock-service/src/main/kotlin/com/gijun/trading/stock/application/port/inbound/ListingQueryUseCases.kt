package com.gijun.trading.stock.application.port.inbound

import com.gijun.trading.stock.application.dto.query.GetListingQuery
import com.gijun.trading.stock.application.dto.result.ListingResult

interface GetListingsUseCase {
    suspend fun getListings(): List<ListingResult>
}

interface GetListingUseCase {
    suspend fun getListing(query: GetListingQuery): ListingResult
}
