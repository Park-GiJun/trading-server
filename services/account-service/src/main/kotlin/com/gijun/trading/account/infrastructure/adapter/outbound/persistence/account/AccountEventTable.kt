package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.account

import com.gijun.trading.account.domain.account.enums.AccountEventType
import com.gijun.trading.account.domain.account.model.AccountEventModel
import com.gijun.trading.account.domain.account.vo.AccountEventSeq
import com.gijun.trading.account.domain.account.vo.CashDelta
import com.gijun.trading.account.domain.account.vo.QuantityDelta
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object AccountEventTable : Table("account_event") {
    val userId = varchar("user_id", 36)
    val seq = long("seq")
    val eventType = enumerationByName<AccountEventType>("event_type", 16)
    val cashDelta = long("cash_delta")
    val symbol = varchar("symbol", 8).nullable()
    val quantityDelta = long("quantity_delta")
    val refId = varchar("ref_id", AccountEventModel.MAX_REF_ID_LENGTH)
    val occurredAt = instant("occurred_at")

    override val primaryKey = PrimaryKey(userId, seq)

    fun toModel(row: ResultRow): AccountEventModel =
        AccountEventModel(
            userId = UserId(row[userId]),
            seq = AccountEventSeq(row[seq]),
            eventType = row[eventType],
            cashDelta = CashDelta(row[cashDelta]),
            symbol = row[symbol]?.let(::Symbol),
            quantityDelta = QuantityDelta(row[quantityDelta]),
            refId = row[refId],
            occurredAt = row[occurredAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: AccountEventModel,
    ) {
        statement[userId] = model.userId.value
        statement[seq] = model.seq.value
        statement[eventType] = model.eventType
        statement[cashDelta] = model.cashDelta.value
        statement[symbol] = model.symbol?.value
        statement[quantityDelta] = model.quantityDelta.value
        statement[refId] = model.refId
        statement[occurredAt] = model.occurredAt
    }
}
