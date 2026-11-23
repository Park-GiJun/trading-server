package com.gijun.trading.client.core.store

import com.gijun.trading.client.core.model.SymbolList
import com.gijun.trading.client.core.platform.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SymbolListStore(
    private val storage: KeyValueStore,
    private val key: String,
) {
    private val current = MutableStateFlow(SymbolList.decode(storage.get(key)))

    val symbols: StateFlow<List<String>> = current.asStateFlow()

    operator fun contains(symbol: String): Boolean = symbol in current.value

    fun toggle(symbol: String) {
        update(SymbolList.toggled(current.value, symbol))
    }

    fun visit(
        symbol: String,
        limit: Int,
    ) {
        update(SymbolList.visited(current.value, symbol, limit))
    }

    private fun update(next: List<String>) {
        if (next == current.value) return
        storage.put(key, SymbolList.encode(next))
        current.value = next
    }

    companion object {
        const val RECENT_LIMIT = 5

        fun watchlist(storage: KeyValueStore): SymbolListStore = SymbolListStore(storage, StorageKeys.WATCHLIST)

        fun recent(storage: KeyValueStore): SymbolListStore = SymbolListStore(storage, StorageKeys.RECENT)
    }
}
