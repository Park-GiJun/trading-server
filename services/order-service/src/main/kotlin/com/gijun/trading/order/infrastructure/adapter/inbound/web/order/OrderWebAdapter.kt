package com.gijun.trading.order.infrastructure.adapter.inbound.web.order

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.application.dto.command.PlaceOrderCommand
import com.gijun.trading.order.application.port.inbound.PlaceOrderUseCase
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import com.gijun.trading.order.infrastructure.adapter.inbound.web.order.dto.PlaceOrderRequest
import com.gijun.trading.order.infrastructure.adapter.inbound.web.order.dto.PlaceOrderResponse
import com.gijun.trading.order.shared.domain.exception.InvalidOrderException
import com.gijun.trading.shared.web.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/orders", version = "1")
class OrderWebAdapter(
    private val placeOrderUseCase: PlaceOrderUseCase,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    suspend fun placeOrder(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @RequestHeader(IDEMPOTENCY_KEY_HEADER) idempotencyKey: String,
        @RequestBody request: PlaceOrderRequest,
    ): ApiResponse<PlaceOrderResponse> {
        val result = placeOrderUseCase.placeOrder(commandOf(request, userId, idempotencyKey))
        return ApiResponse.ok(PlaceOrderResponse.from(result))
    }

    private fun commandOf(
        request: PlaceOrderRequest,
        userId: String,
        idempotencyKey: String,
    ): PlaceOrderCommand =
        try {
            request.toCommand(UserId(userId), IdempotencyKey(idempotencyKey))
        } catch (e: IllegalArgumentException) {
            throw InvalidOrderException(e.message ?: "요청 값이 올바르지 않다", e)
        }

    private companion object {
        const val USER_ID_HEADER = "X-User-Id"
        const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
    }
}
