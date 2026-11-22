package com.gijun.trading.console

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.browser.localStorage

object Session {
    private const val STORAGE_KEY = "trading-demo-user"

    var email by mutableStateOf(read())
        private set

    val isSignedIn: Boolean get() = email != null

    fun signIn(email: String) {
        this.email = email
        runCatching { localStorage.setItem(STORAGE_KEY, email) }
    }

    fun signOut() {
        email = null
        runCatching { localStorage.removeItem(STORAGE_KEY) }
    }

    private fun read(): String? = runCatching { localStorage.getItem(STORAGE_KEY) }.getOrNull()?.takeIf { it.isNotBlank() }
}
