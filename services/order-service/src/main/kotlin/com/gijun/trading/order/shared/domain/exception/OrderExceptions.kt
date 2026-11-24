package com.gijun.trading.order.shared.domain.exception

import com.gijun.trading.kernel.exception.ConflictException
import com.gijun.trading.kernel.exception.NotFoundException
import com.gijun.trading.kernel.exception.UnprocessableException
import com.gijun.trading.kernel.exception.ValidationException

class InvalidOrderException(
    reason: String,
    cause: Throwable? = null,
) : ValidationException(
        errorCode = OrderErrorCode.INVALID_ORDER,
        message = "주문이 올바르지 않습니다: $reason",
        cause = cause,
    )

class ListingNotFoundException(
    symbol: String,
) : NotFoundException(
        errorCode = OrderErrorCode.LISTING_NOT_FOUND,
        message = "종목을 찾을 수 없습니다: symbol=$symbol",
    )

class IdempotencyKeyReusedException(
    idempotencyKey: String,
) : UnprocessableException(
        errorCode = OrderErrorCode.IDEMPOTENCY_KEY_REUSED,
        message = "같은 멱등 키로 다른 주문을 보냈습니다: idempotencyKey=$idempotencyKey",
    )

class OrderNotFoundException(
    orderId: String,
) : NotFoundException(
        errorCode = OrderErrorCode.ORDER_NOT_FOUND,
        message = "주문을 찾을 수 없습니다: orderId=$orderId",
    )

class OrderNotCancellableException(
    orderId: String,
    status: String,
) : ConflictException(
        errorCode = OrderErrorCode.ORDER_NOT_CANCELLABLE,
        message = "취소할 수 없는 주문입니다: orderId=$orderId status=$status",
    )
