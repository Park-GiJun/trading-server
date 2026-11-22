package com.gijun.trading.console

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.browser.document
import kotlinx.browser.localStorage
import kotlinx.browser.window

object Theme {
    private const val STORAGE_KEY = "trading-theme"
    private const val LIGHT = "light"
    private const val DARK = "dark"

    private var stored by mutableStateOf(read())

    val isDark: Boolean
        get() = stored?.let { it == DARK } ?: window.matchMedia("(prefers-color-scheme: dark)").matches

    fun toggle() {
        val next = if (isDark) LIGHT else DARK
        stored = next
        document.documentElement?.setAttribute("data-theme", next)
        runCatching { localStorage.setItem(STORAGE_KEY, next) }
    }

    private fun read(): String? =
        runCatching { localStorage.getItem(STORAGE_KEY) }.getOrNull()?.takeIf { it == LIGHT || it == DARK }
}
