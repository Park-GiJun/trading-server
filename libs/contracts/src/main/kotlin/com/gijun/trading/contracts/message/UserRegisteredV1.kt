package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.UserId
import java.time.Instant

data class UserRegisteredV1(
    val userId: UserId,
    val registeredAt: Instant,
) {
    companion object {
        private const val EVENT_ID_PREFIX = "user-registered:"

        fun eventIdOf(userId: UserId): String = EVENT_ID_PREFIX + userId.value
    }
}
