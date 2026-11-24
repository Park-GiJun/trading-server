package com.gijun.trading.engine.domain.symbolsequence.model

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Symbol

data class SymbolSequenceModel(
    val symbol: Symbol,
    val lastSequence: EngineSequence,
) {
    fun nextSequence(): EngineSequence = lastSequence.next()

    fun advanceTo(used: EngineSequence): SymbolSequenceModel {
        require(used > lastSequence) { "시퀀스는 늘어나기만 한다: $symbol $lastSequence -> $used" }
        return copy(lastSequence = used)
    }

    companion object {
        fun nextOf(current: SymbolSequenceModel?): EngineSequence = current?.nextSequence() ?: EngineSequence.FIRST

        fun started(
            symbol: Symbol,
            used: EngineSequence,
        ): SymbolSequenceModel = SymbolSequenceModel(symbol = symbol, lastSequence = used)
    }
}
