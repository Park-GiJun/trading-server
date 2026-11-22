package com.gijun.trading.console.model

object SymbolList {
    private val SYMBOL = Regex("[A-Z0-9]{2,8}")
    private const val SEPARATOR = ","

    fun decode(text: String?): List<String> = text.orEmpty().split(SEPARATOR).filter { SYMBOL.matches(it) }.distinct()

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
