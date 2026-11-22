package com.gijun.trading.console

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.trading.console.model.SymbolList
import kotlinx.browser.localStorage

object Watchlist {
    private const val STORAGE_KEY = "trading-watchlist"

    var symbols by mutableStateOf(readSymbols(STORAGE_KEY))
        private set

    fun contains(symbol: String): Boolean = symbol in symbols

    fun toggle(symbol: String) {
        symbols = SymbolList.toggled(symbols, symbol)
        writeSymbols(STORAGE_KEY, symbols)
    }
}

object RecentStocks {
    private const val STORAGE_KEY = "trading-recent"
    private const val LIMIT = 5

    var symbols by mutableStateOf(readSymbols(STORAGE_KEY))
        private set

    fun visit(symbol: String) {
        val next = SymbolList.visited(symbols, symbol, LIMIT)
        if (next == symbols) return
        symbols = next
        writeSymbols(STORAGE_KEY, next)
    }
}

private fun readSymbols(key: String): List<String> = SymbolList.decode(runCatching { localStorage.getItem(key) }.getOrNull())

private fun writeSymbols(
    key: String,
    symbols: List<String>,
) {
    runCatching { localStorage.setItem(key, SymbolList.encode(symbols)) }
}
