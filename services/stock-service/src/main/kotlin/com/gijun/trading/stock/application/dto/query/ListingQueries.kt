package com.gijun.trading.stock.application.dto.query

import com.gijun.trading.contracts.vo.Symbol

data class GetListingQuery(
    val symbol: Symbol,
)
