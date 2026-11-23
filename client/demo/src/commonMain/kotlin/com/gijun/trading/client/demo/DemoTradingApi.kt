package com.gijun.trading.client.demo

import com.gijun.trading.client.core.api.TradingApi
import com.gijun.trading.client.core.model.AccountSummary
import com.gijun.trading.client.core.model.Candle
import com.gijun.trading.client.core.model.LedgerEntry
import com.gijun.trading.client.core.model.Order
import com.gijun.trading.client.core.model.OrderBook
import com.gijun.trading.client.core.model.PlaceOrderRequest
import com.gijun.trading.client.core.model.StockSummary
import com.gijun.trading.client.core.model.Trade
import com.gijun.trading.client.core.platform.EpochClock
import kotlinx.coroutines.delay

class DemoTradingApi(
    private val exchange: DemoExchange,
    private val clock: EpochClock,
    private val onChanged: () -> Unit,
) : TradingApi {
    override suspend fun stocks(): List<StockSummary> = read { exchange.stocks() }

    override suspend fun stock(symbol: String): StockSummary = read { exchange.stock(symbol) }

    override suspend fun orderBook(symbol: String): OrderBook = read { exchange.orderBook(symbol) }

    override suspend fun candles(symbol: String): List<Candle> = read { exchange.candles(symbol) }

    override suspend fun trades(symbol: String): List<Trade> = read { exchange.trades(symbol) }

    override suspend fun account(): AccountSummary = read { exchange.account() }

    override suspend fun ledger(): List<LedgerEntry> = read { exchange.ledger() }

    override suspend fun orders(): List<Order> = read { exchange.orders() }

    override suspend fun placeOrder(request: PlaceOrderRequest): Order = write { exchange.placeOrder(request, now()) }

    override suspend fun cancelOrder(orderId: String): Order = write { exchange.cancelOrder(orderId, now()) }

    private suspend fun <T> read(block: () -> T): T {
        delay(READ_LATENCY_MILLIS)
        return block()
    }

    private suspend fun <T> write(block: () -> T): T {
        delay(WRITE_LATENCY_MILLIS)
        val result = block()
        onChanged()
        return result
    }

    private fun now(): Long = clock.nowMillis()

    private companion object {
        const val READ_LATENCY_MILLIS = 40L
        const val WRITE_LATENCY_MILLIS = 250L
    }
}
