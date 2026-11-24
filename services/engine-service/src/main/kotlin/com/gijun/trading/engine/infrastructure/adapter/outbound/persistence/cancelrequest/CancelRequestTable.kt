package com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.cancelrequest

import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.engine.domain.cancelrequest.model.CancelRequestModel
import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object CancelRequestTable : Table("cancel_request") {
    val orderId = varchar("order_id", 36)
    val symbol = varchar("symbol", 8)
    val requestedAt = instant("requested_at")

    override val primaryKey = PrimaryKey(orderId)

    fun toModel(row: ResultRow): CancelRequestModel =
        CancelRequestModel(
            orderId = OrderId(row[orderId]),
            symbol = Symbol(row[symbol]),
            requestedAt = row[requestedAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: CancelRequestModel,
    ) {
        statement[orderId] = model.orderId.value
        statement[symbol] = model.symbol.value
        statement[requestedAt] = model.requestedAt
    }
}
