package com.gijun.trading.client.web

import com.gijun.trading.client.core.store.SymbolListStore
import com.gijun.trading.client.web.platform.BrowserStorage
import com.gijun.trading.client.web.platform.asComposeState

object Watchlist {
    private val store = SymbolListStore.watchlist(BrowserStorage)
    private val state = store.symbols.asComposeState()

    val symbols: List<String> get() = state.value

    fun contains(symbol: String): Boolean = symbol in symbols

    fun toggle(symbol: String) = store.toggle(symbol)
}

object RecentStocks {
    private val store = SymbolListStore.recent(BrowserStorage)
    private val state = store.symbols.asComposeState()

    val symbols: List<String> get() = state.value

    fun visit(symbol: String) = store.visit(symbol, SymbolListStore.RECENT_LIMIT)
}
