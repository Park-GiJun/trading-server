package com.gijun.trading.shared.infrastructure.config

import com.gijun.trading.shared.application.port.outbound.TransactionPort
import com.gijun.trading.shared.infrastructure.kafka.KafkaOutboxPublisher
import com.gijun.trading.shared.infrastructure.metrics.MeteredOutboxPublisher
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxPublisher
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxRelay
import com.gijun.trading.shared.infrastructure.persistence.outbox.OutboxRelayRunner
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.micrometer.core.instrument.binder.MeterBinder
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.context.annotation.ImportCandidates
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration
import org.springframework.boot.test.context.FilteredClassLoader
import org.springframework.boot.test.context.runner.ApplicationContextRunner

private object NoTransactions : TransactionPort {
    override suspend fun <T> write(block: suspend () -> T): T = block()

    override suspend fun <T> read(block: suspend () -> T): T = block()
}

class TradingOutboxAutoConfigurationTest :
    FunSpec({
        val runner =
            ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(KafkaAutoConfiguration::class.java, TradingOutboxAutoConfiguration::class.java))
                .withPropertyValues("spring.kafka.bootstrap-servers=localhost:9")

        val outbox = arrayOf("trading.outbox.poll-interval=200ms", "trading.outbox.batch-size=100")

        test("DB · Kafka · 설정이 있으면 relay 가 뜬다") {
            runner
                .withBean(TransactionPort::class.java, { NoTransactions })
                .withPropertyValues(*outbox)
                .run { context ->
                    context.startupFailure shouldBe null
                    context.getBeansOfType(OutboxRelayRunner::class.java).size shouldBe 1
                    context.getBean(OutboxProperties::class.java).batchSize shouldBe 100
                }
        }

        test("Micrometer 가 있으면 outbox 전송을 재는 publisher 하나만 뜬다") {
            runner
                .withBean(TransactionPort::class.java, { NoTransactions })
                .withPropertyValues(*outbox)
                .run { context ->
                    context.startupFailure shouldBe null
                    context
                        .getBeansOfType(OutboxPublisher::class.java)
                        .values
                        .single()
                        .shouldBeInstanceOf<MeteredOutboxPublisher>()
                }
        }

        test("Micrometer 가 없으면 Kafka publisher 를 그대로 쓴다") {
            runner
                .withClassLoader(FilteredClassLoader(MeterBinder::class.java))
                .withBean(TransactionPort::class.java, { NoTransactions })
                .withPropertyValues(*outbox)
                .run { context ->
                    context.startupFailure shouldBe null
                    context
                        .getBeansOfType(OutboxPublisher::class.java)
                        .values
                        .single()
                        .shouldBeInstanceOf<KafkaOutboxPublisher>()
                }
        }

        test("DB 가 없으면 relay 가 뜨지 않는다") {
            runner.withPropertyValues(*outbox).run { context ->
                context.startupFailure shouldBe null
                context.getBeansOfType(OutboxRelay::class.java).size shouldBe 0
            }
        }

        test("설정이 없으면 부팅이 실패한다") {
            runner.withBean(TransactionPort::class.java, { NoTransactions }).run { context ->
                context.startupFailure.shouldNotBeNull()
            }
        }

        test("서비스가 둔 Clock 을 쓴다") {
            val fixed = Clock.fixed(Instant.parse("2026-11-23T03:00:00Z"), ZoneOffset.UTC)

            runner
                .withBean(TransactionPort::class.java, { NoTransactions })
                .withBean(Clock::class.java, { fixed })
                .withPropertyValues(*outbox)
                .run { context -> context.getBean(Clock::class.java) shouldBe fixed }
        }

        test("자동 설정 네 개가 imports 에 있고 클래스를 찾을 수 있다") {
            val names = ImportCandidates.load(AutoConfiguration::class.java, javaClass.classLoader).toList()

            names shouldContainAll
                listOf(
                    TradingPersistenceAutoConfiguration::class.java.name,
                    TradingKafkaAutoConfiguration::class.java.name,
                    TradingWebAutoConfiguration::class.java.name,
                    TradingOutboxAutoConfiguration::class.java.name,
                )
            names.filter { it.startsWith("com.gijun.trading.") }.forEach { Class.forName(it) }
        }
    })
