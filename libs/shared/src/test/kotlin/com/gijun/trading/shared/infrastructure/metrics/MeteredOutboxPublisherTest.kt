package com.gijun.trading.shared.infrastructure.metrics

import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxId
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxPublisher
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxRow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

class MeteredOutboxPublisherTest :
    FunSpec({
        val createdAt = Instant.parse("2026-11-23T03:00:00Z")
        val clock = Clock.fixed(createdAt.plusMillis(250), ZoneOffset.UTC)
        val row = OutboxRow(OutboxId(1), "stock.listing.listed.v1", "TRDA", "{}", createdAt)

        test("ack 를 받으면 커밋부터 ack 까지의 지연을 topic 별로 잰다") {
            val registry = SimpleMeterRegistry()
            val publisher = MeteredOutboxPublisher({ }, clock).apply { bindTo(registry) }

            publisher.publish(row)

            val timer =
                registry
                    .find(MeteredOutboxPublisher.LAG)
                    .tag("topic", row.topic)
                    .timer()
                    .shouldNotBeNull()
            timer.count() shouldBe 1
            timer.totalTime(TimeUnit.MILLISECONDS) shouldBe 250.0
            registry.find(MeteredOutboxPublisher.FAILED).counter().shouldBeNull()
        }

        test("보내지 못하면 실패를 세고 예외를 그대로 던진다") {
            val registry = SimpleMeterRegistry()
            val failing = OutboxPublisher { throw IllegalStateException("broker down") }
            val publisher = MeteredOutboxPublisher(failing, clock).apply { bindTo(registry) }

            shouldThrow<IllegalStateException> { publisher.publish(row) }

            registry
                .find(MeteredOutboxPublisher.FAILED)
                .tags("topic", row.topic, "exception", "IllegalStateException")
                .counter()
                .shouldNotBeNull()
                .count() shouldBe 1.0
            registry.find(MeteredOutboxPublisher.LAG).timer().shouldBeNull()
        }

        test("레지스트리에 묶이기 전에도 그대로 보낸다") {
            val sent = mutableListOf<OutboxRow>()
            val publisher = MeteredOutboxPublisher({ sent += it }, clock)

            publisher.publish(row)

            sent shouldBe listOf(row)
        }
    })
