package com.gijun.trading.client.contract

enum class ApiErrorCode {
    INVALID_SIGNUP,
    EMAIL_TAKEN,
    INVALID_CREDENTIALS,
    ACCOUNT_NOT_OPENED,
    INVALID_ORDER,
    LISTING_NOT_FOUND,
    IDEMPOTENCY_KEY_REUSED,
    ORDER_NOT_FOUND,
    ORDER_NOT_CANCELLABLE,
    BAD_REQUEST,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    METHOD_NOT_ALLOWED,
    NOT_ACCEPTABLE,
    UNSUPPORTED_MEDIA_TYPE,
    INTERNAL_ERROR,
    ;

    companion object {
        fun of(code: String?): ApiErrorCode? = entries.firstOrNull { it.name == code }
    }
}
