package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.listingcopy

import com.gijun.trading.account.domain.listingcopy.model.ListingCopyModel
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object ListingCopyTable : Table("listing_copy") {
    val symbol = varchar("symbol", 8)
    val referencePrice = long("reference_price")
    val listedAt = instant("listed_at")

    override val primaryKey = PrimaryKey(symbol)

    fun toModel(row: ResultRow): ListingCopyModel =
        ListingCopyModel(
            symbol = Symbol(row[symbol]),
            referencePrice = Price(row[referencePrice]),
            listedAt = row[listedAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: ListingCopyModel,
    ) {
        statement[symbol] = model.symbol.value
        statement[referencePrice] = model.referencePrice.value
        statement[listedAt] = model.listedAt
    }
}
