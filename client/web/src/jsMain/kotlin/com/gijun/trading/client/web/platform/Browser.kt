package com.gijun.trading.client.web.platform

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import com.gijun.trading.client.core.platform.EpochClock
import com.gijun.trading.client.core.platform.KeyValueStore
import kotlin.js.Date
import kotlinx.browser.localStorage
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

object BrowserStorage : KeyValueStore {
    override fun get(key: String): String? = runCatching { localStorage.getItem(key) }.getOrNull()

    override fun put(
        key: String,
        value: String,
    ) {
        runCatching { localStorage.setItem(key, value) }
    }

    override fun remove(key: String) {
        runCatching { localStorage.removeItem(key) }
    }
}

object BrowserClock : EpochClock {
    override fun nowMillis(): Long = Date.now().toLong()
}

object BrowserSystem {
    val prefersDark: Boolean get() = window.matchMedia("(prefers-color-scheme: dark)").matches
}

private val mirrorScope = CoroutineScope(Dispatchers.Unconfined)

fun <T> StateFlow<T>.asComposeState(): State<T> {
    val state = mutableStateOf(value)
    mirrorScope.launch { collect { state.value = it } }
    return state
}
