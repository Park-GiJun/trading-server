package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.account

import com.gijun.trading.account.domain.account.model.AccountModel
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object AccountTable : Table("account") {
    val userId = varchar("user_id", 36)
    val availableCash = long("available_cash")
    val reservedCash = long("reserved_cash")
    val openedAt = instant("opened_at")
    val version = long("version")

    override val primaryKey = PrimaryKey(userId)

    fun toModel(row: ResultRow): AccountModel =
        AccountModel(
            userId = UserId(row[userId]),
            availableCash = Amount(row[availableCash]),
            reservedCash = Amount(row[reservedCash]),
            openedAt = row[openedAt],
            version = row[version],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: AccountModel,
    ) {
        statement[userId] = model.userId.value
        statement[openedAt] = model.openedAt
        assignBalance(statement, model)
    }

    fun assignBalance(
        statement: UpdateBuilder<*>,
        model: AccountModel,
    ) {
        statement[availableCash] = model.availableCash.value
        statement[reservedCash] = model.reservedCash.value
        statement[version] = model.version
    }
}
