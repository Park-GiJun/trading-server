package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Symbol
import java.time.Instant

data class CancelRequestedV1(
    val orderId: OrderId,
    val symbol: Symbol,
    val requestedAt: Instant,
)
