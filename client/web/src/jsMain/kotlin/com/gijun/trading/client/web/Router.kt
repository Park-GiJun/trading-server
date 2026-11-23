package com.gijun.trading.client.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.trading.client.core.nav.Route
import kotlinx.browser.window

object Router {
    var route by mutableStateOf(current())
        private set

    private var movedInside = false

    fun start() {
        window.addEventListener("popstate", { route = current() })
    }

    fun go(url: String) {
        if (url == window.location.pathname) return
        window.history.pushState(null, "", url)
        movedInside = true
        route = current()
        window.scrollTo(0.0, 0.0)
    }

    fun replace(url: String) {
        window.history.replaceState(null, "", url)
        route = current()
    }

    fun back(fallback: String) {
        if (movedInside) window.history.back() else go(fallback)
    }

    private fun current(): Route = Route.parse(window.location.pathname)
}
