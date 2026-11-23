package com.gijun.trading.client.contract

enum class HoldRejectReason {
    INSUFFICIENT_CASH,
    INSUFFICIENT_QUANTITY,
    ACCOUNT_NOT_OPENED,
    ;

    companion object {
        fun of(reason: String?): HoldRejectReason? = entries.firstOrNull { it.name == reason }
    }
}
