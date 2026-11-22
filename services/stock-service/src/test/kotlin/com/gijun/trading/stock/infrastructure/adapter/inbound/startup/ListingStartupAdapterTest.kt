package com.gijun.trading.stock.infrastructure.adapter.inbound.startup

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.stock.application.dto.result.ListRegisteredListingsResult
import com.gijun.trading.stock.application.port.inbound.ListRegisteredListingsUseCase
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds
import org.springframework.boot.SpringApplication
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.context.support.registerBean

private class CountingListRegisteredListings : ListRegisteredListingsUseCase {
    val calls = AtomicInteger()

    override suspend fun listRegisteredListings(): ListRegisteredListingsResult {
        calls.incrementAndGet()
        return ListRegisteredListingsResult(listedSymbols = listOf(Symbol("TRDA")))
    }
}

class ListingStartupAdapterTest :
    FunSpec({
        test("직접 부르면 상장 UseCase 를 한 번 부른다") {
            val useCase = CountingListRegisteredListings()

            ListingStartupAdapter(useCase).listRegisteredListings()

            useCase.calls.get() shouldBe 1
        }

        test("기동이 끝났다는 이벤트를 받으면 상장 UseCase 를 한 번 부른다") {
            val useCase = CountingListRegisteredListings()
            AnnotationConfigApplicationContext().use { context ->
                context.registerBean<ListRegisteredListingsUseCase> { useCase }
                context.register(ListingStartupAdapter::class.java)
                context.refresh()
                useCase.calls.get() shouldBe 0

                context.publishEvent(ApplicationReadyEvent(SpringApplication(), emptyArray(), context, Duration.ZERO))

                eventually(5.seconds) { useCase.calls.get() shouldBe 1 }
            }
        }
    })
