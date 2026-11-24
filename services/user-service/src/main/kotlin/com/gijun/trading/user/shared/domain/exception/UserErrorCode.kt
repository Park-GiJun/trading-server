package com.gijun.trading.user.shared.domain.exception

import com.gijun.trading.kernel.exception.ErrorCode

enum class UserErrorCode : ErrorCode {
    INVALID_SIGNUP,
    EMAIL_TAKEN,
    INVALID_CREDENTIALS,
    ;

    override val code: String get() = name
}
