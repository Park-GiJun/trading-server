package com.gijun.trading.client.demo

import com.gijun.trading.client.contract.Side
import com.gijun.trading.client.core.model.PlaceOrderRequest
import com.gijun.trading.client.core.platform.EpochClock
import com.gijun.trading.client.core.platform.InMemoryKeyValueStore
import com.gijun.trading.client.core.store.StorageKeys
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DemoRuntimeTest {
    private val startAt = 1_795_000_000_000L
    private val clock = EpochClock { startAt }

    @Test
    fun orderIsSavedAndRestoredFromStorage() =
        runTest {
            val storage = InMemoryKeyValueStore()
            val runtime = DemoRuntime(storage, clock)
            val listing = DemoListings.ALL.first()
            val order = runtime.api.placeOrder(PlaceOrderRequest(listing.symbol, Side.BUY, LOWEST_PRICE, 1))

            assertNotNull(storage.get(StorageKeys.DEMO_STATE))
            assertTrue(runtime.version.value > 0)
            val restored = DemoRuntime(storage, clock)
            assertEquals(order.orderId, restored.api.orders().first().orderId)
        }

    @Test
    fun resetForgetsSavedState() =
        runTest {
            val storage = InMemoryKeyValueStore()
            val runtime = DemoRuntime(storage, clock)
            val listing = DemoListings.ALL.first()
            runtime.api.placeOrder(PlaceOrderRequest(listing.symbol, Side.BUY, LOWEST_PRICE, 1))

            runtime.reset()
            assertNull(storage.get(StorageKeys.DEMO_STATE))
            assertEquals(emptyList(), DemoRuntime(storage, clock).api.orders())
        }

    @Test
    fun tickBumpsVersionWithoutTouchingAccount() =
        runTest {
            val storage = InMemoryKeyValueStore()
            val runtime = DemoRuntime(storage, clock)
            val before = runtime.version.value
            val cash = runtime.api.account().account.availableCash

            runtime.tick()
            assertEquals(before + 1, runtime.version.value)
            assertEquals(cash, runtime.api.account().account.availableCash)
            assertNull(storage.get(StorageKeys.DEMO_STATE))
        }
}

private const val LOWEST_PRICE = 1L
