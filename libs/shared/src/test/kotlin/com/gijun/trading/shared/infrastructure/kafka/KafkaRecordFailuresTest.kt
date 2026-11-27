package com.gijun.trading.shared.infrastructure.kafka

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.r2dbc.spi.R2dbcBadGrammarException
import io.r2dbc.spi.R2dbcDataIntegrityViolationException
import io.r2dbc.spi.R2dbcNonTransientResourceException
import io.r2dbc.spi.R2dbcTimeoutException
import io.r2dbc.spi.R2dbcTransientResourceException
import java.net.ConnectException
import java.util.concurrent.TimeoutException
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.common.TopicPartition

private class SelfCaused : RuntimeException("자기참조") {
    override val cause: Throwable get() = this
}

class KafkaRecordFailuresTest :
    FunSpec({
        test("DLT 는 원래 토픽 이름 + .DLT 의 같은 파티션이다") {
            val record = ConsumerRecord("order.order.placed.v1", 3, 10L, "k", "v")

            KafkaRecordFailures.deadLetterOf(record) shouldBe TopicPartition("order.order.placed.v1.DLT", 3)
        }

        context("인프라 장애다") {
            listOf(
                "InfrastructureUnavailableException" to InfrastructureUnavailableException("db down"),
                "cause 의 R2dbcTransientResourceException" to RuntimeException(R2dbcTransientResourceException("connection closed")),
                "R2dbcNonTransientResourceException" to R2dbcNonTransientResourceException("no connection"),
                "pool acquire timeout 의 R2dbcTimeoutException" to R2dbcTimeoutException("acquire timeout", TimeoutException()),
                "cause 의 ConnectException" to IllegalStateException(ConnectException()),
                "TimeoutException" to TimeoutException(),
            ).forEach { (name, exception) ->
                test(name) { KafkaRecordFailures.isInfrastructure(exception) shouldBe true }
            }
        }

        context("레코드 오류다") {
            listOf(
                "R2dbcDataIntegrityViolationException" to R2dbcDataIntegrityViolationException("unique"),
                "R2dbcBadGrammarException" to R2dbcBadGrammarException("syntax"),
                "ContractViolationException" to ContractViolationException("bad payload"),
                "IllegalArgumentException" to IllegalArgumentException("bad"),
                "자기참조 cause" to SelfCaused(),
            ).forEach { (name, exception) ->
                test(name) { KafkaRecordFailures.isInfrastructure(exception) shouldBe false }
            }
        }
    })
