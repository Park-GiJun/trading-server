package com.gijun.trading.order.domain.order.enums

enum class OrderStatus {
    PENDING,
    REJECTED,
    OPEN,
    PARTIALLY_FILLED,
    FILLED,
    CANCEL_REQUESTED,
    CANCELLED,
    ;

    fun isTerminal(): Boolean = this == REJECTED || this == FILLED || this == CANCELLED

    fun isCancellable(): Boolean = this == OPEN || this == PARTIALLY_FILLED
}
