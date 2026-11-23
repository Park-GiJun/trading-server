package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.HoldRejectReason
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.UserId

data class HoldRejectedV1(
    val orderId: OrderId,
    val userId: UserId,
    val reason: HoldRejectReason,
)
