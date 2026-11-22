package com.gijun.trading.stock.application.port.inbound

import com.gijun.trading.stock.application.dto.result.ListRegisteredListingsResult

interface ListRegisteredListingsUseCase {
    suspend fun listRegisteredListings(): ListRegisteredListingsResult
}
