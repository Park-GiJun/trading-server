package com.gijun.trading.client.contract

object TradingRules {
    const val MAX_ORDER_AMOUNT = 10_000_000_000_000L
    const val BOOK_DEPTH = 10
    private val SYMBOL = Regex("[A-Z0-9]{2,8}")

    fun isSymbol(value: String): Boolean = SYMBOL.matches(value)
}
