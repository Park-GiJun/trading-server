package com.gijun.trading.shared.infrastructure.metrics

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import io.mockk.mockk
import io.r2dbc.pool.ConnectionPool
import io.r2dbc.pool.ConnectionPoolConfiguration
import io.r2dbc.spi.ConnectionFactory

class ConnectionPoolMeterBinderTest :
    FunSpec({
        test("풀 크기를 이름 태그를 붙여 게이지로 낸다") {
            val pool =
                ConnectionPool(
                    ConnectionPoolConfiguration
                        .builder(mockk<ConnectionFactory>(relaxed = true))
                        .initialSize(0)
                        .maxSize(7)
                        .build(),
                )
            val registry = SimpleMeterRegistry()

            try {
                ConnectionPoolMeterBinder(pool, "trading").bindTo(registry)

                fun gauge(suffix: String) =
                    registry
                        .find("${ConnectionPoolMeterBinder.PREFIX}.$suffix")
                        .tag("name", "trading")
                        .gauge()
                        .shouldNotBeNull()
                        .value()

                gauge("max.allocated") shouldBe 7.0
                gauge("acquired") shouldBe 0.0
                gauge("allocated") shouldBe 0.0
                gauge("idle") shouldBe 0.0
                gauge("pending") shouldBe 0.0
            } finally {
                pool.dispose()
            }
        }
    })
