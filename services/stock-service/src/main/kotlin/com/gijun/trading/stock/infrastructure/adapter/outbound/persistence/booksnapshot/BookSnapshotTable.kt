package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.booksnapshot

import com.gijun.trading.contracts.ContractJson
import com.gijun.trading.contracts.vo.BookLevel
import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.infrastructure.persistence.jsonbOf
import com.gijun.trading.stock.domain.booksnapshot.model.BookSnapshotModel
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object BookSnapshotTable : Table("book_snapshot") {
    val symbol = varchar("symbol", 8)
    val sequence = long("sequence")
    val bids = jsonbOf<List<BookLevel>>("bids", ContractJson.mapper)
    val asks = jsonbOf<List<BookLevel>>("asks", ContractJson.mapper)

    override val primaryKey = PrimaryKey(symbol)

    fun toModel(row: ResultRow): BookSnapshotModel =
        BookSnapshotModel(
            symbol = Symbol(row[symbol]),
            sequence = EngineSequence(row[sequence]),
            bids = row[bids],
            asks = row[asks],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: BookSnapshotModel,
    ) {
        statement[symbol] = model.symbol.value
        assignLevels(statement, model)
    }

    fun assignLevels(
        statement: UpdateBuilder<*>,
        model: BookSnapshotModel,
    ) {
        statement[sequence] = model.sequence.value
        statement[bids] = model.bids
        statement[asks] = model.asks
    }
}
