package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.domain.listingcopy.enums.ListingCopyStatus
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object ListingCopyTable : Table("listing_copy") {
    val symbol = varchar("symbol", 8)
    val status = enumerationByName<ListingCopyStatus>("status", 16)

    override val primaryKey = PrimaryKey(symbol)

    fun toModel(row: ResultRow): ListingCopyModel = ListingCopyModel(symbol = Symbol(row[symbol]), status = row[status])

    fun assign(
        statement: UpdateBuilder<*>,
        model: ListingCopyModel,
    ) {
        statement[symbol] = model.symbol.value
        statement[status] = model.status
    }
}
