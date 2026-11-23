package com.gijun.trading.shared.infrastructure.persistence.outbox

import com.gijun.trading.shared.application.port.outbound.TransactionPort
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.selectAll

private class RecordingPublisher(
    private val failOnKey: String? = null,
) : OutboxPublisher {
    val published = mutableListOf<String>()

    override suspend fun publish(row: OutboxRow) {
        check(row.key != failOnKey) { "브로커 실패: ${row.key}" }
        published += row.key
    }
}

private class FailingWrites(
    private val delegate: TransactionPort,
) : TransactionPort {
    override suspend fun <T> write(block: suspend () -> T): T = error("DB 쓰기 실패")

    override suspend fun <T> read(block: suspend () -> T): T = delegate.read(block)
}

class OutboxRelayTest :
    FunSpec({
        val outbox = OutboxAppender()
        val queue = OutboxQueue()
        val now = Instant.parse("2026-11-23T03:00:00.120Z")
        val clock = Clock.fixed(now, ZoneOffset.UTC)

        fun relay(
            transactions: TransactionPort,
            publisher: OutboxPublisher,
        ): OutboxRelay = OutboxRelay(transactions, queue, publisher, clock, batchSize = 3)

        suspend fun TestDatabase.append(vararg keys: String) =
            transactions.write { keys.forEach { outbox.append(topic = "sample.thing.happened.v1", key = it, payload = it) } }

        suspend fun TestDatabase.sentAtByKey(): Map<String, Instant?> =
            transactions.read {
                OutboxTable
                    .selectAll()
                    .orderBy(OutboxTable.id, SortOrder.ASC)
                    .toList()
                    .associate { it[OutboxTable.msgKey] to it[OutboxTable.sentAt] }
            }

        test("보낼 행이 없으면 아무것도 하지 않는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                val publisher = RecordingPublisher()

                relay(db.transactions, publisher).relayOnce() shouldBe OutboxRelayResult(sent = 0, batchFull = false)
                publisher.published shouldBe emptyList()
            }
        }

        test("id 순으로 보내고 보낸 시각을 적는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a", "b")
                val publisher = RecordingPublisher()

                relay(db.transactions, publisher).relayOnce() shouldBe OutboxRelayResult(sent = 2, batchFull = false)

                publisher.published shouldBe listOf("a", "b")
                db.sentAtByKey() shouldBe mapOf("a" to now, "b" to now)
            }
        }

        test("배치를 가득 채우면 batchFull 이고 다음 호출이 이어서 보낸다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a", "b", "c", "d", "e")
                val publisher = RecordingPublisher()
                val relay = relay(db.transactions, publisher)

                relay.relayOnce() shouldBe OutboxRelayResult(sent = 3, batchFull = true)
                relay.relayOnce() shouldBe OutboxRelayResult(sent = 2, batchFull = false)

                publisher.published shouldBe listOf("a", "b", "c", "d", "e")
            }
        }

        test("실패한 행에서 멈추고 그 앞의 행만 보낸 것으로 적는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a", "b", "c")
                val publisher = RecordingPublisher(failOnKey = "b")

                val failure = shouldThrow<IllegalStateException> { relay(db.transactions, publisher).relayOnce() }

                failure.message shouldBe "브로커 실패: b"
                publisher.published shouldBe listOf("a")
                db.sentAtByKey() shouldBe mapOf("a" to now, "b" to null, "c" to null)
            }
        }

        test("실패한 행부터 다시 보내고 건너뛰지 않는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a", "b", "c")
                shouldThrow<IllegalStateException> { relay(db.transactions, RecordingPublisher(failOnKey = "b")).relayOnce() }
                val retry = RecordingPublisher()

                relay(db.transactions, retry).relayOnce() shouldBe OutboxRelayResult(sent = 2, batchFull = false)

                retry.published shouldBe listOf("b", "c")
                db.sentAtByKey() shouldBe mapOf("a" to now, "b" to now, "c" to now)
            }
        }

        test("이미 보낸 행은 다시 보내지 않는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a")
                relay(db.transactions, RecordingPublisher()).relayOnce()
                val again = RecordingPublisher()

                relay(db.transactions, again).relayOnce() shouldBe OutboxRelayResult(sent = 0, batchFull = false)
                again.published shouldBe emptyList()
            }
        }

        test("보낸 시각을 적지 못하면 다음에 다시 보낸다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a")
                val first = RecordingPublisher()

                shouldThrow<IllegalStateException> { relay(FailingWrites(db.transactions), first).relayOnce() }
                db.sentAtByKey() shouldBe mapOf("a" to null)

                val second = RecordingPublisher()
                relay(db.transactions, second).relayOnce()

                first.published shouldBe listOf("a")
                second.published shouldBe listOf("a")
            }
        }

        test("앞의 행을 적지 못해도 원래 실패를 던지고 적기 실패는 덧붙인다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a", "b")

                val failure =
                    shouldThrow<IllegalStateException> {
                        relay(FailingWrites(db.transactions), RecordingPublisher(failOnKey = "b")).relayOnce()
                    }

                failure.message shouldBe "브로커 실패: b"
                failure.suppressed.single().message shouldBe "DB 쓰기 실패"
            }
        }
    })
