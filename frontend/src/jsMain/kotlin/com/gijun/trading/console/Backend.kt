package com.gijun.trading.console

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.trading.console.api.DemoTradingApi
import com.gijun.trading.console.api.TradingApi
import com.gijun.trading.console.demo.DemoExchange
import com.gijun.trading.console.demo.DemoSnapshot
import kotlinx.browser.localStorage
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.js.Date

object Backend {
    const val DEMO_MODE = true
    private const val DEMO_SEED = 20_261_122
    private const val TICK_MILLIS = 1_000L
    private const val STORAGE_KEY = "trading-demo-state"

    private val scope = MainScope()
    private val exchange = DemoExchange(DEMO_SEED, Date.now().toLong(), stored())
    private var savedRevision = exchange.revision

    var version by mutableStateOf(0)
        private set

    val api: TradingApi =
        DemoTradingApi(exchange) {
            save()
            version += 1
        }

    fun start() {
        scope.launch {
            while (true) {
                delay(TICK_MILLIS)
                exchange.tick(Date.now().toLong())
                save()
                version += 1
            }
        }
    }

    fun reset() {
        runCatching { localStorage.removeItem(STORAGE_KEY) }
        window.location.reload()
    }

    private fun stored(): DemoSnapshot? = DemoSnapshot.decode(runCatching { localStorage.getItem(STORAGE_KEY) }.getOrNull())

    private fun save() {
        if (exchange.revision == savedRevision) return
        savedRevision = exchange.revision
        runCatching { localStorage.setItem(STORAGE_KEY, DemoSnapshot.encode(exchange.snapshot())) }
    }
}
