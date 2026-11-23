package com.gijun.trading.client.core.store

import com.gijun.trading.client.core.platform.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(
    val stored: String,
) {
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        fun of(stored: String?): ThemeMode? = entries.firstOrNull { it.stored == stored }
    }
}

class ThemeStore(
    private val storage: KeyValueStore,
) {
    private val current = MutableStateFlow(ThemeMode.of(storage.get(StorageKeys.THEME)))

    val chosen: StateFlow<ThemeMode?> = current.asStateFlow()

    fun resolved(systemDark: Boolean): ThemeMode = current.value ?: if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT

    fun toggle(systemDark: Boolean): ThemeMode {
        val next = if (resolved(systemDark) == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        storage.put(StorageKeys.THEME, next.stored)
        current.value = next
        return next
    }
}
