package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.listing

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TickSize
import com.gijun.trading.shared.infrastructure.persistence.instant
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import com.gijun.trading.stock.domain.listing.model.ListingModel
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object ListingTable : Table("listing") {
    val symbol = varchar("symbol", 8)
    val name = varchar("name", 100)
    val tickSize = long("tick_size")
    val referencePrice = long("reference_price")
    val status = enumerationByName<ListingStatus>("status", 16)
    val listedAt = instant("listed_at").nullable()
    val imagePath = varchar("image_path", 200).nullable()

    override val primaryKey = PrimaryKey(symbol)

    fun toModel(row: ResultRow): ListingModel =
        ListingModel(
            symbol = Symbol(row[symbol]),
            name = row[name],
            tickSize = TickSize(row[tickSize]),
            referencePrice = Price(row[referencePrice]),
            status = row[status],
            listedAt = row[listedAt],
            imagePath = row[imagePath],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: ListingModel,
    ) {
        statement[symbol] = model.symbol.value
        statement[name] = model.name
        statement[tickSize] = model.tickSize.value
        statement[referencePrice] = model.referencePrice.value
        statement[imagePath] = model.imagePath
        assignStatus(statement, model)
    }

    fun assignStatus(
        statement: UpdateBuilder<*>,
        model: ListingModel,
    ) {
        statement[status] = model.status
        statement[listedAt] = model.listedAt
    }
}
