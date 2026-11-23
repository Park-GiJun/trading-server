package com.gijun.trading.client.core.model

import com.gijun.trading.client.contract.TradingRules

object SymbolList {
    private const val SEPARATOR = ","

    fun decode(text: String?): List<String> = text.orEmpty().split(SEPARATOR).filter { TradingRules.isSymbol(it) }.distinct()

    fun encode(symbols: List<String>): String = symbols.joinToString(SEPARATOR)

    fun toggled(
        symbols: List<String>,
        symbol: String,
    ): List<String> = if (symbol in symbols) symbols - symbol else symbols + symbol

    fun visited(
        symbols: List<String>,
        symbol: String,
        limit: Int,
    ): List<String> = (listOf(symbol) + (symbols - symbol)).take(limit)
}
