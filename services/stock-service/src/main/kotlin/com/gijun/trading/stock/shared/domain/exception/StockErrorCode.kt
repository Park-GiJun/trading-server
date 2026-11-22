package com.gijun.trading.stock.shared.domain.exception

import com.gijun.trading.kernel.exception.ErrorCode

enum class StockErrorCode : ErrorCode {
    LISTING_NOT_FOUND,
    ;

    override val code: String get() = name
}
