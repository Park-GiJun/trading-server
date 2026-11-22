package com.gijun.trading.stock.shared.domain.exception

import com.gijun.trading.kernel.exception.NotFoundException

class ListingNotFoundException(
    symbol: String,
) : NotFoundException(
        errorCode = StockErrorCode.LISTING_NOT_FOUND,
        message = "종목을 찾을 수 없습니다: symbol=$symbol",
    )
