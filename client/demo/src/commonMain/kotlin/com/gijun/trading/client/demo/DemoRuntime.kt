package com.gijun.trading.client.demo

import com.gijun.trading.client.core.api.TradingApi
import com.gijun.trading.client.core.platform.EpochClock
import com.gijun.trading.client.core.platform.KeyValueStore
import com.gijun.trading.client.core.store.StorageKeys
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DemoRuntime(
    private val storage: KeyValueStore,
    private val clock: EpochClock,
    seed: Int = DEFAULT_SEED,
) {
    private val exchange = DemoExchange(seed, clock.nowMillis(), DemoSnapshot.decode(storage.get(StorageKeys.DEMO_STATE)))
    private var savedRevision = exchange.revision
    private val changes = MutableStateFlow(0L)

    val version: StateFlow<Long> = changes.asStateFlow()

    val api: TradingApi = DemoTradingApi(exchange, clock) { changed() }

    fun tick() {
        exchange.tick(clock.nowMillis())
        changed()
    }

    suspend fun run(tickMillis: Long = TICK_MILLIS) {
        while (true) {
            delay(tickMillis)
            tick()
        }
    }

    fun reset() {
        storage.remove(StorageKeys.DEMO_STATE)
    }

    private fun changed() {
        if (exchange.revision != savedRevision) {
            savedRevision = exchange.revision
            storage.put(StorageKeys.DEMO_STATE, DemoSnapshot.encode(exchange.snapshot()))
        }
        changes.value += 1
    }

    companion object {
        const val DEFAULT_SEED = 20_261_122
        const val TICK_MILLIS = 1_000L
    }
}
