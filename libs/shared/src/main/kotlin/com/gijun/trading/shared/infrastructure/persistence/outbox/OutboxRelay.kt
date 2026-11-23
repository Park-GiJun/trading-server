package com.gijun.trading.shared.infrastructure.persistence.outbox

import com.gijun.trading.shared.application.port.outbound.TransactionPort
import java.time.Clock
import kotlin.coroutines.cancellation.CancellationException

data class OutboxRelayResult(
    val sent: Int,
    val batchFull: Boolean,
)

class OutboxRelay(
    private val transactions: TransactionPort,
    private val queue: OutboxQueue,
    private val publisher: OutboxPublisher,
    private val clock: Clock,
    private val batchSize: Int,
) {
    suspend fun relayOnce(): OutboxRelayResult {
        val rows = transactions.read { queue.unsent(batchSize) }
        if (rows.isEmpty()) return OutboxRelayResult(sent = 0, batchFull = false)

        val acked = mutableListOf<OutboxId>()
        try {
            rows.forEach { row ->
                publisher.publish(row)
                acked += row.id
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            markAckedBeforeFailing(acked, failure)
            throw failure
        }

        transactions.write { queue.markSent(acked, clock.instant()) }
        return OutboxRelayResult(sent = acked.size, batchFull = rows.size == batchSize)
    }

    private suspend fun markAckedBeforeFailing(
        acked: List<OutboxId>,
        failure: Exception,
    ) {
        if (acked.isEmpty()) return
        try {
            transactions.write { queue.markSent(acked, clock.instant()) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (markFailure: Exception) {
            failure.addSuppressed(markFailure)
        }
    }
}
