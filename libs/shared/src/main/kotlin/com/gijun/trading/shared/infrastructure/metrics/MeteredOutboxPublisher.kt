package com.gijun.trading.shared.infrastructure.metrics

import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxPublisher
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxRow
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.binder.MeterBinder
import java.time.Clock
import java.time.Duration
import kotlin.coroutines.cancellation.CancellationException

class MeteredOutboxPublisher(
    private val delegate: OutboxPublisher,
    private val clock: Clock,
) : OutboxPublisher,
    MeterBinder {
    @Volatile
    private var registry: MeterRegistry? = null

    override fun bindTo(registry: MeterRegistry) {
        this.registry = registry
    }

    override suspend fun publish(row: OutboxRow) {
        try {
            delegate.publish(row)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            registry?.counter(FAILED, TAG_TOPIC, row.topic, TAG_EXCEPTION, failure.javaClass.simpleName)?.increment()
            throw failure
        }
        registry?.timer(LAG, TAG_TOPIC, row.topic)?.record(Duration.between(row.createdAt, clock.instant()))
    }

    companion object {
        const val LAG = "trading.outbox.lag"
        const val FAILED = "trading.outbox.failed"
        private const val TAG_TOPIC = "topic"
        private const val TAG_EXCEPTION = "exception"
    }
}
