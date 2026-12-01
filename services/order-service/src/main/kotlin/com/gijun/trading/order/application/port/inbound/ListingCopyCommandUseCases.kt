package com.gijun.trading.order.application.port.inbound

import com.gijun.trading.order.application.dto.command.RecordListingCommand

interface RecordListingUseCase {
    suspend fun recordListing(command: RecordListingCommand)
}
