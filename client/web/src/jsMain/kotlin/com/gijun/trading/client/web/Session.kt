package com.gijun.trading.client.web

import com.gijun.trading.client.core.store.SessionStore
import com.gijun.trading.client.web.platform.BrowserStorage
import com.gijun.trading.client.web.platform.asComposeState

object Session {
    private val store = SessionStore(BrowserStorage)
    private val emailState = store.email.asComposeState()

    val email: String? get() = emailState.value

    val isSignedIn: Boolean get() = email != null

    fun signIn(email: String) = store.signIn(email)

    fun signOut() = store.signOut()
}
