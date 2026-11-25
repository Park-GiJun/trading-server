package com.gijun.trading.order.application.port.inbound

import com.gijun.trading.order.application.dto.command.PlaceOrderCommand
import com.gijun.trading.order.application.dto.result.PlaceOrderResult

interface PlaceOrderUseCase {
    suspend fun placeOrder(command: PlaceOrderCommand): PlaceOrderResult
}
