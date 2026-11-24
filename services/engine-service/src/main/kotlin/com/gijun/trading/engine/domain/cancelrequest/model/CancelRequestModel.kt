package com.gijun.trading.engine.domain.cancelrequest.model

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Symbol
import java.time.Instant

data class CancelRequestModel(
    val orderId: OrderId,
    val symbol: Symbol,
    val requestedAt: Instant,
)
