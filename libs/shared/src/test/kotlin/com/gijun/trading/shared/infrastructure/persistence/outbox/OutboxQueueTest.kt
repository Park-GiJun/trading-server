package com.gijun.trading.shared.infrastructure.persistence.outbox

import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.r2dbc.selectAll

class OutboxQueueTest :
    FunSpec({
        val outbox = OutboxAppender()
        val queue = OutboxQueue()
        val at = Instant.parse("2026-11-23T03:00:00.120Z")

        suspend fun TestDatabase.append(vararg keys: String) =
            transactions.write { keys.forEach { outbox.append(topic = "sample.thing.happened.v1", key = it, payload = "{\"k\":\"$it\"}") } }

        test("빈 표에서는 아무것도 읽지 않는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.transactions.read { queue.unsent(10) } shouldBe emptyList()
            }
        }

        test("보내지 않은 행을 id 순으로 limit 개만 읽는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a", "b", "c", "d", "e")

                val rows = db.transactions.read { queue.unsent(3) }

                rows.map { it.key } shouldBe listOf("a", "b", "c")
                rows.map { it.id.value } shouldBe rows.map { it.id.value }.sorted()
                rows.first().topic shouldBe "sample.thing.happened.v1"
                rows.first().payload shouldBe "{\"k\":\"a\"}"
            }
        }

        test("보낸 행은 읽지 않는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a", "b", "c")
                val second = db.transactions.read { queue.unsent(10) }[1].id

                db.transactions.write { queue.markSent(listOf(second), at) } shouldBe 1

                db.transactions.read { queue.unsent(10) }.map { it.key } shouldBe listOf("a", "c")
            }
        }

        test("markSent 는 보내지 않은 행만 바꾸고 이미 적힌 시각을 덮지 않는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a")
                val id =
                    db.transactions
                        .read { queue.unsent(10) }
                        .single()
                        .id

                db.transactions.write { queue.markSent(listOf(id), at) } shouldBe 1
                db.transactions.write { queue.markSent(listOf(id), at.plusSeconds(60)) } shouldBe 0

                db.transactions.read { OutboxTable.selectAll().toList().single()[OutboxTable.sentAt] } shouldBe at
            }
        }

        test("빈 id 목록은 아무것도 바꾸지 않는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                db.append("a")

                db.transactions.write { queue.markSent(emptyList(), at) } shouldBe 0
                db.transactions.read { queue.unsent(10) }.size shouldBe 1
            }
        }

        test("limit 이 0 이하면 받지 않는다") {
            TestDatabase.withSchema(OUTBOX_SCHEMA).use { db ->
                shouldThrow<IllegalArgumentException> { db.transactions.read { queue.unsent(0) } }
            }
        }
    })
