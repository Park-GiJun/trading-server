package com.gijun.trading.client.web

import com.gijun.trading.client.core.api.TradingApi
import com.gijun.trading.client.demo.DemoRuntime
import com.gijun.trading.client.web.platform.BrowserClock
import com.gijun.trading.client.web.platform.BrowserStorage
import com.gijun.trading.client.web.platform.asComposeState
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

object Backend {
    const val DEMO_MODE = true

    private val scope = MainScope()
    private val runtime = DemoRuntime(BrowserStorage, BrowserClock)
    private val versionState = runtime.version.asComposeState()

    val version: Long get() = versionState.value

    val api: TradingApi get() = runtime.api

    fun start() {
        scope.launch { runtime.run() }
    }

    fun reset() {
        runtime.reset()
        window.location.reload()
    }
}
