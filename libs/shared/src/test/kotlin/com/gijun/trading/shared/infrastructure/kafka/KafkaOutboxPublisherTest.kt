package com.gijun.trading.shared.infrastructure.kafka

import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxId
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxRow
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import org.apache.kafka.clients.producer.MockProducer
import org.apache.kafka.common.serialization.StringSerializer
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.mock.MockProducerFactory

class KafkaOutboxPublisherTest :
    FunSpec({
        val row =
            OutboxRow(
                OutboxId(1),
                "stock.listing.listed.v1",
                "TRDA",
                """{"eventId":"listing-listed:TRDA"}""",
                Instant.parse("2026-11-23T03:00:00Z"),
            )

        fun producer(): MockProducer<String, String> = MockProducer(false, null, StringSerializer(), StringSerializer())

        fun publisher(producer: MockProducer<String, String>): KafkaOutboxPublisher =
            KafkaOutboxPublisher(KafkaTemplate(MockProducerFactory<String, String> { producer }))

        test("행의 topic · key · payload 를 그대로 보낸다") {
            val producer = producer()

            coroutineScope {
                val sending = async { publisher(producer).publish(row) }
                eventually(5.seconds) { producer.history().size shouldBe 1 }
                producer.completeNext()
                sending.await()
            }

            val record = producer.history().single()
            record.topic() shouldBe row.topic
            record.key() shouldBe row.key
            record.value() shouldBe row.payload
        }

        test("ack 가 오기 전에는 돌아오지 않는다") {
            val producer = producer()

            coroutineScope {
                val sending = async { publisher(producer).publish(row) }
                eventually(5.seconds) { producer.history().size shouldBe 1 }
                delay(100)

                sending.isCompleted shouldBe false

                producer.completeNext()
                sending.await()
            }
        }

        test("브로커가 실패를 돌려주면 예외가 난다") {
            val producer = producer()

            coroutineScope {
                val sending = async { runCatching { publisher(producer).publish(row) } }
                eventually(5.seconds) { producer.history().size shouldBe 1 }
                producer.errorNext(RuntimeException("broker down"))

                shouldThrowAny { sending.await().getOrThrow() }
            }
        }
    })
