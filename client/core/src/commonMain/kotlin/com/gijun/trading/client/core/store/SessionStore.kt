package com.gijun.trading.client.core.store

import com.gijun.trading.client.core.platform.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionStore(
    private val storage: KeyValueStore,
) {
    private val current = MutableStateFlow(storage.get(StorageKeys.DEMO_USER)?.takeIf { it.isNotBlank() })

    val email: StateFlow<String?> = current.asStateFlow()

    val isSignedIn: Boolean get() = current.value != null

    fun signIn(email: String) {
        val normalized = email.trim().lowercase()
        require(normalized.isNotEmpty()) { "이메일이 비어 있습니다" }
        storage.put(StorageKeys.DEMO_USER, normalized)
        current.value = normalized
    }

    fun signOut() {
        storage.remove(StorageKeys.DEMO_USER)
        current.value = null
    }
}
