package com.gijun.trading.order.shared.domain.exception

import com.gijun.trading.kernel.exception.ErrorCode

enum class OrderErrorCode : ErrorCode {
    INVALID_ORDER,
    LISTING_NOT_FOUND,
    IDEMPOTENCY_KEY_REUSED,
    ORDER_NOT_FOUND,
    ORDER_NOT_CANCELLABLE,
    ;

    override val code: String get() = name
}
