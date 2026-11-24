package com.gijun.trading.shared.infrastructure.persistence.processedevent

import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.r2dbc.selectAll

class ProcessedEventTableTest :
    FunSpec({
        val processed = ProcessedEventPersistenceAdapter()

        test("처음 기록하면 true 이고 행에 처리 시각이 적힌다") {
            TestDatabase.withSchema(PROCESSED_EVENT_SCHEMA).use { db ->
                db.transactions.write { processed.markProcessed("account-service:sample", "sample:1") } shouldBe true

                val rows = db.transactions.read { ProcessedEventTable.selectAll().toList() }

                rows.size shouldBe 1
                rows.single()[ProcessedEventTable.consumer] shouldBe "account-service:sample"
                rows.single()[ProcessedEventTable.eventId] shouldBe "sample:1"
                rows.single()[ProcessedEventTable.processedAt] shouldNotBe null
            }
        }

        test("같은 consumer 와 eventId 를 다시 기록하면 false 이고 트랜잭션은 그대로 커밋된다") {
            TestDatabase.withSchema(PROCESSED_EVENT_SCHEMA).use { db ->
                db.transactions.write { processed.markProcessed("c", "e-1") } shouldBe true

                db.transactions.write { processed.markProcessed("c", "e-1") } shouldBe false

                db.transactions.read { ProcessedEventTable.selectAll().toList().size } shouldBe 1
            }
        }

        test("중복으로 판별한 뒤에도 같은 트랜잭션에서 다음 문장을 실행할 수 있다") {
            TestDatabase.withSchema(PROCESSED_EVENT_SCHEMA).use { db ->
                db.transactions.write { processed.markProcessed("c", "e-1") }

                db.transactions.write {
                    processed.markProcessed("c", "e-1") shouldBe false
                    processed.markProcessed("c", "e-2") shouldBe true
                    ProcessedEventTable.selectAll().toList().size
                } shouldBe 2
            }
        }

        test("consumer 가 다르거나 eventId 가 다르면 따로 기록된다") {
            TestDatabase.withSchema(PROCESSED_EVENT_SCHEMA).use { db ->
                db.transactions.write {
                    processed.markProcessed("a", "e-1") shouldBe true
                    processed.markProcessed("b", "e-1") shouldBe true
                    processed.markProcessed("a", "e-2") shouldBe true
                }

                db.transactions
                    .read { ProcessedEventTable.selectAll().toList() }
                    .map { it[ProcessedEventTable.consumer] to it[ProcessedEventTable.eventId] } shouldContainExactlyInAnyOrder
                    listOf("a" to "e-1", "b" to "e-1", "a" to "e-2")
            }
        }

        test("도메인 변경이 실패하면 멱등 기록도 함께 사라진다") {
            TestDatabase.withSchema(PROCESSED_EVENT_SCHEMA).use { db ->
                shouldThrow<IllegalStateException> {
                    db.transactions.write {
                        processed.markProcessed("c", "e-1")
                        error("도메인 실패")
                    }
                }

                db.transactions.write { processed.markProcessed("c", "e-1") } shouldBe true
            }
        }

        test("consumer 나 eventId 가 비어 있으면 기록하지 않는다") {
            TestDatabase.withSchema(PROCESSED_EVENT_SCHEMA).use { db ->
                shouldThrow<IllegalArgumentException> { db.transactions.write { processed.markProcessed(" ", "e-1") } }
                shouldThrow<IllegalArgumentException> { db.transactions.write { processed.markProcessed("c", "") } }

                db.transactions.read { ProcessedEventTable.selectAll().toList().size } shouldBe 0
            }
        }
    })
