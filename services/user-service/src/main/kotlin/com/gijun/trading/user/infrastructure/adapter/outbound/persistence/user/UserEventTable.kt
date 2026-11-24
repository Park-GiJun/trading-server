package com.gijun.trading.user.infrastructure.adapter.outbound.persistence.user

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.shared.infrastructure.persistence.instant
import com.gijun.trading.user.domain.user.enums.UserEventType
import com.gijun.trading.user.domain.user.model.UserEventModel
import com.gijun.trading.user.domain.user.vo.UserEventSeq
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object UserEventTable : Table("user_event") {
    val userId = varchar("user_id", 36)
    val seq = long("seq")
    val eventType = enumerationByName<UserEventType>("event_type", 16)
    val occurredAt = instant("occurred_at")

    override val primaryKey = PrimaryKey(userId, seq)

    fun toModel(row: ResultRow): UserEventModel =
        UserEventModel(
            userId = UserId(row[userId]),
            seq = UserEventSeq(row[seq]),
            eventType = row[eventType],
            occurredAt = row[occurredAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: UserEventModel,
    ) {
        statement[userId] = model.userId.value
        statement[seq] = model.seq.value
        statement[eventType] = model.eventType
        statement[occurredAt] = model.occurredAt
    }
}
