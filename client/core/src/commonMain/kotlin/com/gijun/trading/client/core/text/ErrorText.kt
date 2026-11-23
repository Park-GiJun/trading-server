package com.gijun.trading.client.core.text

import com.gijun.trading.client.contract.ApiErrorCode
import com.gijun.trading.client.contract.HoldRejectReason
import com.gijun.trading.client.core.api.ApiException

object ErrorText {
    const val UNKNOWN = "요청을 처리하지 못했습니다. 잠시 뒤 다시 시도해 주세요"

    fun of(error: Throwable): String =
        when (error) {
            is ApiException -> error.message.ifBlank { of(error.errorCode) }
            else -> UNKNOWN
        }

    fun of(code: ApiErrorCode?): String =
        when (code) {
            ApiErrorCode.INVALID_SIGNUP -> "가입 정보의 형식이 올바르지 않습니다"
            ApiErrorCode.EMAIL_TAKEN -> "이미 가입한 이메일입니다"
            ApiErrorCode.INVALID_CREDENTIALS -> "이메일 또는 비밀번호가 맞지 않습니다"
            ApiErrorCode.ACCOUNT_NOT_OPENED -> "계좌가 아직 열리지 않았습니다. 잠시 뒤 다시 확인해 주세요"
            ApiErrorCode.INVALID_ORDER -> "주문 내용이 올바르지 않습니다"
            ApiErrorCode.LISTING_NOT_FOUND -> "종목을 찾을 수 없습니다"
            ApiErrorCode.IDEMPOTENCY_KEY_REUSED -> "같은 주문을 다른 내용으로 다시 보냈습니다"
            ApiErrorCode.ORDER_NOT_FOUND -> "주문을 찾을 수 없습니다"
            ApiErrorCode.ORDER_NOT_CANCELLABLE -> "지금은 취소할 수 없는 주문입니다"
            ApiErrorCode.UNAUTHORIZED -> "로그인이 필요합니다"
            ApiErrorCode.FORBIDDEN -> "권한이 없습니다"
            ApiErrorCode.BAD_REQUEST,
            ApiErrorCode.NOT_FOUND,
            ApiErrorCode.METHOD_NOT_ALLOWED,
            ApiErrorCode.NOT_ACCEPTABLE,
            ApiErrorCode.UNSUPPORTED_MEDIA_TYPE,
            ApiErrorCode.INTERNAL_ERROR,
            null,
            -> UNKNOWN
        }

    fun reject(reason: String?): String =
        when (HoldRejectReason.of(reason)) {
            HoldRejectReason.INSUFFICIENT_CASH -> "주문 가능 현금이 부족해 주문이 거절됐습니다"
            HoldRejectReason.INSUFFICIENT_QUANTITY -> "주문 가능 수량이 부족해 주문이 거절됐습니다"
            HoldRejectReason.ACCOUNT_NOT_OPENED -> "계좌가 아직 열리지 않아 주문이 거절됐습니다"
            null -> "주문이 거절됐습니다"
        }
}
