package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.UserId
import java.time.Instant

data class UserRegisteredV1(
    val userId: UserId,
    val registeredAt: Instant,
)
