package com.gijun.trading.order.application.dto.command

import com.gijun.trading.contracts.vo.Symbol

data class RecordListingCommand(
    val eventId: String,
    val symbol: Symbol,
)
