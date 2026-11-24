package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.holding

import com.gijun.trading.account.domain.holding.model.HoldingModel
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object HoldingTable : Table("holding") {
    val userId = varchar("user_id", 36)
    val symbol = varchar("symbol", 8)
    val availableQuantity = long("available_quantity")
    val reservedQuantity = long("reserved_quantity")
    val costBasis = long("cost_basis")

    override val primaryKey = PrimaryKey(userId, symbol)

    fun toModel(row: ResultRow): HoldingModel =
        HoldingModel(
            userId = UserId(row[userId]),
            symbol = Symbol(row[symbol]),
            availableQuantity = Quantity(row[availableQuantity]),
            reservedQuantity = Quantity(row[reservedQuantity]),
            costBasis = Amount(row[costBasis]),
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: HoldingModel,
    ) {
        statement[userId] = model.userId.value
        statement[symbol] = model.symbol.value
        assignBalance(statement, model)
    }

    fun assignBalance(
        statement: UpdateBuilder<*>,
        model: HoldingModel,
    ) {
        statement[availableQuantity] = model.availableQuantity.value
        statement[reservedQuantity] = model.reservedQuantity.value
        statement[costBasis] = model.costBasis.value
    }
}
