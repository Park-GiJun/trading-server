package com.gijun.trading.shared.infrastructure.persistence.outbox

import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeSortedBy
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.selectAll

private const val SCHEMA =
    "CREATE TABLE outbox (" +
        "id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
        "topic VARCHAR(128) NOT NULL, " +
        "msg_key VARCHAR(128) NOT NULL, " +
        "payload TEXT NOT NULL, " +
        "created_at TIMESTAMPTZ NOT NULL DEFAULT now(), " +
        "sent_at TIMESTAMPTZ)"

class OutboxTableTest :
    FunSpec({
        val outbox = OutboxAppender()

        test("적은 행은 토픽 · 키 · 본문이 그대로이고 아직 보내지 않은 상태다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                db.transactions.write { outbox.append(topic = "sample.thing.happened.v1", key = "k-1", payload = """{"a":1}""") }

                val rows = db.transactions.read { OutboxTable.selectAll().toList() }

                rows.size shouldBe 1
                rows.single()[OutboxTable.topic] shouldBe "sample.thing.happened.v1"
                rows.single()[OutboxTable.msgKey] shouldBe "k-1"
                rows.single()[OutboxTable.payload] shouldBe """{"a":1}"""
                rows.single()[OutboxTable.sentAt] shouldBe null
                rows.single()[OutboxTable.createdAt] shouldNotBe null
            }
        }

        test("id 는 적은 순서대로 커진다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                db.transactions.write {
                    outbox.append(topic = "sample.thing.happened.v1", key = "a", payload = "1")
                    outbox.append(topic = "sample.thing.happened.v1", key = "b", payload = "2")
                    outbox.append(topic = "sample.thing.happened.v1", key = "c", payload = "3")
                }

                val rows = db.transactions.read { OutboxTable.selectAll().orderBy(OutboxTable.id, SortOrder.ASC).toList() }

                rows.map { it[OutboxTable.msgKey] } shouldContainExactly listOf("a", "b", "c")
                rows.map { it[OutboxTable.id] } shouldBeSortedBy { it }
            }
        }

        test("트랜잭션이 실패하면 적은 행도 함께 사라진다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                shouldThrow<IllegalStateException> {
                    db.transactions.write {
                        outbox.append(topic = "sample.thing.happened.v1", key = "k-1", payload = "1")
                        error("도메인 실패")
                    }
                }

                db.transactions.read { OutboxTable.selectAll().toList().size } shouldBe 0
            }
        }

        test("토픽이나 키가 비어 있으면 적지 않는다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                shouldThrow<IllegalArgumentException> {
                    db.transactions.write { outbox.append(topic = " ", key = "k-1", payload = "1") }
                }
                shouldThrow<IllegalArgumentException> {
                    db.transactions.write { outbox.append(topic = "sample.thing.happened.v1", key = "", payload = "1") }
                }

                db.transactions.read { OutboxTable.selectAll().toList().size } shouldBe 0
            }
        }
    })
