package com.gijun.trading.account.shared.domain.exception

import com.gijun.trading.kernel.exception.ErrorCode

enum class AccountErrorCode : ErrorCode {
    ACCOUNT_NOT_OPENED,
    ;

    override val code: String get() = name
}
