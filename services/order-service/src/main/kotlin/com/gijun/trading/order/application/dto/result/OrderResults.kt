package com.gijun.trading.order.application.dto.result

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.order.domain.order.enums.OrderStatus

data class PlaceOrderResult(
    val orderId: OrderId,
    val status: OrderStatus,
)
