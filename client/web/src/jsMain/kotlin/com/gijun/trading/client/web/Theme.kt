package com.gijun.trading.client.web

import com.gijun.trading.client.core.store.ThemeMode
import com.gijun.trading.client.core.store.ThemeStore
import com.gijun.trading.client.web.platform.BrowserStorage
import com.gijun.trading.client.web.platform.BrowserSystem
import com.gijun.trading.client.web.platform.asComposeState
import kotlinx.browser.document

object Theme {
    private val store = ThemeStore(BrowserStorage)
    private val chosen = store.chosen.asComposeState()

    val isDark: Boolean
        get() = (chosen.value ?: if (BrowserSystem.prefersDark) ThemeMode.DARK else ThemeMode.LIGHT) == ThemeMode.DARK

    fun toggle() {
        val next = store.toggle(BrowserSystem.prefersDark)
        document.documentElement?.setAttribute("data-theme", next.stored)
    }
}
