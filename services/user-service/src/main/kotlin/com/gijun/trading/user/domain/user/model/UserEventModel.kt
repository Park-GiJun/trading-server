package com.gijun.trading.user.domain.user.model

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.user.domain.user.enums.UserEventType
import com.gijun.trading.user.domain.user.vo.UserEventSeq
import java.time.Instant

data class UserEventModel(
    val userId: UserId,
    val seq: UserEventSeq,
    val eventType: UserEventType,
    val occurredAt: Instant,
) {
    companion object {
        fun registered(user: UserModel): UserEventModel =
            UserEventModel(
                userId = user.userId,
                seq = UserEventSeq.FIRST,
                eventType = UserEventType.REGISTERED,
                occurredAt = user.createdAt,
            )

        fun suspended(
            userId: UserId,
            seq: UserEventSeq,
            now: Instant,
        ): UserEventModel = UserEventModel(userId = userId, seq = seq, eventType = UserEventType.SUSPENDED, occurredAt = now)
    }
}
