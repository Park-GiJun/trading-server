package com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.symbolsequence

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.engine.domain.symbolsequence.model.SymbolSequenceModel
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object SymbolSequenceTable : Table("symbol_sequence") {
    val symbol = varchar("symbol", 8)
    val lastSequence = long("last_sequence")

    override val primaryKey = PrimaryKey(symbol)

    fun toModel(row: ResultRow): SymbolSequenceModel =
        SymbolSequenceModel(symbol = Symbol(row[symbol]), lastSequence = EngineSequence(row[lastSequence]))

    fun assign(
        statement: UpdateBuilder<*>,
        model: SymbolSequenceModel,
    ) {
        statement[symbol] = model.symbol.value
        assignLastSequence(statement, model)
    }

    fun assignLastSequence(
        statement: UpdateBuilder<*>,
        model: SymbolSequenceModel,
    ) {
        statement[lastSequence] = model.lastSequence.value
    }
}
