package com.gijun.trading.shared.infrastructure.metrics

import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.binder.BaseUnits
import io.micrometer.core.instrument.binder.MeterBinder
import io.r2dbc.pool.ConnectionPool
import io.r2dbc.pool.PoolMetrics

class ConnectionPoolMeterBinder(
    private val pool: ConnectionPool,
    private val name: String,
) : MeterBinder {
    override fun bindTo(registry: MeterRegistry) {
        if (pool.metrics.isEmpty) return
        gauge(registry, "acquired", "커넥션을 빌려 쓰는 중인 수") { it.acquiredSize() }
        gauge(registry, "allocated", "풀이 만든 커넥션 수") { it.allocatedSize() }
        gauge(registry, "idle", "놀고 있는 커넥션 수") { it.idleSize() }
        gauge(registry, "pending", "커넥션을 기다리는 요청 수") { it.pendingAcquireSize() }
        gauge(registry, "max.allocated", "풀이 만들 수 있는 최대 커넥션 수") { it.maxAllocatedSize }
        gauge(registry, "max.pending", "기다릴 수 있는 최대 요청 수") { it.maxPendingAcquireSize }
    }

    private fun gauge(
        registry: MeterRegistry,
        suffix: String,
        description: String,
        value: (PoolMetrics) -> Int,
    ) {
        Gauge
            .builder("$PREFIX.$suffix", pool) { p -> p.metrics.map { value(it).toDouble() }.orElse(Double.NaN) }
            .tag(TAG_NAME, name)
            .description(description)
            .baseUnit(BaseUnits.CONNECTIONS)
            .strongReference(true)
            .register(registry)
    }

    companion object {
        const val PREFIX = "r2dbc.pool"
        private const val TAG_NAME = "name"
    }
}
