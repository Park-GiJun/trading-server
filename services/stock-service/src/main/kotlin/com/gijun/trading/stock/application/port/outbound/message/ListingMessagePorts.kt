package com.gijun.trading.stock.application.port.outbound.message

import com.gijun.trading.stock.domain.listing.model.ListingModel

interface ListingCommandMessagePort {
    suspend fun appendListed(listing: ListingModel)
}
