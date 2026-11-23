package com.gijun.trading.shared.infrastructure.persistence.outbox

import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Duration
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.springframework.context.SmartLifecycle

private val log = KotlinLogging.logger {}

class OutboxRelayRunner(
    private val relayOnce: suspend () -> OutboxRelayResult,
    private val pollInterval: Duration,
) : SmartLifecycle {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineName("outbox-relay"))

    @Volatile
    private var job: Job? = null

    @Synchronized
    override fun start() {
        if (job?.isActive == true) return
        job = scope.launch { loop() }
    }

    @Synchronized
    override fun stop() {
        val running = job ?: return
        runBlocking { running.cancelAndJoin() }
        job = null
    }

    override fun isRunning(): Boolean = job?.isActive == true

    private suspend fun loop() {
        while (currentCoroutineContext().isActive) {
            val result =
                try {
                    relayOnce()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    log.warn(failure) { "outbox 전송 실패. 다음 주기에 같은 행부터 다시 보낸다" }
                    null
                }
            delay(nextDelay(result, pollInterval).toMillis())
        }
    }
}

internal fun nextDelay(
    result: OutboxRelayResult?,
    pollInterval: Duration,
): Duration = if (result?.batchFull == true) Duration.ZERO else pollInterval
