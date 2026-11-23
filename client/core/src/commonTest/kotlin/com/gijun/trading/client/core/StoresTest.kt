package com.gijun.trading.client.core

import com.gijun.trading.client.core.platform.InMemoryKeyValueStore
import com.gijun.trading.client.core.store.SessionStore
import com.gijun.trading.client.core.store.StorageKeys
import com.gijun.trading.client.core.store.SymbolListStore
import com.gijun.trading.client.core.store.ThemeMode
import com.gijun.trading.client.core.store.ThemeStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StoresTest {
    @Test
    fun sessionReadsStoredEmailAndNormalizesSignIn() {
        val storage = InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_USER to "a@b.c"))
        val session = SessionStore(storage)
        assertEquals("a@b.c", session.email.value)

        session.signIn("  Me@Example.COM ")
        assertEquals("me@example.com", session.email.value)
        assertEquals("me@example.com", storage.get(StorageKeys.DEMO_USER))

        session.signOut()
        assertNull(session.email.value)
        assertFalse(session.isSignedIn)
        assertNull(storage.get(StorageKeys.DEMO_USER))
    }

    @Test
    fun sessionTreatsBlankStoredValueAsSignedOut() {
        assertFalse(SessionStore(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_USER to " "))).isSignedIn)
        assertFailsWith<IllegalArgumentException> { SessionStore(InMemoryKeyValueStore()).signIn("  ") }
    }

    @Test
    fun watchlistTogglesAndPersists() {
        val storage = InMemoryKeyValueStore(mapOf(StorageKeys.WATCHLIST to "TRDA,bad,TRDA,MOON"))
        val watchlist = SymbolListStore.watchlist(storage)
        assertEquals(listOf("TRDA", "MOON"), watchlist.symbols.value)

        watchlist.toggle("TRDA")
        assertFalse("TRDA" in watchlist)
        watchlist.toggle("BEAR")
        assertTrue("BEAR" in watchlist)
        assertEquals("MOON,BEAR", storage.get(StorageKeys.WATCHLIST))
    }

    @Test
    fun recentKeepsNewestFirstWithinLimit() {
        val storage = InMemoryKeyValueStore()
        val recent = SymbolListStore.recent(storage)
        listOf("AA", "BB", "CC", "DD", "EE", "FF", "BB").forEach { recent.visit(it, SymbolListStore.RECENT_LIMIT) }
        assertEquals(listOf("BB", "FF", "EE", "DD", "CC"), recent.symbols.value)
        assertEquals("BB,FF,EE,DD,CC", storage.get(StorageKeys.RECENT))
    }

    @Test
    fun themeFollowsSystemUntilChosen() {
        val storage = InMemoryKeyValueStore()
        val theme = ThemeStore(storage)
        assertNull(theme.chosen.value)
        assertEquals(ThemeMode.DARK, theme.resolved(systemDark = true))
        assertEquals(ThemeMode.LIGHT, theme.resolved(systemDark = false))

        assertEquals(ThemeMode.LIGHT, theme.toggle(systemDark = true))
        assertEquals("light", storage.get(StorageKeys.THEME))
        assertEquals(ThemeMode.LIGHT, theme.resolved(systemDark = true))
        assertEquals(ThemeMode.DARK, theme.toggle(systemDark = true))
    }

    @Test
    fun themeIgnoresUnknownStoredValue() {
        assertNull(ThemeStore(InMemoryKeyValueStore(mapOf(StorageKeys.THEME to "sepia"))).chosen.value)
    }
}
