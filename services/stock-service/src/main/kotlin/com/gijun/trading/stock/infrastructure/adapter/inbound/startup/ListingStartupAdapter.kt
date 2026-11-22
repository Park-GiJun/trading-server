package com.gijun.trading.stock.infrastructure.adapter.inbound.startup

import com.gijun.trading.stock.application.port.inbound.ListRegisteredListingsUseCase
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component

private val log = KotlinLogging.logger {}

@Component
class ListingStartupAdapter(
    private val listRegisteredListingsUseCase: ListRegisteredListingsUseCase,
) {
    @EventListener(ApplicationReadyEvent::class)
    suspend fun listRegisteredListings() {
        val result = listRegisteredListingsUseCase.listRegisteredListings()
        log.info { "기동 상장 종료 listed=${result.listedSymbols.size} symbols=${result.listedSymbols.joinToString(",")}" }
    }
}
