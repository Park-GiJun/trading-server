package com.gijun.trading.shared.infrastructure.config

import com.gijun.trading.shared.infrastructure.kafka.ContractViolationException
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.clients.consumer.MockConsumer
import org.apache.kafka.clients.consumer.internals.AutoOffsetResetStrategy
import org.apache.kafka.clients.producer.MockProducer
import org.apache.kafka.common.Node
import org.apache.kafka.common.PartitionInfo
import org.apache.kafka.common.serialization.StringSerializer
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.CommonErrorHandler
import org.springframework.kafka.listener.ContainerProperties
import org.springframework.kafka.mock.MockProducerFactory

class TradingKafkaAutoConfigurationTest :
    FunSpec({
        val runner =
            ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(KafkaAutoConfiguration::class.java, TradingKafkaAutoConfiguration::class.java))
                .withPropertyValues("spring.kafka.bootstrap-servers=localhost:9")

        test("Boot 의 리스너 팩토리로 만든 컨테이너는 MANUAL ack 와 공통 오류 처리기를 쓴다") {
            runner.run { context ->
                context.startupFailure shouldBe null

                val factory = context.getBean(ConcurrentKafkaListenerContainerFactory::class.java)
                val container = factory.createContainer("order.order.placed.v1")

                container.containerProperties.ackMode shouldBe ContainerProperties.AckMode.MANUAL
                container.commonErrorHandler shouldBeSameInstanceAs
                    context.getBean("tradingKafkaErrorHandler", CommonErrorHandler::class.java)
            }
        }

        test("재시도하지 않는 레코드 오류는 같은 파티션의 <topic>.DLT 로 보낸다") {
            val producer = MockProducer(true, null, StringSerializer(), StringSerializer())
            val handler =
                TradingKafkaAutoConfiguration().tradingKafkaErrorHandler(
                    KafkaTemplate(MockProducerFactory<String, String> { producer }),
                )
            val record = ConsumerRecord("order.order.placed.v1", 3, 10L, "u-1", "{}")
            val consumer = MockConsumer<String, String>(AutoOffsetResetStrategy.EARLIEST.name())
            val node = Node(0, "localhost", 9)
            consumer.updatePartitions(
                "order.order.placed.v1.DLT",
                (0..3).map { PartitionInfo("order.order.placed.v1.DLT", it, node, arrayOf(node), arrayOf(node)) },
            )

            runner.run { context ->
                val container =
                    context
                        .getBean(
                            ConcurrentKafkaListenerContainerFactory::class.java,
                        ).createContainer("order.order.placed.v1")

                handler.handleOne(ContractViolationException("bad payload"), record, consumer, container) shouldBe true
            }

            val sent = producer.history().single()
            sent.topic() shouldBe "order.order.placed.v1.DLT"
            sent.partition() shouldBe 3
            sent.key() shouldBe "u-1"
        }
    })
