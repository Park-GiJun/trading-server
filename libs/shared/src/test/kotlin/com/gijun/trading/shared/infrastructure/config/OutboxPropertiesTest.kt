package com.gijun.trading.shared.infrastructure.config

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Duration

class OutboxPropertiesTest :
    FunSpec({
        test("ADR-0007 의 값은 받는다") {
            OutboxProperties(pollInterval = Duration.ofMillis(200), batchSize = 100).batchSize shouldBe 100
        }

        test("poll-interval 은 0보다 커야 한다") {
            shouldThrow<IllegalArgumentException> { OutboxProperties(Duration.ZERO, 100) }
            shouldThrow<IllegalArgumentException> { OutboxProperties(Duration.ofMillis(-1), 100) }
        }

        test("batch-size 는 1 이상 1,000 이하다") {
            shouldThrow<IllegalArgumentException> { OutboxProperties(Duration.ofMillis(200), 0) }
            shouldThrow<IllegalArgumentException> { OutboxProperties(Duration.ofMillis(200), 1_001) }
            OutboxProperties(Duration.ofMillis(200), 1).batchSize shouldBe 1
            OutboxProperties(Duration.ofMillis(200), 1_000).batchSize shouldBe 1_000
        }
    })
