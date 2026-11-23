package com.gijun.trading.shared.infrastructure.persistence.outbox

import io.kotest.assertions.nondeterministic.eventually
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

class OutboxRelayRunnerTest :
    FunSpec({
        val interval = Duration.ofMillis(10)

        test("배치를 가득 채웠으면 쉬지 않고 이어 읽는다") {
            nextDelay(OutboxRelayResult(sent = 100, batchFull = true), interval) shouldBe Duration.ZERO
        }

        test("배치가 덜 찼으면 poll-interval 만큼 쉰다") {
            nextDelay(OutboxRelayResult(sent = 3, batchFull = false), interval) shouldBe interval
            nextDelay(OutboxRelayResult(sent = 0, batchFull = false), interval) shouldBe interval
        }

        test("실패했으면 poll-interval 뒤에 다시 한다") {
            nextDelay(null, interval) shouldBe interval
        }

        test("start 하면 주기마다 돌고 stop 하면 멈춘다") {
            val calls = AtomicInteger()
            val runner = OutboxRelayRunner({ OutboxRelayResult(calls.incrementAndGet(), batchFull = false) }, interval)

            runner.start()
            runner.isRunning shouldBe true
            eventually(5.seconds) { calls.get() shouldBeGreaterThan 2 }
            runner.stop()

            runner.isRunning shouldBe false
            val stopped = calls.get()
            delay(100)
            calls.get() shouldBe stopped
        }

        test("start 를 두 번 불러도 루프는 하나다") {
            val running = AtomicInteger()
            val overlapped = AtomicInteger()
            val calls = AtomicInteger()
            val runner =
                OutboxRelayRunner({
                    if (running.incrementAndGet() > 1) overlapped.incrementAndGet()
                    delay(5)
                    running.decrementAndGet()
                    OutboxRelayResult(calls.incrementAndGet(), batchFull = false)
                }, interval)

            runner.start()
            runner.start()
            eventually(5.seconds) { calls.get() shouldBeGreaterThan 5 }
            runner.stop()

            overlapped.get() shouldBe 0
        }

        test("실패해도 루프는 멈추지 않는다") {
            val calls = AtomicInteger()
            val runner =
                OutboxRelayRunner({
                    calls.incrementAndGet()
                    error("브로커 실패")
                }, interval)

            runner.start()
            eventually(5.seconds) { calls.get() shouldBeGreaterThan 2 }
            runner.isRunning shouldBe true
            runner.stop()
        }
    })
