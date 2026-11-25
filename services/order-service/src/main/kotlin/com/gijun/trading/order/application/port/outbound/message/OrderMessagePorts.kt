package com.gijun.trading.order.application.port.outbound.message

import com.gijun.trading.order.domain.order.model.OrderModel

interface OrderCommandMessagePort {
    suspend fun appendPlaced(order: OrderModel)
}
